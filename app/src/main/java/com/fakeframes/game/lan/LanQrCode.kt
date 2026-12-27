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
import androidx.compose.runtime.DisposableEffect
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
import java.util.EnumMap

object LanQrGenerator {
    fun generateBitmap(content: String, sizePx: Int = 512): Bitmap? = runCatching {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.MARGIN, 1)
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOff = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOff + x] = if (matrix.get(x, y)) 0xFF1A1033.toInt() else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }.getOrNull()
}

/**
 * Dependency-free native Camera2 + ZXing Core offline QR scanner.
 * Only opened when the user chooses Scan QR and CAMERA permission is granted.
 */
@Composable
fun LanQrScannerPreview(
    onScanned: (String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnScanned by rememberUpdatedState(onScanned)
    val latestOnError by rememberUpdatedState(onError)

    DisposableEffect(Unit) {
        onDispose { }
    }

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
    @Volatile
    private var released = false
    @Volatile
    private var detected = false
    private var lastAnalyzeMs = 0L

    private val qrReader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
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
                if (now - lastAnalyzeMs < 140L) return@setOnImageAvailableListener
                lastAnalyzeMs = now

                val yPlane = img.planes[0]
                val buf = yPlane.buffer
                val bytes = ByteArray(buf.remaining())
                buf.get(bytes)
                val source = PlanarYUVLuminanceSource(
                    bytes,
                    yPlane.rowStride,
                    img.height,
                    0,
                    0,
                    img.width,
                    img.height,
                    false
                )
                val bmp = BinaryBitmap(HybridBinarizer(source))
                val res = runCatching { qrReader.decodeWithState(bmp) }.getOrNull()
                qrReader.reset()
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
                    createCaptureSession(cam, previewSurface, reader.surface)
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
        return choices.firstOrNull { it.width in 640..1280 && it.height in 480..960 }
            ?: choices.firstOrNull()
            ?: Size(640, 480)
    }

    @Suppress("DEPRECATION")
    private fun createCaptureSession(cam: CameraDevice, previewSurface: Surface, readerSurface: Surface) {
        runCatching {
            val reqBuilder = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                addTarget(readerSurface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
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
