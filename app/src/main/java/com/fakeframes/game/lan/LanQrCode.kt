package com.fakeframes.game.lan

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

object LanQrGenerator {
    fun generateBitmap(content: String, sizePx: Int = 768): Bitmap? = runCatching {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.MARGIN, 2)
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
            put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.L)
        }
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOff = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOff + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }.getOrNull()
}

/**
 * Fast, dependency-free native Camera2 + ZXing Core offline QR scanner.
 * Scans QR format only, crops to center square ROI, reuses luminance buffers,
 * and alternates fast-pass vs TRY_HARDER for near-instant lock.
 */
@Composable
fun LanQrScannerPreview(
    onScanned: (String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnScanned by rememberUpdatedState(onScanned)
    val latestOnError by rememberUpdatedState(onError)

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val tv = TextureView(ctx)
            val controller = Camera2QrController(
                context = ctx,
                textureView = tv,
                onDecoded = { text -> latestOnScanned(text) },
                onError = { err -> latestOnError(err) }
            )
            tv.tag = controller
            controller.attach()
            tv
        },
        onRelease = { tv ->
            (tv.tag as? Camera2QrController)?.release()
        }
    )
}

private class Camera2QrController(
    private val context: Context,
    private val textureView: TextureView,
    private val onDecoded: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var reusableLuma: ByteArray = ByteArray(0)
    private var frameCounter = 0

    @Volatile
    private var released = false
    @Volatile
    private var detected = false
    private var lastAnalyzeMs = 0L

    private val fastReader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
        )
    }

    private val hardReader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.CHARACTER_SET to "UTF-8",
                DecodeHintType.TRY_HARDER to true
            )
        )
    }

    fun attach() {
        val thread = HandlerThread("FakeFrameQrCam").apply { start() }
        bgThread = thread
        bgHandler = Handler(thread.looper)

        if (textureView.isAvailable) {
            openCamera(textureView.surfaceTexture)
        } else {
            textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                    openCamera(st)
                }
                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                    release()
                    return true
                }
                override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun openCamera(surfaceTexture: SurfaceTexture?) {
        if (released || surfaceTexture == null) return
        val mgr = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (mgr == null) {
            onError("Camera service unavailable. Use Nearby Rooms or Manual IP.")
            return
        }
        val cameraId = runCatching {
            mgr.cameraIdList.firstOrNull { id ->
                val chars = mgr.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: mgr.cameraIdList.firstOrNull()
        }.getOrNull()

        if (cameraId == null) {
            onError("No camera available on this device. Enter IP manually.")
            return
        }

        val afModes = runCatching {
            mgr.getCameraCharacteristics(cameraId).get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
        }.getOrNull()

        val previewSize = chooseSize(mgr, cameraId)
        surfaceTexture.setDefaultBufferSize(previewSize.width, previewSize.height)
        val previewSurface = Surface(surfaceTexture)

        val reader = ImageReader.newInstance(previewSize.width, previewSize.height, ImageFormat.YUV_420_888, 2)
        imageReader = reader
        reader.setOnImageAvailableListener({ ir ->
            val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                if (released || detected) return@setOnImageAvailableListener
                val now = System.currentTimeMillis()
                if (now - lastAnalyzeMs < 45L) return@setOnImageAvailableListener
                lastAnalyzeMs = now
                frameCounter++

                val yPlane = img.planes[0]
                val w = img.width
                val h = img.height
                val needed = w * h
                if (reusableLuma.size != needed) {
                    reusableLuma = ByteArray(needed)
                }
                val buf = yPlane.buffer
                val rowStride = yPlane.rowStride
                val pixelStride = yPlane.pixelStride
                if (rowStride == w && pixelStride == 1 && buf.remaining() >= needed) {
                    buf.get(reusableLuma, 0, needed)
                } else {
                    val rowBuf = ByteArray(rowStride)
                    for (row in 0 until h) {
                        val rowStart = row * rowStride
                        if (rowStart >= buf.limit()) break
                        buf.position(rowStart)
                        val toRead = minOf(rowStride, buf.remaining())
                        buf.get(rowBuf, 0, toRead)
                        val dstOff = row * w
                        if (pixelStride == 1) {
                            System.arraycopy(rowBuf, 0, reusableLuma, dstOff, minOf(w, toRead))
                        } else {
                            for (col in 0 until w) {
                                val srcIdx = col * pixelStride
                                reusableLuma[dstOff + col] = if (srcIdx < toRead) rowBuf[srcIdx] else 0
                            }
                        }
                    }
                }

                // Crop center 75% square for faster decode; every 4th frame scan full frame with TRY_HARDER
                val useFullHard = (frameCounter % 4 == 0)
                val source = if (useFullHard) {
                    PlanarYUVLuminanceSource(reusableLuma, w, h, 0, 0, w, h, false)
                } else {
                    val cropSize = (minOf(w, h) * 3) / 4
                    val left = (w - cropSize) / 2
                    val top = (h - cropSize) / 2
                    PlanarYUVLuminanceSource(reusableLuma, w, h, left, top, cropSize, cropSize, false)
                }
                val activeReader = if (useFullHard) hardReader else fastReader
                val bmp = BinaryBitmap(HybridBinarizer(source))
                val res = runCatching { activeReader.decodeWithState(bmp) }.getOrNull()
                activeReader.reset()
                if (res != null && res.text.isNotBlank()) {
                    detected = true
                    textureView.post { onDecoded(res.text) }
                }
            } finally {
                img.close()
            }
        }, bgHandler)

        runCatching {
            mgr.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(cam: CameraDevice) {
                    if (released) {
                        cam.close()
                        return
                    }
                    cameraDevice = cam
                    createCaptureSession(cam, previewSurface, reader.surface, afModes)
                }
                override fun onDisconnected(cam: CameraDevice) {
                    cam.close()
                }
                override fun onError(cam: CameraDevice, error: Int) {
                    cam.close()
                    textureView.post { onError("Could not start camera preview ($error). Try Manual IP.") }
                }
            }, bgHandler)
        }.onFailure {
            onError(it.message ?: "Camera permission denied or unavailable.")
        }
    }

    private fun chooseSize(mgr: CameraManager, cameraId: String): Size {
        val map = runCatching {
            mgr.getCameraCharacteristics(cameraId).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        }.getOrNull()
        val choices = map?.getOutputSizes(SurfaceTexture::class.java) ?: emptyArray()
        // Target crisp 640x480..960x720 for low latency and sharp QR edges
        return choices
            .filter { it.width in 640..960 && it.height in 480..720 }
            .minByOrNull { kotlin.math.abs(it.width * it.height - 640 * 480) }
            ?: choices.firstOrNull { it.width in 480..1280 && it.height in 360..960 }
            ?: choices.firstOrNull()
            ?: Size(640, 480)
    }

    @Suppress("DEPRECATION")
    private fun createCaptureSession(
        cam: CameraDevice,
        previewSurface: Surface,
        readerSurface: Surface,
        afModes: IntArray?
    ) {
        runCatching {
            val reqBuilder = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                addTarget(readerSurface)
                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                when {
                    afModes == null || CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE in afModes ->
                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO in afModes ->
                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
                    CaptureRequest.CONTROL_AF_MODE_AUTO in afModes ->
                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
                }
            }
            cam.createCaptureSession(
                listOf(previewSurface, readerSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(s: CameraCaptureSession) {
                        if (released) return
                        session = s
                        runCatching {
                            s.setRepeatingRequest(reqBuilder.build(), null, bgHandler)
                        }
                    }
                    override fun onConfigureFailed(s: CameraCaptureSession) {
                        textureView.post { onError("Camera session setup failed. Use Manual IP.") }
                    }
                },
                bgHandler
            )
        }
    }

    fun release() {
        released = true
        runCatching { session?.close() }
        session = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { bgThread?.quitSafely() }
        bgThread = null
        bgHandler = null
    }
}
