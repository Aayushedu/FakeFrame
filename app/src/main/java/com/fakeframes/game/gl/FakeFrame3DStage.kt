package com.fakeframes.game.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.TextureView
import androidx.core.graphics.createBitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import com.fakeframes.game.FakeFramePalette
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalTargetFps
import com.fakeframes.game.LocalVisual3dEnabled
import com.fakeframes.game.Spacing
import com.fakeframes.game.VisualModeTogglePill
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

@Immutable
enum class FakeFrame3DScene {
    CARD,
    BOMB,
    WHEEL,
    CROWN,
    CLAPPER,
    ORB,
    GYRO,
    GAUGE,
    DECK,
    COIN,
    SCALE,
    VORTEX,
    LAN_RADAR,
    LAN_BALLOT
}

/**
 * Bounding extents (width, height, swingZ, paddingFactor) for every 3D scene so each
 * object fits cleanly inside any container aspect ratio (narrow phone, tall phone,
 * square badge, wide banner, or tablet landscape) throughout its full animation.
 */
internal data class SceneBounds(
    val width: Float,
    val height: Float,
    val swingZ: Float = 0.25f,
    val paddingFactor: Float = 1.12f
)

internal fun sceneBoundsFor(scene: FakeFrame3DScene): SceneBounds = when (scene) {
    FakeFrame3DScene.CARD -> SceneBounds(width = 2.60f, height = 3.62f, swingZ = 0.42f, paddingFactor = 1.04f)
    FakeFrame3DScene.DECK -> SceneBounds(width = 3.25f, height = 3.65f, swingZ = 0.35f, paddingFactor = 1.10f)
    FakeFrame3DScene.BOMB -> SceneBounds(width = 2.85f, height = 3.35f, swingZ = 0.48f, paddingFactor = 1.10f)
    FakeFrame3DScene.WHEEL -> SceneBounds(width = 4.25f, height = 4.55f, swingZ = 0.25f, paddingFactor = 1.06f)
    FakeFrame3DScene.CROWN -> SceneBounds(width = 2.95f, height = 2.55f, swingZ = 0.35f, paddingFactor = 1.10f)
    FakeFrame3DScene.CLAPPER -> SceneBounds(width = 3.50f, height = 3.15f, swingZ = 0.30f, paddingFactor = 1.10f)
    FakeFrame3DScene.ORB -> SceneBounds(width = 3.25f, height = 2.80f, swingZ = 0.40f, paddingFactor = 1.08f)
    FakeFrame3DScene.GYRO -> SceneBounds(width = 3.80f, height = 3.80f, swingZ = 0.35f, paddingFactor = 1.06f)
    FakeFrame3DScene.GAUGE -> SceneBounds(width = 4.30f, height = 2.65f, swingZ = 0.25f, paddingFactor = 1.06f)
    FakeFrame3DScene.COIN -> SceneBounds(width = 3.00f, height = 3.00f, swingZ = 0.72f, paddingFactor = 1.06f)
    FakeFrame3DScene.SCALE -> SceneBounds(width = 4.10f, height = 2.85f, swingZ = 0.30f, paddingFactor = 1.08f)
    FakeFrame3DScene.VORTEX -> SceneBounds(width = 3.35f, height = 2.80f, swingZ = 0.30f, paddingFactor = 1.08f)
    FakeFrame3DScene.LAN_RADAR -> SceneBounds(width = 3.25f, height = 3.25f, swingZ = 0.25f, paddingFactor = 1.06f)
    FakeFrame3DScene.LAN_BALLOT -> SceneBounds(width = 2.25f, height = 2.75f, swingZ = 0.35f, paddingFactor = 1.10f)
}

internal fun computeSceneCameraZ(
    scene: FakeFrame3DScene,
    aspect: Float,
    fovDeg: Float = 42f
): Float {
    val b = sceneBoundsFor(scene)
    val safeAspect = aspect.coerceIn(0.25f, 4.5f)
    val tanHalfV = tan(Math.toRadians(fovDeg * 0.5)).toFloat()
    val zForH = (b.height * 0.5f) / tanHalfV
    val zForW = (b.width * 0.5f) / (tanHalfV * safeAspect)
    return max(zForH, zForW) * b.paddingFactor + b.swingZ
}

@Immutable
data class FakeFrame3DProps(
    val scene: FakeFrame3DScene,
    val primaryFloat: Float = 0f,
    val secondaryFloat: Float = 0f,
    val primaryBool: Boolean = false,
    val secondaryBool: Boolean = false,
    val countA: Int = 0,
    val countB: Int = 4,
    val labelA: String = "",
    val labelB: String = "",
    val actionTick: Int = 0,
    val wheelSliceColors: List<Color> = emptyList(),
    val wheelSliceLabels: List<String> = emptyList(),
    val wheelSliceTextColors: List<Color> = emptyList(),
    // Full card details so 3D cards match 2D ExpressiveHeroCard 1:1 with theme styling
    val cardBadge: String = "",
    val cardTitle: String = "",
    val cardSubtitle: String = "",
    val cardActors: List<String> = emptyList(),
    val cardDirectors: List<String> = emptyList(),
    val cardYear: String = "",
    val cardGenres: List<String> = emptyList(),
    val cardClues: List<String> = emptyList(),
    val cardFooter: String = "",
    val cardFrontBadge: String = "Pass phone cleanly",
    val cardFrontBody: String = "Tap the card or Reveal below to flip it over. Do not let others peek."
)

@Composable
fun FakeFrame3DStage(
    props: FakeFrame3DProps,
    modifier: Modifier = Modifier,
    targetFps: Int = 0,
    interactiveDrag: Boolean = true,
    showToggle: Boolean = true,
    onClick: (() -> Unit)? = null,
    accessibilityLabel: String? = null,
    fallback2D: @Composable () -> Unit
) {
    val visual3dOn = LocalVisual3dEnabled.current
    val resolvedFps = if (targetFps > 0) targetFps else LocalTargetFps.current
    val inspection = LocalInspectionMode.current
    val palette = LocalFakeFramePalette.current
    var glUnavailable by remember(props.scene) { mutableStateOf(false) }

    if (!visual3dOn || inspection || glUnavailable) {
        Box(modifier = modifier) {
            fallback2D()
            if (showToggle && !inspection) {
                VisualModeTogglePill(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.xs)
                )
            }
        }
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var rendererRef by remember { mutableStateOf<Stage3DRenderThread?>(null) }

    LaunchedEffect(props, palette, resolvedFps) {
        rendererRef?.updateState(props, palette, resolvedFps)
    }

    DisposableEffect(lifecycleOwner, rendererRef) {
        val obs = LifecycleEventObserver { _, ev ->
            when (ev) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> rendererRef?.setPaused(true)
                Lifecycle.Event.ON_RESUME -> rendererRef?.setPaused(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val dragModifier = if (interactiveDrag) {
        Modifier.pointerInput(props.scene) {
            detectHorizontalDragGestures(
                onDragEnd = { rendererRef?.releaseDrag() },
                onDragCancel = { rendererRef?.releaseDrag() },
                onHorizontalDrag = { _, dragAmount ->
                    rendererRef?.addDrag(dragAmount * 0.0085f, 0f)
                }
            )
        }
    } else Modifier

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val semMod = if (!accessibilityLabel.isNullOrBlank()) {
        Modifier.semantics { contentDescription = accessibilityLabel }
    } else Modifier

    Box(modifier = modifier.then(semMod)) {
        AndroidView(
            modifier = Modifier
                .matchParentSize()
                .then(clickMod)
                .then(dragModifier),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = true
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        private var thread: Stage3DRenderThread? = null

                        override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                            val t = Stage3DRenderThread(
                                surfaceTexture = surface,
                                initWidth = width,
                                initHeight = height,
                                initialProps = props,
                                initialPalette = palette,
                                initialTargetFps = resolvedFps,
                                onError = { post { glUnavailable = true } }
                            )
                            thread = t
                            rendererRef = t
                            t.start()
                        }

                        override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                            thread?.updateViewport(width, height)
                        }

                        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                            val dying = thread
                            thread = null
                            dying?.shutdownAndJoin()
                            if (rendererRef === dying) rendererRef = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                    }
                }
            },
            onRelease = {
                rendererRef?.shutdownAndJoin()
                rendererRef = null
            }
        )
        if (showToggle) {
            VisualModeTogglePill(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.xs)
            )
        }
    }
}

private data class Mesh3D(
    val vboPos: Int,
    val vboNorm: Int,
    val vboUv: Int,
    val ibo: Int,
    val count: Int
)

private data class Particle3D(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var rx: Float = 0f,
    var ry: Float = 0f,
    var vrx: Float = 0f,
    var vry: Float = 0f,
    val kind: Int = 0
)

private data class StageSnapshot(
    val props: FakeFrame3DProps,
    val palette: FakeFramePalette,
    val targetFps: Int
)

private class Stage3DRenderThread(
    private val surfaceTexture: SurfaceTexture,
    initWidth: Int,
    initHeight: Int,
    initialProps: FakeFrame3DProps,
    initialPalette: FakeFramePalette,
    initialTargetFps: Int,
    private val onError: () -> Unit
) : Thread("FakeFrame3DStage") {

    private val running = AtomicBoolean(true)
    private val paused = AtomicBoolean(false)
    private val pauseLock = Object()

    @Volatile private var vpWidth = max(1, initWidth)
    @Volatile private var vpHeight = max(1, initHeight)
    @Volatile private var viewportDirty = true
    @Volatile private var snapshot = StageSnapshot(initialProps, initialPalette, initialTargetFps)
    @Volatile private var dragTargetYaw = 0f
    @Volatile private var dragTargetPitch = 0f
    @Volatile private var dragging = false

    fun updateViewport(w: Int, h: Int) {
        vpWidth = max(1, w)
        vpHeight = max(1, h)
        viewportDirty = true
    }

    fun updateState(props: FakeFrame3DProps, palette: FakeFramePalette, targetFps: Int) {
        snapshot = StageSnapshot(props, palette, targetFps)
    }

    fun addDrag(dxYaw: Float, dyPitch: Float) {
        dragging = true
        dragTargetYaw = (dragTargetYaw + dxYaw).coerceIn(-0.52f, 0.52f)
        dragTargetPitch = (dragTargetPitch + dyPitch).coerceIn(-0.40f, 0.40f)
    }

    fun releaseDrag() {
        dragging = false
    }

    fun setPaused(isPaused: Boolean) {
        paused.set(isPaused)
        if (!isPaused) {
            synchronized(pauseLock) { pauseLock.notifyAll() }
        }
    }

    fun shutdownAndJoin() {
        running.set(false)
        paused.set(false)
        synchronized(pauseLock) { pauseLock.notifyAll() }
        try {
            join(450L)
        } catch (_: InterruptedException) {
            currentThread().interrupt()
        }
    }

    // EGL handles
    private var egl: EGL10? = null
    private var eglDisplay: EGLDisplay = EGL10.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL10.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL10.EGL_NO_SURFACE

    // GL program & uniform locations
    private var program = 0
    private var aPos = -1
    private var aNorm = -1
    private var aUv = -1
    private var uProj = -1
    private var uView = -1
    private var uModel = -1
    private var uNormalMat = -1
    private var uCamPos = -1
    private var uBaseColor = -1
    private var uEmissive = -1
    private var uRoughness = -1
    private var uMetalness = -1
    private var uHoloStrength = -1
    private var uRimAmount = -1
    private var uTime = -1
    private var uUseTex = -1
    private var uTex = -1
    private var uDirLightDir = -1
    private var uDirLightCol = -1
    private var uSkyCol = -1
    private var uGroundCol = -1
    private var uPointPos = -1
    private var uPointCol = -1
    private var uPointIntensity = -1
    private var uFresnelCol = -1
    private var uFresnelPower = -1

    // Meshes (allocated on GL thread, deleted cleanly in finally)
    private val allMeshes = mutableListOf<Mesh3D>()
    private val textures = mutableMapOf<String, Int>()
    private var lastTexSignature = ""

    private lateinit var mCardFront: Mesh3D
    private lateinit var mCardBack: Mesh3D
    private lateinit var mCardRim: Mesh3D
    private lateinit var mMiniCardFront: Mesh3D
    private lateinit var mMiniCardBack: Mesh3D
    private lateinit var mMiniCardRim: Mesh3D
    private lateinit var mMiniPhone: Mesh3D
    private lateinit var mSphere: Mesh3D
    private lateinit var mSphereLo: Mesh3D
    private lateinit var mCollar: Mesh3D
    private lateinit var mTorus: Mesh3D
    private lateinit var mShock: Mesh3D
    private lateinit var mShard: Mesh3D
    private lateinit var mFuse: Mesh3D
    private lateinit var mWheelHub: Mesh3D
    private lateinit var mWheelRim: Mesh3D
    private lateinit var mWheelPin: Mesh3D
    private lateinit var mWheelFaceDisc: Mesh3D
    private lateinit var mFlapperArm: Mesh3D
    private lateinit var mFlapperMount: Mesh3D
    private lateinit var mWedges: List<Mesh3D>
    private lateinit var mCrownBand: Mesh3D
    private lateinit var mCrownSpikes: Mesh3D
    private lateinit var mCrownBase: Mesh3D
    private lateinit var mConfetti: Mesh3D
    private lateinit var mClapBoard: Mesh3D
    private lateinit var mClapArm: Mesh3D
    private lateinit var mHingePin: Mesh3D
    private lateinit var mOrbRing: Mesh3D
    private lateinit var mTablePad: Mesh3D
    private lateinit var mGyroO: Mesh3D
    private lateinit var mGyroM: Mesh3D
    private lateinit var mGyroI: Mesh3D
    private lateinit var mGaugeBase: Mesh3D
    private lateinit var mGB4: Mesh3D
    private lateinit var mGB3: Mesh3D
    private lateinit var mGB2: Mesh3D
    private lateinit var mNeedle: Mesh3D
    private lateinit var mCoinDisc: Mesh3D
    private lateinit var mCoinF: Mesh3D
    private lateinit var mCoinB: Mesh3D
    private lateinit var mPillar: Mesh3D
    private lateinit var mBeam: Mesh3D
    private lateinit var mPan: Mesh3D
    private lateinit var mSpotCone: Mesh3D
    private lateinit var mRingThin: Mesh3D
    private lateinit var mBallotBox: Mesh3D
    private lateinit var mBallotSlot: Mesh3D

    // Reusable per-frame matrices
    private val projM = FloatArray(16)
    private val viewM = FloatArray(16)
    private val modelM = FloatArray(16)
    private val workM = FloatArray(16)
    private val norm3M = FloatArray(9)

    override fun run() {
        if (!initEglAndGl()) {
            cleanup()
            onError()
            return
        }
        try {
            buildAllMeshes()
            renderLoop()
        } catch (_: Throwable) {
            onError()
        } finally {
            cleanup()
        }
    }

    private fun initEglAndGl(): Boolean = runCatching {
        val e = EGL10::class.java.cast(javax.microedition.khronos.egl.EGLContext.getEGL()) ?: return false
        egl = e
        val disp = e.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
        if (disp == EGL10.EGL_NO_DISPLAY) return false
        eglDisplay = disp
        val vers = IntArray(2)
        if (!e.eglInitialize(disp, vers)) return false

        val cfg = chooseConfig(e, disp) ?: return false
        val ctxAttribs = intArrayOf(0x3098 /* EGL_CONTEXT_CLIENT_VERSION */, 2, EGL10.EGL_NONE)
        val ctx = e.eglCreateContext(disp, cfg, EGL10.EGL_NO_CONTEXT, ctxAttribs)
        if (ctx == EGL10.EGL_NO_CONTEXT) return false
        eglContext = ctx

        val surf = e.eglCreateWindowSurface(disp, cfg, surfaceTexture, null)
        if (surf == EGL10.EGL_NO_SURFACE) return false
        eglSurface = surf

        if (!e.eglMakeCurrent(disp, surf, surf, ctx)) return false

        val prog = linkProgram(VERT_SRC, FRAG_SRC)
        if (prog == 0) return false
        program = prog
        GLES20.glUseProgram(prog)
        bindLocations(prog)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        true
    }.getOrDefault(false)

    private fun chooseConfig(e: EGL10, disp: EGLDisplay): EGLConfig? {
        val numConfigs = IntArray(1)
        val configs = arrayOfNulls<EGLConfig>(1)
        // Prefer 4x MSAA, fall back cleanly to standard RGBA8888 + Depth16
        val msaaSpec = intArrayOf(
            EGL10.EGL_RENDERABLE_TYPE, 4,
            EGL10.EGL_RED_SIZE, 8,
            EGL10.EGL_GREEN_SIZE, 8,
            EGL10.EGL_BLUE_SIZE, 8,
            EGL10.EGL_ALPHA_SIZE, 8,
            EGL10.EGL_DEPTH_SIZE, 16,
            EGL10.EGL_SAMPLE_BUFFERS, 1,
            EGL10.EGL_SAMPLES, 4,
            EGL10.EGL_NONE
        )
        if (e.eglChooseConfig(disp, msaaSpec, configs, 1, numConfigs) && numConfigs[0] > 0 && configs[0] != null) {
            return configs[0]
        }
        val baseSpec = intArrayOf(
            EGL10.EGL_RENDERABLE_TYPE, 4,
            EGL10.EGL_RED_SIZE, 8,
            EGL10.EGL_GREEN_SIZE, 8,
            EGL10.EGL_BLUE_SIZE, 8,
            EGL10.EGL_ALPHA_SIZE, 8,
            EGL10.EGL_DEPTH_SIZE, 16,
            EGL10.EGL_NONE
        )
        return if (e.eglChooseConfig(disp, baseSpec, configs, 1, numConfigs) && numConfigs[0] > 0) configs[0] else null
    }

    private fun compileShader(type: Int, src: String): Int {
        val sh = GLES20.glCreateShader(type)
        GLES20.glShaderSource(sh, src)
        GLES20.glCompileShader(sh)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(sh, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            GLES20.glDeleteShader(sh)
            return 0
        }
        return sh
    }

    private fun linkProgram(vs: String, fs: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        if (v == 0 || f == 0) return 0
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, v)
        GLES20.glAttachShader(p, f)
        GLES20.glLinkProgram(p)
        GLES20.glDeleteShader(v)
        GLES20.glDeleteShader(f)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) {
            GLES20.glDeleteProgram(p)
            return 0
        }
        return p
    }

    private fun bindLocations(p: Int) {
        aPos = GLES20.glGetAttribLocation(p, "aPos")
        aNorm = GLES20.glGetAttribLocation(p, "aNorm")
        aUv = GLES20.glGetAttribLocation(p, "aUv")
        uProj = GLES20.glGetUniformLocation(p, "uProj")
        uView = GLES20.glGetUniformLocation(p, "uView")
        uModel = GLES20.glGetUniformLocation(p, "uModel")
        uNormalMat = GLES20.glGetUniformLocation(p, "uNormalMat")
        uCamPos = GLES20.glGetUniformLocation(p, "uCamPos")
        uBaseColor = GLES20.glGetUniformLocation(p, "uBaseColor")
        uEmissive = GLES20.glGetUniformLocation(p, "uEmissive")
        uRoughness = GLES20.glGetUniformLocation(p, "uRoughness")
        uMetalness = GLES20.glGetUniformLocation(p, "uMetalness")
        uHoloStrength = GLES20.glGetUniformLocation(p, "uHoloStrength")
        uRimAmount = GLES20.glGetUniformLocation(p, "uRimAmount")
        uTime = GLES20.glGetUniformLocation(p, "uTime")
        uUseTex = GLES20.glGetUniformLocation(p, "uUseTex")
        uTex = GLES20.glGetUniformLocation(p, "uTex")
        uDirLightDir = GLES20.glGetUniformLocation(p, "uDirLightDir")
        uDirLightCol = GLES20.glGetUniformLocation(p, "uDirLightCol")
        uSkyCol = GLES20.glGetUniformLocation(p, "uSkyCol")
        uGroundCol = GLES20.glGetUniformLocation(p, "uGroundCol")
        uPointPos = GLES20.glGetUniformLocation(p, "uPointPos")
        uPointCol = GLES20.glGetUniformLocation(p, "uPointCol")
        uPointIntensity = GLES20.glGetUniformLocation(p, "uPointIntensity")
        uFresnelCol = GLES20.glGetUniformLocation(p, "uFresnelCol")
        uFresnelPower = GLES20.glGetUniformLocation(p, "uFresnelPower")
    }

    private fun renderLoop() {
        var lastNs = System.nanoTime()
        var elapsed = 0f

        var dragYaw = 0f
        var dragYawVel = 0f
        var dragPitch = 0f
        var dragPitchVel = 0f

        // Per-scene procedural physics state
        var cardAngle = 0f
        var cardAngleVel = 0f
        var sparkleT = 0f
        var prevPrimaryBool = false
        var prevTick = snapshot.props.actionTick

        var bombPassT = 0f
        var bombPassing = false
        var bombExploding = snapshot.props.scene == FakeFrame3DScene.BOMB && snapshot.props.primaryBool
        var bombExplodeT = 0f
        var bombShake = 0f
        var bombReformScale = 1f
        val fuseSparks = Array(14) { i -> i / 14f }
        val shards = Array(26) { i -> Particle3D(kind = i % 4) }
        val rng = Random(42)

        val confetti = Array(38) { i ->
            Particle3D(
                x = (rng.nextFloat() - 0.5f) * 2.3f,
                y = rng.nextFloat() * 3.4f - 1.7f,
                z = (rng.nextFloat() - 0.5f) * 1.2f,
                vx = (rng.nextFloat() - 0.5f) * 0.45f,
                vy = -0.75f - rng.nextFloat() * 0.75f,
                rx = rng.nextFloat() * 6f,
                ry = rng.nextFloat() * 6f,
                vrx = (rng.nextFloat() - 0.5f) * 6f,
                vry = (rng.nextFloat() - 0.5f) * 6f,
                kind = i % 5
            )
        }

        var clapAngle = 0.05f
        var clapVel = 0f
        var clapPhase = 0 // 0 idle, 1 open, 2 slam
        var clapT = 0f
        var clapFlash = 0f

        var orbPosZ = if (snapshot.props.primaryBool) 1.08f else -1.08f
        var orbFromZ = orbPosZ
        var orbToZ = orbPosZ
        var orbFlightT = 1f

        var gaugeNeedle = snapshot.props.primaryFloat
        var gaugeNeedleVel = 0f
        var gaugePop = if (snapshot.props.primaryBool) 1f else 0f
        var gaugePopVel = 0f

        var peelActive = false
        var peelT = 0f
        var coinAngle = if (snapshot.props.primaryBool) 0f else PI.toFloat()
        var coinVel = 0f
        var scaleTilt = 0f
        var scaleVel = 0f
        var tiePulse = 0f
        var radarWave = 0f
        var dealT = 1f
        var ballotDropT = 1f
        var ballotDropping = false

        fun spawnExplosion() {
            bombExploding = true
            bombExplodeT = 0f
            bombShake = 1f
            shards.forEach { sh ->
                val th = rng.nextFloat() * PI.toFloat() * 2f
                val phi = (rng.nextFloat() - 0.25f) * PI.toFloat() * 0.75f
                val spd = 1.45f + rng.nextFloat() * 1.85f
                sh.x = cos(th) * 0.15f
                sh.y = -0.1f + sin(phi) * 0.15f
                sh.z = sin(th) * 0.15f
                sh.vx = cos(th) * cos(phi) * spd
                sh.vy = 1.1f + abs(sin(phi)) * spd * 0.85f
                sh.vz = sin(th) * cos(phi) * spd * 0.5f
                sh.rx = rng.nextFloat() * 6f
                sh.ry = rng.nextFloat() * 6f
                sh.vrx = (rng.nextFloat() - 0.5f) * 12f
                sh.vry = (rng.nextFloat() - 0.5f) * 12f
            }
        }

        while (running.get()) {
            if (paused.get()) {
                synchronized(pauseLock) {
                    while (paused.get() && running.get()) {
                        try {
                            pauseLock.wait(250L)
                        } catch (_: InterruptedException) {
                            return
                        }
                    }
                }
                lastNs = System.nanoTime()
                continue
            }

            val frameStartNs = System.nanoTime()
            val dt = ((frameStartNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNs = frameStartNs
            elapsed += dt

            val snap = snapshot
            val props = snap.props
            val pal = snap.palette

            // Handle action transitions cleanly
            if (props.scene == FakeFrame3DScene.CARD && props.primaryBool && !prevPrimaryBool) {
                sparkleT = 1f
            }
            if (props.scene == FakeFrame3DScene.BOMB) {
                if (props.primaryBool && !prevPrimaryBool) {
                    spawnExplosion()
                } else if (!props.primaryBool && prevPrimaryBool) {
                    bombExploding = false
                    bombReformScale = 0.28f
                }
                if (props.actionTick != prevTick && !props.primaryBool) {
                    bombPassing = true
                    bombPassT = 0f
                }
            }
            if (props.scene == FakeFrame3DScene.CLAPPER && props.actionTick != prevTick) {
                clapPhase = 1
                clapT = 0f
            }
            if (props.scene == FakeFrame3DScene.ORB && props.primaryBool != prevPrimaryBool) {
                orbFromZ = if (prevPrimaryBool) 1.08f else -1.08f
                orbToZ = if (props.primaryBool) 1.08f else -1.08f
                orbFlightT = 0f
            }
            if (props.scene == FakeFrame3DScene.DECK && props.actionTick != prevTick) {
                peelActive = true
                peelT = 0f
            }
            if (props.scene == FakeFrame3DScene.SCALE && props.actionTick != prevTick) {
                tiePulse = 1.2f
            }
            if (props.scene == FakeFrame3DScene.LAN_BALLOT && props.actionTick != prevTick) {
                if (props.primaryBool) {
                    dealT = 0f
                } else {
                    ballotDropping = true
                    ballotDropT = 0f
                }
            }
            prevPrimaryBool = props.primaryBool
            prevTick = props.actionTick

            // Drag step & spring return
            if (dragging) {
                dragYaw += (dragTargetYaw - dragYaw) * min(1f, dt * 18f)
                dragPitch += (dragTargetPitch - dragPitch) * min(1f, dt * 18f)
            } else {
                dragTargetYaw = 0f
                dragTargetPitch = 0f
                val rY = springStep(dragYaw, dragYawVel, 0f, 120f, 14f, dt)
                dragYaw = rY.first; dragYawVel = rY.second
                val rP = springStep(dragPitch, dragPitchVel, 0f, 120f, 14f, dt)
                dragPitch = rP.first; dragPitchVel = rP.second
            }

            // Scene procedural steps
            when (props.scene) {
                FakeFrame3DScene.CARD -> {
                    val tgt = if (props.primaryBool) PI.toFloat() else 0f
                    val rA = springStep(cardAngle, cardAngleVel, tgt, 105f, 13f, dt)
                    cardAngle = rA.first; cardAngleVel = rA.second
                    if (sparkleT > 0f) sparkleT = max(0f, sparkleT - dt * 1.9f)
                }
                FakeFrame3DScene.BOMB -> {
                    if (bombPassing) {
                        bombPassT += dt * 3.8f
                        if (bombPassT >= 1f) { bombPassing = false; bombPassT = 0f }
                    }
                    if (bombExploding) {
                        bombExplodeT = min(1f, bombExplodeT + dt * 0.56f)
                        shards.forEach { sh ->
                            sh.x += sh.vx * dt
                            sh.y += sh.vy * dt
                            sh.z += sh.vz * dt
                            sh.vy -= 7.2f * dt
                            sh.vx *= exp(-1.1f * dt)
                            sh.vz *= exp(-1.1f * dt)
                            if (abs(sh.x) > 1.22f) { sh.x = sign(sh.x) * 1.22f; sh.vx *= -0.55f }
                            if (sh.y > 1.32f) { sh.y = 1.32f; sh.vy = -abs(sh.vy) * 0.5f }
                            if (sh.y < -1.55f) { sh.y = -1.55f; sh.vy = abs(sh.vy) * 0.35f }
                            sh.z = sh.z.coerceIn(-0.55f, 0.45f)
                            sh.rx += sh.vrx * dt
                            sh.ry += sh.vry * dt
                        }
                    } else if (bombReformScale < 1f) {
                        bombReformScale = min(1f, bombReformScale + dt * 3.5f)
                    }
                    if (bombShake > 0f) bombShake = max(0f, bombShake - dt * 5f)
                }
                FakeFrame3DScene.CLAPPER -> {
                    if (clapPhase == 1) {
                        clapT += dt
                        val r = springStep(clapAngle, clapVel, 0.50f, 220f, 14f, dt)
                        clapAngle = r.first; clapVel = r.second
                        if (clapT > 0.22f) { clapPhase = 2; clapT = 0f }
                    } else if (clapPhase == 2) {
                        val r = springStep(clapAngle, clapVel, 0f, 380f, 13f, dt)
                        clapAngle = r.first; clapVel = r.second
                        if (clapAngle <= 0.01f && abs(clapVel) < 0.8f) {
                            clapAngle = 0f; clapVel = 0f; clapPhase = 0; clapFlash = 1f
                        }
                    }
                    clapFlash = max(0f, clapFlash - dt * 2.8f)
                }
                FakeFrame3DScene.ORB -> {
                    if (orbFlightT < 1f) {
                        orbFlightT = min(1f, orbFlightT + dt * (2.2f + props.countA * 0.45f))
                        val s = orbFlightT * orbFlightT * (3f - 2f * orbFlightT)
                        orbPosZ = orbFromZ + (orbToZ - orbFromZ) * s
                    }
                }
                FakeFrame3DScene.GAUGE -> {
                    val rN = springStep(gaugeNeedle, gaugeNeedleVel, props.primaryFloat, 160f, 14f, dt)
                    gaugeNeedle = rN.first; gaugeNeedleVel = rN.second
                    val rP = springStep(gaugePop, gaugePopVel, if (props.primaryBool) 1f else 0f, 210f, 13f, dt)
                    gaugePop = rP.first; gaugePopVel = rP.second
                }
                FakeFrame3DScene.DECK -> {
                    if (peelActive) {
                        peelT += dt * 2.6f
                        if (peelT >= 1f) { peelActive = false; peelT = 0f }
                    }
                }
                FakeFrame3DScene.COIN -> {
                    val tgt = if (props.primaryBool) 0f else PI.toFloat()
                    val rC = springStep(coinAngle, coinVel, tgt, 125f, 11.5f, dt)
                    coinAngle = rC.first; coinVel = rC.second
                }
                FakeFrame3DScene.SCALE -> {
                    val tgt = if (props.primaryBool) 0f else props.primaryFloat.coerceIn(-0.28f, 0.28f)
                    val rS = springStep(scaleTilt, scaleVel, tgt, 115f, 7.5f, dt)
                    scaleTilt = rS.first; scaleVel = rS.second
                    if (tiePulse > 0f) tiePulse = max(0f, tiePulse - dt * 1.1f)
                }
                FakeFrame3DScene.LAN_RADAR -> {
                    radarWave = (radarWave + dt * 0.62f) % 1f
                }
                FakeFrame3DScene.LAN_BALLOT -> {
                    if (dealT < 1f) dealT = min(1f, dealT + dt * 1.05f)
                    if (ballotDropping) {
                        ballotDropT += dt * 1.6f
                        if (ballotDropT >= 1f) { ballotDropping = false; ballotDropT = 1f }
                    }
                }
                FakeFrame3DScene.WHEEL, FakeFrame3DScene.CROWN, FakeFrame3DScene.GYRO, FakeFrame3DScene.VORTEX -> Unit
            }

            if (viewportDirty) {
                GLES20.glViewport(0, 0, vpWidth, vpHeight)
                viewportDirty = false
            }

            ensureTexturesFor(props, pal)
            drawFrame(props, pal, dt, elapsed, dragYaw, dragPitch, cardAngle, sparkleT, bombPassT, bombPassing, bombExploding, bombExplodeT, bombShake, bombReformScale, fuseSparks, shards, confetti, clapAngle, clapFlash, orbPosZ, orbFromZ, orbToZ, orbFlightT, gaugeNeedle, gaugePop, peelActive, peelT, coinAngle, scaleTilt, tiePulse, radarWave, dealT, ballotDropT, ballotDropping)

            egl?.eglSwapBuffers(eglDisplay, eglSurface)

            val budgetMs = when (snap.targetFps) {
                60 -> 16L
                90 -> 11L
                120 -> 8L
                else -> 16L
            }
            val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
            val sleepMs = budgetMs - elapsedMs
            if (sleepMs > 1L) {
                try {
                    sleep(sleepMs)
                } catch (_: InterruptedException) {
                    return
                }
            }
        }
    }

    private fun drawFrame(
        props: FakeFrame3DProps,
        pal: FakeFramePalette,
        dt: Float,
        elapsed: Float,
        dragYaw: Float,
        dragPitch: Float,
        cardAngle: Float,
        sparkleT: Float,
        bombPassT: Float,
        bombPassing: Boolean,
        bombExploding: Boolean,
        bombExplodeT: Float,
        bombShake: Float,
        bombReformScale: Float,
        fuseSparks: Array<Float>,
        shards: Array<Particle3D>,
        confetti: Array<Particle3D>,
        clapAngle: Float,
        clapFlash: Float,
        orbPosZ: Float,
        orbFromZ: Float,
        orbToZ: Float,
        orbFlightT: Float,
        gaugeNeedle: Float,
        gaugePop: Float,
        peelActive: Boolean,
        peelT: Float,
        coinAngle: Float,
        scaleTilt: Float,
        tiePulse: Float,
        radarWave: Float,
        dealT: Float,
        ballotDropT: Float,
        ballotDropping: Boolean
    ) {
        val bg = pal.bg.toLin3()
        val coral = pal.coral.toLin3()
        val lemon = pal.lemon.toLin3()
        val mint = pal.mint.toLin3()
        val sky = pal.sky.toLin3()
        val pink = pal.pink.toLin3()
        val high = pal.surfaceHighest.toLin3()

        // GLES20 clear color writes directly to the sRGB RGBA8888 surface (NOT linear!)
        GLES20.glClearColor(pal.bg.red, pal.bg.green, pal.bg.blue, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = vpWidth.toFloat() / vpHeight.toFloat().coerceAtLeast(1f)
        Matrix.perspectiveM(projM, 0, 42f, aspect, 0.1f, 40f)

        val camZ = computeSceneCameraZ(props.scene, aspect, fovDeg = 42f)
        var sx = 0f
        var sy = 0f
        if (bombShake > 0.01f) {
            sx = sin(elapsed * 70f) * 0.08f * bombShake
            sy = cos(elapsed * 62f) * 0.07f * bombShake
        }
        Matrix.setIdentityM(viewM, 0)
        Matrix.translateM(viewM, 0, -sx, -(0.06f + sy), -camZ)

        GLES20.glUniform1f(uTime, elapsed)
        GLES20.glUniform3f(uCamPos, sx, 0.06f + sy, camZ)
        GLES20.glUniform3f(uDirLightDir, -0.495f, 0.761f, 0.415f)
        GLES20.glUniform3f(uDirLightCol, 0.92f, 0.90f, 0.88f)
        if (pal.isDark) {
            GLES20.glUniform3f(uSkyCol, 0.42f, 0.38f, 0.64f)
            GLES20.glUniform3f(uGroundCol, 0.14f, 0.10f, 0.24f)
        } else {
            GLES20.glUniform3f(uSkyCol, 0.92f, 0.88f, 0.80f)
            GLES20.glUniform3f(uGroundCol, 0.56f, 0.45f, 0.30f)
        }

        when (props.scene) {
            FakeFrame3DScene.CARD -> {
                val liftZ = abs(sin(cardAngle)) * 0.32f
                val sc = 1f + abs(sin(cardAngle)) * 0.03f
                Matrix.setIdentityM(modelM, 0)
                Matrix.translateM(modelM, 0, 0f, sin(elapsed * 2.0f) * 0.04f, liftZ)
                Matrix.rotateM(modelM, 0, ((cardAngle + dragYaw + sin(elapsed * 1.3f) * 0.05f) * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.rotateM(modelM, 0, (dragPitch * 0.65f * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.scaleM(modelM, 0, sc, sc, 1f)
                val acc = if (props.primaryBool) (if (props.secondaryBool) coral else mint) else lemon
                setPointLight(-0.9f, 1.1f, 3.0f, acc, 0.85f)
                draw(mCardFront, WHITE3, texId = textures["cardFront"], rough = 0.55f, metal = 0.06f, holo = 0.22f, rim = 0.14f, fresnel = lemon)
                draw(mCardBack, WHITE3, texId = textures["cardBack"], rough = 0.55f, metal = 0.06f, holo = 0.22f, rim = 0.14f, fresnel = acc)
                draw(mCardRim, acc, rough = 0.28f, metal = 0.65f, rim = 0.18f, fresnel = acc)
                if (sparkleT > 0.02f) {
                    val spC = if (props.secondaryBool) pink else lemon
                    val em = floatArrayOf(spC[0] * 1.3f, spC[1] * 1.3f, spC[2] * 1.3f)
                    val b = 1f - sparkleT
                    for (i in 0 until 8) {
                        val a = (i / 8f) * PI.toFloat() * 2f + b * 1.4f
                        val r = 0.92f + b * 0.42f
                        val ss = sin(sparkleT * PI.toFloat()) * 0.72f
                        Matrix.setIdentityM(modelM, 0)
                        Matrix.translateM(modelM, 0, cos(a) * r, sin(a) * r * 1.18f, 0.28f)
                        Matrix.scaleM(modelM, 0, ss, ss, ss)
                        draw(mSphereLo, spC, emissive = em, rim = 0.05f)
                    }
                }
            }

            FakeFrame3DScene.BOMB -> {
                val tension = (1f - props.primaryFloat).coerceIn(0.15f, 1f)
                if (bombExploding) {
                    setPointLight(0f, 0.2f, 1.2f, floatArrayOf(1f, 0.45f, 0.15f), max(0.2f, 4f * (1f - bombExplodeT)))
                    if (bombExplodeT < 0.34f) {
                        val bt = bombExplodeT / 0.34f
                        val bs = 0.35f + bt * 1.15f
                        val fd = 1f - bt
                        Matrix.setIdentityM(modelM, 0)
                        Matrix.translateM(modelM, 0, 0f, -0.1f, 0f)
                        Matrix.scaleM(modelM, 0, bs, bs, bs)
                        draw(mSphere, lemon, emissive = floatArrayOf(1.6f * fd, 0.65f * fd, 0.15f * fd), rim = 0.05f)
                    }
                    val rs = 0.35f + bombExplodeT * 1.05f
                    val rf = max(0f, 1f - bombExplodeT * 1.25f)
                    Matrix.setIdentityM(modelM, 0)
                    Matrix.translateM(modelM, 0, 0f, -0.1f, 0f)
                    Matrix.rotateM(modelM, 0, ((PI.toFloat() * 0.38f + dragPitch * 0.5f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                    Matrix.scaleM(modelM, 0, rs, 1f, rs)
                    draw(mShock, coral, emissive = floatArrayOf(coral[0] * rf * 1.8f, lemon[1] * rf * 1.2f, 0.05f), rim = 0.05f)
                    shards.forEach { sh ->
                        val c = when (sh.kind) {
                            0 -> floatArrayOf(0.12f, 0.10f, 0.18f)
                            1 -> coral
                            2 -> lemon
                            else -> floatArrayOf(0.28f, 0.22f, 0.34f)
                        }
                        val em = if (sh.kind == 1) floatArrayOf(coral[0] * 0.45f, 0.08f, 0.05f) else ZERO3
                        Matrix.setIdentityM(modelM, 0)
                        Matrix.translateM(modelM, 0, sh.x, sh.y, sh.z)
                        Matrix.rotateM(modelM, 0, (sh.ry * 180f / PI).toFloat(), 0f, 1f, 0f)
                        Matrix.rotateM(modelM, 0, (sh.rx * 180f / PI).toFloat(), 1f, 0f, 0f)
                        draw(mShard, c, emissive = em, rough = 0.4f, metal = if (sh.kind == 2) 0.75f else 0.2f, rim = 0.1f)
                    }
                } else {
                    val sp = 2.8f + tension * 9.5f
                    val pl = sin(elapsed * sp) * (0.03f + tension * 0.05f)
                    val sy2 = (1f + pl) * bombReformScale * 0.96f
                    val sxz = (1f / sqrt(1f + pl)) * bombReformScale * 0.96f
                    val wx = if (bombPassing) sin(bombPassT * PI.toFloat() * 2f) * 0.45f else 0f
                    val wr = if (bombPassing) sin(bombPassT * PI.toFloat() * 2f) * 0.32f else 0f
                    setPointLight(0.45f, 1.55f, 1.2f, floatArrayOf(1f, 0.35f, 0.2f), 1.8f + tension * 2.6f)
                    Matrix.setIdentityM(modelM, 0)
                    Matrix.translateM(modelM, 0, wx, -0.26f, 0f)
                    Matrix.rotateM(modelM, 0, ((0.22f + dragPitch) * 180f / PI).toFloat(), 1f, 0f, 0f)
                    Matrix.rotateM(modelM, 0, ((dragYaw + elapsed * 0.35f) * 180f / PI).toFloat(), 0f, 1f, 0f)
                    Matrix.rotateM(modelM, 0, (wr * 180f / PI).toFloat(), 0f, 0f, 1f)
                    Matrix.scaleM(modelM, 0, sxz, sy2, sxz)
                    draw(mSphere, floatArrayOf(0.09f, 0.07f, 0.15f), rough = 0.35f, metal = 0.30f, fresnel = coral, rim = 0.22f, emissive = floatArrayOf(coral[0] * (0.05f + tension * 0.18f), 0.01f, 0.02f))
                    draw(mTorus, coral, rough = 0.35f, metal = 0.40f, emissive = floatArrayOf(coral[0] * (0.3f + tension * 0.7f), 0.1f, 0.08f), fresnel = lemon, rim = 0.15f)
                    copyMat(modelM, workM)
                    Matrix.translateM(modelM, 0, 0f, 1f, 0f)
                    draw(mCollar, lemon, rough = 0.28f, metal = 0.80f, rim = 0.15f)
                    copyMat(workM, modelM)
                    draw(mFuse, floatArrayOf(0.68f, 0.52f, 0.34f), rough = 0.85f, metal = 0.02f, rim = 0.05f)
                    val tipX = sin(2.6f) * 0.42f
                    val tipY = 1.65f
                    val tipZ = cos(2.2f) * 0.16f - 0.16f
                    fuseSparks.indices.forEach { i ->
                        fuseSparks[i] = (fuseSparks[i] + dt * (1.8f + tension * 1.5f)) % 1f
                        val lf = fuseSparks[i]
                        val ag = i * 2.1f + elapsed * 3f
                        val sc = (1f - lf) * 0.52f
                        copyMat(workM, modelM)
                        Matrix.translateM(modelM, 0, tipX + cos(ag) * 0.20f * lf, tipY + lf * 0.42f - lf * lf * 0.36f, tipZ + sin(ag) * 0.20f * lf)
                        Matrix.scaleM(modelM, 0, sc, sc, sc)
                        val c = if (i % 2 == 0) lemon else coral
                        draw(mSphereLo, c, emissive = c, rim = 0.05f)
                    }
                }
            }

            FakeFrame3DScene.WHEEL -> {
                setPointLight(-1.4f, 2.0f, 2.0f, lemon, 0.75f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.06f, 0f)
                Matrix.rotateM(workM, 0, ((0.88f + dragPitch * 0.4f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, ((dragYaw * 0.4f) * 180f / PI).toFloat(), 0f, 0f, 1f)
                Matrix.scaleM(workM, 0, 0.64f, 0.64f, 0.64f)

                copyMat(workM, modelM)
                // Clockwise rotation around +Y matches Compose Canvas rotationZ = wheelAngle.value 1:1
                Matrix.rotateM(modelM, 0, -props.primaryFloat, 0f, 1f, 0f)
                val sm = modelM.copyOf()
                val sliceCount = maxOf(1, props.wheelSliceLabels.size.takeIf { it > 0 } ?: props.wheelSliceColors.size.takeIf { it > 0 } ?: props.countA.coerceAtLeast(1))
                // Solid cylinder base beneath textured top disc so wheel has real 3D thickness
                copyMat(sm, modelM)
                draw(mWheelHub, high, rough = 0.55f, metal = 0.15f, rim = 0.08f)
                copyMat(sm, modelM)
                draw(mWheelFaceDisc, WHITE3, texId = textures["wheelFace"], rough = 0.65f, metal = 0.04f, rim = 0.06f)
                copyMat(sm, modelM); draw(mWheelRim, high, rough = 0.45f, metal = 0.35f, rim = 0.10f)
                copyMat(sm, modelM); Matrix.translateM(modelM, 0, 0f, 0.06f, 0f); draw(mWheelHub, lemon, rough = 0.35f, metal = 0.65f, rim = 0.12f)
                val sweepRad = (PI.toFloat() * 2f) / sliceCount.toFloat()
                for (i in 0 until sliceCount) {
                    // Peg 0 sits at 12 o'clock (-90° = -Z), advancing clockwise to match 2D wheel
                    val a = (-PI.toFloat() * 0.5f) + i * sweepRad
                    copyMat(sm, modelM)
                    Matrix.translateM(modelM, 0, cos(a) * 1.94f, 0.22f, sin(a) * 1.94f)
                    draw(mWheelPin, floatArrayOf(0.95f, 0.85f, 0.4f), rough = 0.25f, metal = 0.85f, rim = 0.12f)
                }
                copyMat(workM, modelM)
                Matrix.translateM(modelM, 0, 0f, 0.32f, -2.14f)
                val fm = modelM.copyOf()
                draw(mFlapperMount, high, metal = 0.4f)
                copyMat(fm, modelM)
                Matrix.rotateM(modelM, 0, props.secondaryFloat * 0.65f, 0f, 0f, 1f)
                Matrix.rotateM(modelM, 0, 81f, 1f, 0f, 0f)
                Matrix.translateM(modelM, 0, 0f, 0.22f, 0f)
                draw(mFlapperArm, pink, rough = 0.4f, emissive = floatArrayOf(pink[0] * 0.2f, 0.05f, pink[2] * 0.15f))
            }

            FakeFrame3DScene.CROWN -> {
                setPointLight(-1f, 2f, 2.2f, lemon, 1.4f)
                Matrix.setIdentityM(modelM, 0)
                Matrix.scaleM(modelM, 0, 0.88f, 0.88f, 0.88f)
                Matrix.translateM(modelM, 0, 0f, -1.05f, 0f)
                Matrix.rotateM(modelM, 0, ((0.22f + dragPitch * 0.45f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                draw(mCrownBase, high, metal = 0.35f, rim = 0.15f)

                Matrix.setIdentityM(workM, 0)
                Matrix.scaleM(workM, 0, 0.88f, 0.88f, 0.88f)
                Matrix.translateM(workM, 0, 0f, -0.32f + sin(elapsed * 2.4f) * 0.10f, 0f)
                Matrix.rotateM(workM, 0, ((0.20f + dragPitch * 0.5f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, ((elapsed * 1.1f + dragYaw) * 180f / PI).toFloat(), 0f, 1f, 0f)
                val gold = floatArrayOf(1f, 0.78f, 0.18f)
                copyMat(workM, modelM); draw(mCrownBand, gold, rough = 0.24f, metal = 0.84f, rim = 0.2f, emissive = floatArrayOf(0.12f, 0.07f, 0f))
                copyMat(workM, modelM); draw(mCrownSpikes, gold, rough = 0.22f, metal = 0.86f, rim = 0.2f, emissive = floatArrayOf(0.14f, 0.08f, 0f))
                val gems = arrayOf(coral, mint, sky, pink, lemon, mint)
                for (i in 0 until 6) {
                    val th = (i / 6f) * PI.toFloat() * 2f
                    copyMat(workM, modelM)
                    Matrix.translateM(modelM, 0, cos(th) * 1.07f, 1.04f, sin(th) * 1.07f)
                    Matrix.scaleM(modelM, 0, 0.85f, 0.85f, 0.85f)
                    val g = gems[i]
                    draw(mSphereLo, g, emissive = floatArrayOf(g[0] * 0.3f, g[1] * 0.3f, g[2] * 0.3f))
                }
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                val cc = arrayOf(coral, lemon, mint, sky, pink)
                confetti.forEach { c ->
                    c.x += c.vx * dt; c.y += c.vy * dt
                    c.vy = max(-1.4f, c.vy - 3.2f * dt); c.vx *= exp(-1.5f * dt)
                    c.rx += c.vrx * dt; c.ry += c.vry * dt
                    if (abs(c.x) > 1.22f) { c.x = sign(c.x) * 1.22f; c.vx *= -0.5f }
                    if (c.y < -1.95f) { c.y = 1.95f; c.x = ((c.kind - 2) * 0.45f) }
                    Matrix.setIdentityM(modelM, 0)
                    Matrix.translateM(modelM, 0, c.x, c.y, c.z)
                    Matrix.rotateM(modelM, 0, (c.rx * 180f / PI).toFloat(), 1f, 0f, 0f)
                    Matrix.rotateM(modelM, 0, (c.ry * 180f / PI).toFloat(), 0f, 1f, 0f)
                    val col = cc[c.kind]
                    draw(mConfetti, col, emissive = floatArrayOf(col[0] * 0.15f, col[1] * 0.15f, col[2] * 0.15f), rim = 0.06f)
                }
                GLES20.glEnable(GLES20.GL_CULL_FACE)
            }

            FakeFrame3DScene.CLAPPER -> {
                setPointLight(-0.8f, 1.4f, 2.4f, lemon, 1.2f + clapFlash * 1.5f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.45f - clapFlash * 0.05f, 0f)
                Matrix.rotateM(workM, 0, ((0.14f + dragPitch * 0.5f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, ((-0.18f + dragYaw) * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.78f, 0.78f, 0.78f)
                copyMat(workM, modelM); draw(mClapBoard, WHITE3, texId = textures["clapBoard"], rough = 0.52f, rim = 0.12f)
                copyMat(workM, modelM); Matrix.translateM(modelM, 0, -1.55f, 1.11f, 0f); Matrix.rotateM(modelM, 0, (clapAngle * 180f / PI).toFloat(), 0f, 0f, 1f)
                draw(mClapArm, WHITE3, texId = textures["clapArm"], rough = 0.48f, rim = 0.12f)
                copyMat(workM, modelM); Matrix.translateM(modelM, 0, -1.36f, 1.30f, 0.11f); draw(mHingePin, lemon, metal = 0.8f)
            }

            FakeFrame3DScene.ORB -> {
                val lvl = props.countA.coerceAtLeast(1)
                val oc = if (lvl >= 4) coral else if (lvl >= 2) lemon else mint
                val fy = sin(orbFlightT * PI.toFloat()) * 0.92f
                setPointLight(0f, 0.8f + fy, orbPosZ, oc, 2.2f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.22f, 0f)
                Matrix.rotateM(workM, 0, ((0.55f + dragPitch * 0.4f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, (dragYaw * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.66f, 0.66f, 0.66f)
                copyMat(workM, modelM); Matrix.translateM(modelM, 0, 0f, 0f, -1.08f); Matrix.scaleM(modelM, 0, 1f, 1f, 0.48f)
                draw(mTablePad, if (props.primaryBool) high else coral, rough = 0.6f)
                copyMat(workM, modelM); Matrix.translateM(modelM, 0, 0f, 0f, 1.08f); Matrix.scaleM(modelM, 0, 1f, 1f, 0.48f)
                draw(mTablePad, if (props.primaryBool) mint else high, rough = 0.6f)
                if (orbFlightT < 0.99f) {
                    for (t in 1..4) {
                        val bt = max(0f, orbFlightT - t * 0.055f)
                        val bs = bt * bt * (3f - 2f * bt)
                        val sc = 0.30f * (1f - t * 0.16f)
                        copyMat(workM, modelM)
                        Matrix.translateM(modelM, 0, 0f, 0.38f + sin(bt * PI.toFloat()) * 0.92f, orbFromZ + (orbToZ - orbFromZ) * bs)
                        Matrix.scaleM(modelM, 0, sc, sc, sc)
                        draw(mSphere, oc, emissive = floatArrayOf(oc[0] * 0.5f, oc[1] * 0.5f, oc[2] * 0.5f))
                    }
                }
                copyMat(workM, modelM)
                Matrix.translateM(modelM, 0, 0f, 0.38f + fy, orbPosZ)
                Matrix.rotateM(modelM, 0, (elapsed * (1.8f + lvl) * 180f / PI).toFloat(), 0f, 1f, 0f)
                val om = modelM.copyOf()
                Matrix.scaleM(modelM, 0, 0.38f, 0.38f, 0.38f)
                draw(mSphere, oc, rough = 0.25f, emissive = floatArrayOf(oc[0] * 0.4f, oc[1] * 0.4f, oc[2] * 0.4f), rim = 0.15f)
                copyMat(om, modelM)
                Matrix.scaleM(modelM, 0, 0.42f, 0.42f, 0.42f)
                Matrix.rotateM(modelM, 0, (elapsed * 2.2f * 180f / PI).toFloat(), 1f, 0f, 0f)
                draw(mOrbRing, lemon, emissive = floatArrayOf(lemon[0] * 0.3f, lemon[1] * 0.3f, 0.1f))
            }

            FakeFrame3DScene.GYRO -> {
                val run = props.primaryBool
                setPointLight(-0.5f, 0.6f, 2.2f, if (run) sky else mint, 1.5f)
                Matrix.setIdentityM(workM, 0)
                Matrix.rotateM(workM, 0, (dragYaw * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.rotateM(workM, 0, (dragPitch * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.scaleM(workM, 0, 0.72f, 0.72f, 0.72f)
                copyMat(workM, modelM); Matrix.scaleM(modelM, 0, 0.45f, 0.45f, 0.45f)
                draw(mSphere, if (run) high else mint, metal = 0.45f, emissive = if (run) floatArrayOf(sky[0] * 0.12f, sky[1] * 0.14f, 0.2f) else floatArrayOf(mint[0] * 0.35f, mint[1] * 0.35f, 0.2f))
                val eT = if (run) elapsed else 0f
                copyMat(workM, modelM); Matrix.rotateM(modelM, 0, ((eT * 1.13f) * 180f / PI).toFloat(), 0f, 1f, 0f); Matrix.rotateM(modelM, 0, (((if (run) 0.9f + eT * 0.71f else PI.toFloat() * 0.5f)) * 180f / PI).toFloat(), 1f, 0f, 0f)
                draw(mGyroO, sky, metal = 0.55f)
                copyMat(workM, modelM); Matrix.rotateM(modelM, 0, (((if (run) eT * 1.49f else PI.toFloat() * 0.5f)) * 180f / PI).toFloat(), 1f, 0f, 0f); Matrix.rotateM(modelM, 0, ((eT * 0.93f) * 180f / PI).toFloat(), 0f, 0f, 1f)
                draw(mGyroM, mint, metal = 0.55f)
                copyMat(workM, modelM); Matrix.rotateM(modelM, 0, (((if (run) eT * 1.87f else PI.toFloat() * 0.5f)) * 180f / PI).toFloat(), 1f, 0f, 0f); Matrix.rotateM(modelM, 0, ((eT * 1.31f) * 180f / PI).toFloat(), 0f, 1f, 0f)
                draw(mGyroI, lemon, metal = 0.65f)
            }

            FakeFrame3DScene.GAUGE -> {
                setPointLight(-0.8f, 1.6f, 2.2f, pink, 1.1f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.38f, 0f)
                Matrix.rotateM(workM, 0, ((0.85f + dragPitch * 0.4f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, ((dragYaw * 0.5f) * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.68f, 0.68f, 0.68f)
                copyMat(workM, modelM); draw(mGaugeBase, high, rough = 0.62f)
                if (gaugePop > 0.03f) {
                    val ta = PI.toFloat() + (props.secondaryFloat / 100f) * PI.toFloat()
                    fun zone(w: Mesh3D, hw: Float, c: FloatArray, b: Float) {
                        copyMat(workM, modelM)
                        Matrix.translateM(modelM, 0, 0f, gaugePop * (0.14f + b), 0f)
                        Matrix.rotateM(modelM, 0, (-(ta - hw) * 180f / PI).toFloat(), 0f, 1f, 0f)
                        Matrix.scaleM(modelM, 0, 1f, gaugePop * (1f + b * 2f), 1f)
                        draw(w, c, emissive = floatArrayOf(c[0] * 0.26f, c[1] * 0.26f, c[2] * 0.26f), rough = 0.55f)
                    }
                    zone(mGB2, 0.45f, coral, 0.04f)
                    zone(mGB3, 0.28f, lemon, 0.09f)
                    zone(mGB4, 0.12f, mint, 0.16f)
                }
                copyMat(workM, modelM)
                Matrix.translateM(modelM, 0, 0f, 0.28f, 0f)
                Matrix.rotateM(modelM, 0, -90f, 1f, 0f, 0f)
                Matrix.rotateM(modelM, 0, -((gaugeNeedle / 100f) * 180f - 90f), 0f, 0f, 1f)
                draw(mNeedle, pink, emissive = floatArrayOf(pink[0] * 0.2f, 0.05f, pink[2] * 0.15f))
                copyMat(workM, modelM); Matrix.translateM(modelM, 0, 0f, 0.28f, 0f); draw(mHingePin, lemon, metal = 0.7f)
            }

            FakeFrame3DScene.DECK -> {
                setPointLight(-0.8f, 1.3f, 2.6f, lemon, 0.9f)
                Matrix.setIdentityM(workM, 0)
                Matrix.rotateM(workM, 0, ((0.08f + dragPitch * 0.45f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, ((-0.08f + dragYaw) * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.90f, 0.90f, 0.90f)
                val deckTex = textures["cardFront"]
                for (l in 3 downTo 1) {
                    val lf = if (peelActive) min(1f, peelT * 1.4f) else 0f
                    copyMat(workM, modelM)
                    Matrix.translateM(modelM, 0, l * 0.045f * (1f - lf * 0.5f), -l * 0.035f, (-l + lf) * 0.15f)
                    draw(mCardFront, WHITE3, texId = deckTex, rough = 0.55f)
                    draw(mCardRim, high, metal = 0.4f)
                }
                copyMat(workM, modelM)
                if (peelActive) {
                    val e = peelT * peelT
                    val ps = max(0.18f, 1f - peelT * 0.82f)
                    Matrix.translateM(modelM, 0, e * 0.95f, peelT * 0.42f - e * 0.25f, peelT * 0.55f)
                    Matrix.rotateM(modelM, 0, (peelT * 0.75f * 180f / PI).toFloat(), 0f, 1f, 0f)
                    Matrix.rotateM(modelM, 0, (-peelT * 0.35f * 180f / PI).toFloat(), 0f, 0f, 1f)
                    Matrix.scaleM(modelM, 0, ps, ps, 1f)
                }
                draw(mCardFront, WHITE3, texId = deckTex, rough = 0.55f, holo = 0.2f, fresnel = lemon)
                draw(mCardRim, lemon, metal = 0.65f)
            }

            FakeFrame3DScene.COIN -> {
                setPointLight(-0.6f, 1.2f, 2.4f, if (props.primaryBool) sky else lemon, 1.1f)
                Matrix.setIdentityM(workM, 0)
                Matrix.rotateM(workM, 0, ((coinAngle + dragYaw + sin(elapsed * 1.4f) * 0.07f) * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.rotateM(workM, 0, (dragPitch * 0.45f * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.scaleM(workM, 0, 0.86f, 0.86f, 0.86f)
                copyMat(workM, modelM); Matrix.rotateM(modelM, 0, 90f, 1f, 0f, 0f); draw(mCoinDisc, lemon, rough = 0.28f, metal = 0.8f)
                copyMat(workM, modelM); draw(mCoinF, WHITE3, texId = textures["moonFace"], rough = 0.55f)
                copyMat(workM, modelM); draw(mCoinB, WHITE3, texId = textures["sunFace"], rough = 0.55f)
            }

            FakeFrame3DScene.SCALE -> {
                val tie = props.primaryBool
                setPointLight(-0.6f, 1.5f, 2.2f, if (tie) lemon else coral, 1.2f + tiePulse * 0.6f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.28f, 0f)
                Matrix.rotateM(workM, 0, ((0.22f + dragPitch * 0.4f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, (dragYaw * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.74f, 0.74f, 0.74f)
                copyMat(workM, modelM); draw(mPillar, high, metal = 0.4f)

                copyMat(workM, modelM); Matrix.translateM(modelM, 0, 0f, 0.92f, 0f); Matrix.rotateM(modelM, 0, (scaleTilt * 180f / PI).toFloat(), 0f, 0f, 1f)
                val bm = modelM.copyOf()
                draw(mBeam, if (tie) lemon else floatArrayOf(0.82f, 0.82f, 0.9f), metal = 0.65f, emissive = if (tie) floatArrayOf(lemon[0] * (0.16f + tiePulse * 0.2f), lemon[1] * 0.15f, 0f) else ZERO3)
                copyMat(bm, modelM); Matrix.translateM(modelM, 0, -1.25f, -0.58f, 0f); Matrix.rotateM(modelM, 0, (-scaleTilt * 180f / PI).toFloat(), 0f, 0f, 1f); draw(mPan, coral, rough = 0.45f)
                copyMat(bm, modelM); Matrix.translateM(modelM, 0, 1.25f, -0.58f, 0f); Matrix.rotateM(modelM, 0, (-scaleTilt * 180f / PI).toFloat(), 0f, 0f, 1f); draw(mPan, sky, rough = 0.45f)
            }

            FakeFrame3DScene.VORTEX -> {
                setPointLight(-0.6f, 1.4f, 2.2f, pink, 1.4f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.25f, 0f)
                Matrix.rotateM(workM, 0, ((0.60f + dragPitch * 0.4f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, (dragYaw * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.74f, 0.74f, 0.74f)
                copyMat(workM, modelM); Matrix.scaleM(modelM, 0, 0.92f, 1f, 0.72f); draw(mTablePad, high, rough = 0.65f)
                val pts = arrayOf(-0.85f to -0.68f, 0.85f to -0.68f, -0.85f to 0.68f, 0.85f to 0.68f)
                val cls = arrayOf(coral, mint, sky, pink)
                val locked = props.primaryBool
                val winIdx = props.countB.coerceIn(0, 3)
                pts.forEachIndexed { i, (x, z) ->
                    val isW = i == winIdx
                    val dr = if (locked && !isW) 0.15f else 1f
                    copyMat(workM, modelM); Matrix.translateM(modelM, 0, x, 0.18f, z)
                    val fm = modelM.copyOf()
                    Matrix.scaleM(modelM, 0, 0.28f * dr, 0.28f * dr, 0.28f * dr)
                    draw(mSphere, cls[i], emissive = if (locked && isW) floatArrayOf(cls[i][0] * 0.5f, cls[i][1] * 0.5f, cls[i][2] * 0.5f) else ZERO3)
                    copyMat(fm, modelM); Matrix.rotateM(modelM, 0, (elapsed * 2.2f * 180f / PI).toFloat(), 0f, 1f, 0f); Matrix.scaleM(modelM, 0, dr, dr, dr); draw(mRingThin, cls[i])
                    if (locked && isW) {
                        copyMat(fm, modelM); Matrix.translateM(modelM, 0, 0f, 1.05f, 0f); draw(mSpotCone, lemon, emissive = floatArrayOf(lemon[0] * 0.32f, lemon[1] * 0.32f, 0.15f), rough = 0.35f)
                    }
                }
            }

            FakeFrame3DScene.LAN_RADAR -> {
                setPointLight(0f, 1.5f, 2.2f, sky, 1.5f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.12f, 0f)
                Matrix.rotateM(workM, 0, ((0.52f + dragPitch * 0.45f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, (dragYaw * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.74f, 0.74f, 0.74f)
                val hs = 0.42f + sin(elapsed * 2.4f) * 0.03f
                copyMat(workM, modelM); Matrix.scaleM(modelM, 0, hs, hs, hs)
                draw(mSphere, lemon, emissive = floatArrayOf(lemon[0] * 0.32f, lemon[1] * 0.30f, 0.05f), rough = 0.25f, metal = 0.65f, rim = 0.15f)
                val rw = 0.35f + radarWave * 1.90f
                val rf = 1f - radarWave
                copyMat(workM, modelM); Matrix.scaleM(modelM, 0, rw, 1f, rw)
                draw(mRingThin, sky, emissive = floatArrayOf(sky[0] * rf * 0.8f, sky[1] * rf * 0.8f, sky[2] * rf), rim = 0.08f)

                val pTotal = props.countA.coerceIn(1, 8)
                val pReady = props.countB.coerceIn(0, pTotal)
                val pCols = arrayOf(lemon, mint, coral, sky, pink, mint, lemon, coral)
                for (i in 0 until pTotal) {
                    val a = (i.toFloat() / pTotal) * PI.toFloat() * 2f + elapsed * 0.28f
                    val ready = i < pReady
                    copyMat(workM, modelM)
                    Matrix.translateM(modelM, 0, cos(a) * 1.34f, 0.14f + sin(elapsed * 2f + i) * 0.06f, sin(a) * 1.34f)
                    val pm = modelM.copyOf()
                    Matrix.rotateM(modelM, 0, ((-a + PI.toFloat() * 0.5f) * 180f / PI).toFloat(), 0f, 1f, 0f)
                    draw(mMiniPhone, pCols[i], emissive = if (ready) floatArrayOf(mint[0] * 0.22f, mint[1] * 0.28f, 0.10f) else ZERO3, rough = 0.32f, metal = 0.25f, rim = 0.16f)
                    if (ready) {
                        copyMat(pm, modelM); Matrix.translateM(modelM, 0, 0f, -0.22f, 0f); Matrix.scaleM(modelM, 0, 0.46f, 0.46f, 0.46f)
                        draw(mRingThin, mint, emissive = floatArrayOf(mint[0] * 0.32f, mint[1] * 0.42f, 0.15f), rim = 0.1f)
                    }
                }
            }

            FakeFrame3DScene.LAN_BALLOT -> {
                val dealPhase = props.primaryBool
                setPointLight(0f, 1.6f, 2.5f, if (dealPhase) sky else lemon, 1.5f)
                Matrix.setIdentityM(workM, 0)
                Matrix.translateM(workM, 0, 0f, -0.18f, 0f)
                Matrix.rotateM(workM, 0, ((0.45f + dragPitch * 0.45f) * 180f / PI).toFloat(), 1f, 0f, 0f)
                Matrix.rotateM(workM, 0, (dragYaw * 180f / PI).toFloat(), 0f, 1f, 0f)
                Matrix.scaleM(workM, 0, 0.72f, 0.72f, 0.72f)
                if (dealPhase) {
                    copyMat(workM, modelM); Matrix.scaleM(modelM, 0, 0.34f, 0.34f, 0.34f)
                    draw(mSphere, lemon, emissive = floatArrayOf(lemon[0] * 0.3f, lemon[1] * 0.3f, 0.05f), rim = 0.15f)
                    val lTex = textures["lanCard"]
                    for (i in 0 until 4) {
                        val st = ((dealT - i * 0.12f) / 0.6f).coerceIn(0f, 1f)
                        val sm = st * st * (3f - 2f * st)
                        val a = (i / 4f) * PI.toFloat() * 2f
                        copyMat(workM, modelM)
                        Matrix.translateM(modelM, 0, cos(a) * sm * 1.32f, 0.15f + sin(sm * PI.toFloat()) * 0.58f, sin(a) * sm * 1.32f)
                        Matrix.rotateM(modelM, 0, ((-a + elapsed * 0.5f) * 180f / PI).toFloat(), 0f, 1f, 0f)
                        draw(mMiniCardFront, WHITE3, texId = lTex, rough = 0.5f)
                        draw(mMiniCardBack, WHITE3, texId = lTex, rough = 0.5f)
                        draw(mMiniCardRim, sky, metal = 0.6f)
                    }
                } else {
                    copyMat(workM, modelM); draw(mBallotBox, WHITE3, texId = textures["ballotBox"], rough = 0.45f, metal = 0.15f, fresnel = sky, rim = 0.18f)
                    copyMat(workM, modelM); Matrix.translateM(modelM, 0, 0f, 0.59f, 0f)
                    draw(mBallotSlot, lemon, emissive = floatArrayOf(lemon[0] * 0.25f, lemon[1] * 0.25f, 0.05f))
                    if (ballotDropping) {
                        val dropY = 1.45f * (1f - ballotDropT * ballotDropT)
                        copyMat(workM, modelM); Matrix.translateM(modelM, 0, 0f, dropY, 0f); Matrix.rotateM(modelM, 0, (ballotDropT * 0.4f * 180f / PI).toFloat(), 1f, 0f, 0f)
                        draw(mMiniCardFront, WHITE3, texId = textures["lanCard"], rough = 0.45f)
                        draw(mMiniCardRim, coral, metal = 0.6f)
                    }
                    val totalV = props.countB.coerceIn(1, 8)
                    val castV = props.countA.coerceIn(0, totalV)
                    for (i in 0 until totalV) {
                        val filled = i < castV
                        val xOff = (i - (totalV - 1) * 0.5f) * 0.30f
                        copyMat(workM, modelM); Matrix.translateM(modelM, 0, xOff, 0.95f, 0.2f)
                        val sc = if (filled) 0.9f else 0.55f
                        Matrix.scaleM(modelM, 0, sc, sc, sc)
                        draw(mSphereLo, if (filled) mint else high, emissive = if (filled) floatArrayOf(mint[0] * 0.4f, mint[1] * 0.45f, 0.15f) else ZERO3)
                    }
                }
            }
        }
    }

    private fun setPointLight(x: Float, y: Float, z: Float, col: FloatArray, intensity: Float) {
        GLES20.glUniform3f(uPointPos, x, y, z)
        GLES20.glUniform3fv(uPointCol, 1, col, 0)
        GLES20.glUniform1f(uPointIntensity, intensity)
    }

    private fun draw(
        mesh: Mesh3D,
        base: FloatArray,
        texId: Int? = null,
        rough: Float = 0.48f,
        metal: Float = 0.08f,
        holo: Float = 0.0f,
        rim: Float = 0.12f,
        emissive: FloatArray = ZERO3,
        fresnel: FloatArray = DEFAULT_FRESNEL
    ) {
        computeNormalMat3(modelM, norm3M)
        GLES20.glUniformMatrix4fv(uProj, 1, false, projM, 0)
        GLES20.glUniformMatrix4fv(uView, 1, false, viewM, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelM, 0)
        GLES20.glUniformMatrix3fv(uNormalMat, 1, false, norm3M, 0)

        GLES20.glUniform3fv(uBaseColor, 1, base, 0)
        GLES20.glUniform3fv(uEmissive, 1, emissive, 0)
        GLES20.glUniform1f(uRoughness, rough)
        GLES20.glUniform1f(uMetalness, metal)
        GLES20.glUniform1f(uHoloStrength, holo)
        GLES20.glUniform1f(uRimAmount, rim)
        GLES20.glUniform3fv(uFresnelCol, 1, fresnel, 0)
        GLES20.glUniform1f(uFresnelPower, 4.2f)

        if (texId != null && texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(uTex, 0)
            GLES20.glUniform1f(uUseTex, 1.0f)
        } else {
            GLES20.glUniform1f(uUseTex, 0.0f)
        }

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboPos)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboNorm)
        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboUv)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mesh.ibo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.count, GLES20.GL_UNSIGNED_SHORT, 0)
    }

    // ---------------- POT Canvas Textures (Aspect-Matched) ----------------

    private fun ensureTexturesFor(props: FakeFrame3DProps, pal: FakeFramePalette) {
        val sig = buildString {
            append(pal.id).append('_').append(pal.bg.toArgb()).append('_')
            append(pal.surfaceHigh.toArgb()).append('_').append(pal.mint.toArgb()).append('_')
            append(props.secondaryBool).append('_').append(props.labelA).append('_')
            append(props.labelB).append('_').append(props.cardBadge).append('_')
            append(props.cardTitle).append('_').append(props.cardSubtitle).append('_')
            append(props.cardYear).append('_').append(props.cardActors.joinToString(",")).append('_')
            append(props.cardDirectors.joinToString(",")).append('_')
            append(props.cardGenres.joinToString(",")).append('_')
            append(props.cardClues.joinToString(",")).append('_')
            append(props.cardFrontBadge).append('_').append(props.cardFrontBody).append('_')
            append(props.wheelSliceLabels.joinToString("|")).append('_')
            append(props.wheelSliceColors.joinToString("|") { it.toArgb().toString() }).append('_')
            append(props.countA)
        }
        if (sig == lastTexSignature) return
        lastTexSignature = sig
        textures.values.forEach { GLES20.glDeleteTextures(1, intArrayOf(it), 0) }
        textures.clear()

        val cardOwnerName = props.labelA.ifBlank { "Player" }.take(22)
        val frontBadge = props.cardFrontBadge.ifBlank { "Pass phone cleanly" }.take(26)
        val frontBody = props.cardFrontBody.ifBlank { "Tap the card or Reveal below to flip it over. Do not let others peek." }

        // Front (hidden) card: matches 2D ExpressiveHeroCard styling in every theme with bold readable type
        textures["cardFront"] = uploadPotTexture(768, 1076, 768, 1024) { c, w, h ->
            drawExpressiveCardBg(c, w, h, pal.surfaceHigh.toArgb(), pal.surfaceHighest.toArgb(), pal.lemon.toArgb())
            val pad = 52f
            val maxW = w - pad * 2f
            var y = 84f
            y = drawPill(c, frontBadge, pad, y, pal.lemon.toArgb(), pal.onLemon.toArgb(), 34f, 34f, 20f)
            y += 66f
            val headline = "Make sure only $cardOwnerName can see this screen."
            y = drawWrappedText(c, headline, pad, y, maxW, pal.text.toArgb(), 66f, bold = true, maxLines = 4)
            y += 46f
            drawWrappedText(c, frontBody, pad, y, maxW, pal.textMuted.toArgb(), 40f, bold = false, maxLines = 4)
            // Bottom action pill hint
            val ctaLabel = "TAP TO REVEAL"
            val ctaP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.coral.toArgb() }
            c.drawRoundRect(pad, h - 166f, w - pad, h - 68f, 49f, 49f, ctaP)
            val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.onCoral.toArgb()
                textSize = 40f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            c.drawText(ctaLabel, w / 2f, h - 103f, txtP)
        }

        // Back (revealed) card: FULL 1:1 details scaled to fill the card cleanly without empty bottom space
        textures["cardBack"] = uploadPotTexture(768, 1076, 768, 1024) { c, w, h ->
            val isImp = props.secondaryBool
            val baseCol = if (isImp) pal.surfaceHighest.toArgb() else pal.surfaceHigh.toArgb()
            val blobCol = if (isImp) pal.pink.toArgb() else pal.mint.toArgb()
            val rimCol = if (isImp) pal.pink.toArgb() else pal.mint.toArgb()
            val badgeBg = if (isImp) pal.pink.toArgb() else pal.mint.toArgb()
            val badgeFg = if (isImp) pal.onPink.toArgb() else pal.onMint.toArgb()
            drawExpressiveCardBg(c, w, h, baseCol, blobCol, rimCol)

            val pad = 50f
            val maxW = w - pad * 2f
            var y = 68f
            val badgeText = props.cardBadge.ifBlank { if (isImp) "IMPOSTOR" else "SECRET MOVIE" }
            y = drawPill(c, badgeText, pad, y, badgeBg, badgeFg, 33f, 32f, 18f)
            y += 42f

            val headline = props.cardTitle.ifBlank {
                if (isImp) "You're the impostor!" else props.labelB.ifBlank { "Secret" }
            }
            val titleSize = when {
                !isImp && props.cardActors.isEmpty() && props.cardDirectors.isEmpty() -> when {
                    headline.length > 22 -> 64f
                    else -> 82f
                }
                headline.length > 34 -> 48f
                headline.length > 24 -> 58f
                headline.length > 15 -> 68f
                else -> 78f
            }
            y = drawWrappedText(c, headline, pad, y, maxW, pal.text.toArgb(), titleSize, bold = true, maxLines = 3)
            y += 34f

            if (isImp) {
                if (props.cardClues.isNotEmpty()) {
                    y = drawSectionHeading(c, "YOUR CLUES", pad, y, pal.textMuted.toArgb(), size = 28f)
                    y = drawPillFlow(c, props.cardClues, pad, y, maxW, pal.surface.toArgb(), pal.text.toArgb(), 37f, null, padH = 28f, padV = 18f, gap = 18f)
                    y += 40f
                } else if (props.cardSubtitle.isNotBlank()) {
                    y = drawWrappedText(c, props.cardSubtitle, pad, y, maxW, pal.accentText.toArgb(), 42f, bold = true, maxLines = 3)
                    y += 36f
                }
                val foot = props.cardFooter.ifBlank { "Blend in without giving away that you don't know the secret." }
                drawWrappedText(c, foot, pad, h - 220f, maxW, pal.textMuted.toArgb(), 34f, bold = false, maxLines = 3)
            } else {
                val hasMetadata = props.cardActors.isNotEmpty() || props.cardDirectors.isNotEmpty() ||
                    props.cardYear.isNotBlank() || props.cardGenres.isNotEmpty()
                if (props.cardSubtitle.isNotBlank()) {
                    y = drawPill(c, props.cardSubtitle, pad, y, pal.surface.toArgb(), pal.accentText.toArgb(), 36f, 30f, 18f)
                    y += 32f
                }
                if (hasMetadata) {
                    // Use generous breathing room when metadata fits easily; compact slightly for very long films
                    val dense = (headline.length > 26 || props.cardActors.sumOf { it.length } > 46 || props.cardDirectors.size > 1)
                    val secSize = if (dense) 25f else 28f
                    val pillText = if (dense) 30f else 35f
                    val pillPadH = if (dense) 24f else 28f
                    val pillPadV = if (dense) 14f else 17f
                    val sectionGap = if (dense) 22f else 34f

                    if (props.cardActors.isNotEmpty()) {
                        y = drawSectionHeading(c, "STARRING", pad, y, pal.textMuted.toArgb(), size = secSize)
                        y = drawPillFlow(c, props.cardActors.take(3), pad, y, maxW, pal.surface.toArgb(), pal.text.toArgb(), pillText, null, padH = pillPadH, padV = pillPadV, gap = 16f)
                        y += sectionGap
                    }
                    if (props.cardDirectors.isNotEmpty()) {
                        y = drawSectionHeading(c, "DIRECTOR", pad, y, pal.textMuted.toArgb(), size = secSize)
                        y = drawPillFlow(c, props.cardDirectors.take(2), pad, y, maxW, pal.surface.toArgb(), pal.text.toArgb(), pillText, null, padH = pillPadH, padV = pillPadV, gap = 16f)
                        y += sectionGap
                    }
                    val bottomPills = mutableListOf<Pair<String, Int>>()
                    if (props.cardYear.isNotBlank()) {
                        bottomPills.add("Released in ${props.cardYear}" to pal.lemon.toArgb())
                    }
                    props.cardGenres.take(3).forEach { g ->
                        bottomPills.add(g to pal.outline.toArgb())
                    }
                    if (bottomPills.isNotEmpty()) {
                        drawPillFlow(
                            c = c,
                            items = bottomPills.map { it.first },
                            startX = pad,
                            startY = y.coerceAtLeast(h - 270f),
                            maxW = maxW,
                            fillColor = pal.surface.toArgb(),
                            textColor = pal.text.toArgb(),
                            textSize = if (dense) 28f else 31f,
                            borderColors = bottomPills.map { it.second },
                            padH = 24f,
                            padV = 15f,
                            gap = 15f
                        )
                    }
                }
            }
        }

        textures["lanCard"] = uploadPotTexture(512, 718, 512, 1024) { c, w, h ->
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF1F58A8.toInt(), 0xFF0F3163.toInt(), Shader.TileMode.CLAMP) }
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
            val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 14f; color = pal.sky.toArgb() }
            c.drawRoundRect(18f, 18f, w - 18f, h - 18f, 42f, 42f, strokeP)
            val sealP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.lemon.toArgb() }
            c.drawCircle(w / 2f, 260f, 84f, sealP)
            val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.onLemon.toArgb(); textSize = 44f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
            c.drawText("LAN", w / 2f, 276f, txtP)
            txtP.color = android.graphics.Color.WHITE; txtP.textSize = 40f
            c.drawText("SECRET ROLE", w / 2f, 430f, txtP)
        }

        textures["clapBoard"] = uploadPotTexture(724, 512, 512, 512) { c, w, h ->
            c.drawColor(0xFF1E1838.toInt())
            val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 14f; color = pal.lemon.toArgb() }
            c.drawRect(14f, 14f, w - 14f, h - 14f, strokeP)
            val txtP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.lemon.toArgb(); textSize = 40f; typeface = Typeface.DEFAULT_BOLD }
            c.drawText("FAKEFRAMES PARTY", 38f, 88f, txtP)
            txtP.color = android.graphics.Color.WHITE; txtP.textSize = 38f
            c.drawText("MOVIE IMPOSTOR", 38f, 210f, txtP)
            txtP.color = pal.mint.toArgb(); c.drawText("POPULAR HITS", 38f, 332f, txtP)
            txtP.color = pal.coral.toArgb(); c.drawText("ROLL THE REEL!", 38f, 444f, txtP)
        }

        textures["clapArm"] = uploadPotTexture(768, 128, 512, 128) { c, w, h ->
            c.drawColor(0xFF18122E.toInt())
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.lemon.toArgb() }
            var x = 30f
            while (x < w) {
                val path = Path().apply { moveTo(x, 0f); lineTo(x + 58f, 0f); lineTo(x + 18f, h.toFloat()); lineTo(x - 40f, h.toFloat()); close() }
                c.drawPath(path, p)
                x += 120f
            }
        }

        textures["ballotBox"] = uploadPotTexture(390, 300, 512, 512) { c, w, h ->
            c.drawColor(0xFF2F2157.toInt())
            val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 12f; color = pal.lemon.toArgb() }
            c.drawRoundRect(14f, 14f, w - 14f, h - 14f, 26f, 26f, st)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.mint.toArgb() }
            c.drawRoundRect(w / 2f - 96f, 52f, w / 2f + 96f, 100f, 24f, 24f, fill)
            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.onMint.toArgb(); textSize = 22f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
            c.drawText("PRIVATE VOTE", w / 2f, 84f, txt)
            txt.color = android.graphics.Color.WHITE; txt.textSize = 34f
            c.drawText("BALLOT BOX", w / 2f, 166f, txt)
        }

        textures["moonFace"] = uploadPotTexture(512, 512, 512, 512) { c, w, h ->
            c.drawColor(0xFF221654.toInt())
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.lemon.toArgb() }
            c.drawCircle(w / 2f - 14f, h / 2f, 118f, p)
            p.color = 0xFF221654.toInt()
            c.drawCircle(w / 2f + 42f, h / 2f - 20f, 98f, p)
            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = 38f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
            c.drawText("NIGHT PHASE", w / 2f, h - 64f, txt)
        }

        textures["sunFace"] = uploadPotTexture(512, 512, 512, 512) { c, w, h ->
            c.drawColor(pal.lemon.toArgb())
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.coral.toArgb() }
            c.drawCircle(w / 2f, h / 2f - 16f, 96f, p)
            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2B1B04.toInt(); textSize = 38f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
            c.drawText("DAY BREAK!", w / 2f, h - 64f, txt)
        }

        // Dynamic 3D spin wheel top face matching 2D wheel slice count, colors, borders & radial labels 1:1
        textures["wheelFace"] = uploadPotTexture(1024, 1024, 1024, 1024) { c, w, h ->
            c.drawColor(pal.bg.toArgb())
            val count = maxOf(1, props.wheelSliceLabels.size.takeIf { it > 0 } ?: props.wheelSliceColors.size.takeIf { it > 0 } ?: props.countA.coerceAtLeast(1))
            val sweep = 360f / count
            val cx = w * 0.5f
            val cy = h * 0.5f
            val radius = w * 0.485f
            val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            val fallbackCols = listOf(pal.coral, pal.lemon, pal.mint, pal.sky, pal.pink)
            val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 9f
                color = pal.bg.toArgb()
            }
            val labelSize = when {
                count >= 14 -> 28f
                count >= 10 -> 34f
                count >= 7 -> 40f
                else -> 48f
            }
            val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = labelSize
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
            for (i in 0 until count) {
                val startDeg = -90f + i * sweep
                val sliceCol = props.wheelSliceColors.getOrElse(i) { fallbackCols[i % fallbackCols.size] }
                val inkCol = props.wheelSliceTextColors.getOrElse(i) { android.graphics.Color.BLACK.let { Color(it) } }
                fillP.color = sliceCol.toArgb()
                c.drawArc(rect, startDeg, sweep, true, fillP)
                c.drawArc(rect, startDeg, sweep, true, borderP)

                val label = props.wheelSliceLabels.getOrNull(i).orEmpty().ifBlank { "P${i + 1}" }.take(9)
                val midDeg = startDeg + sweep * 0.5f
                c.save()
                c.translate(cx, cy)
                c.rotate(midDeg)
                // Place label upright along the wedge radius reading cleanly outward-to-inward / flipped on left half
                val rText = radius * 0.61f
                if (midDeg > 90f && midDeg < 270f) {
                    c.rotate(180f)
                    textP.color = if (props.wheelSliceTextColors.isNotEmpty()) inkCol.toArgb() else android.graphics.Color.WHITE
                    c.drawText(label, -rText, labelSize * 0.34f, textP)
                } else {
                    textP.color = if (props.wheelSliceTextColors.isNotEmpty()) inkCol.toArgb() else android.graphics.Color.WHITE
                    c.drawText(label, rText, labelSize * 0.34f, textP)
                }
                c.restore()
            }
            // Inner center hub cap ring for crisp contrast
            fillP.color = pal.surfaceHighest.toArgb()
            c.drawCircle(cx, cy, radius * 0.23f, fillP)
            borderP.color = pal.bg.toArgb()
            borderP.strokeWidth = 8f
            c.drawCircle(cx, cy, radius * 0.23f, borderP)
        }
    }

    private fun drawExpressiveCardBg(
        c: Canvas,
        w: Int,
        h: Int,
        baseColor: Int,
        blobColor: Int,
        borderColor: Int
    ) {
        c.drawColor(baseColor)
        val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blobColor
            alpha = 90
        }
        c.drawCircle(w * 0.92f, h * 0.24f, w * 0.56f, blobPaint)
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            color = borderColor
            alpha = 215
        }
        c.drawRoundRect(14f, 14f, w - 14f, h - 14f, 46f, 46f, strokeP)
    }

    private fun drawSectionHeading(
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        color: Int,
        size: Float = 26f
    ): Float {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        c.drawText(text, x, y + size, p)
        return y + size + 16f
    }

    private fun drawPill(
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        fillColor: Int,
        textColor: Int,
        textSize: Float,
        padH: Float,
        padV: Float,
        borderColor: Int? = null
    ): Float {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            typeface = Typeface.DEFAULT_BOLD
        }
        val tw = tp.measureText(text)
        val pillW = (tw + padH * 2f).coerceAtMost(672f)
        val pillH = textSize + padV * 2f
        val rect = RectF(x, y, x + pillW, y + pillH)
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        c.drawRoundRect(rect, pillH / 2f, pillH / 2f, fp)
        if (borderColor != null) {
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = borderColor
            }
            c.drawRoundRect(rect, pillH / 2f, pillH / 2f, bp)
        }
        val baseline = y + padV + textSize * 0.82f
        c.drawText(text, x + padH, baseline, tp)
        return y + pillH
    }

    private fun drawPillFlow(
        c: Canvas,
        items: List<String>,
        startX: Float,
        startY: Float,
        maxW: Float,
        fillColor: Int,
        textColor: Int,
        textSize: Float,
        borderColors: List<Int>?,
        padH: Float = 22f,
        padV: Float = 13f,
        gap: Float = 14f
    ): Float {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            typeface = Typeface.DEFAULT_BOLD
        }
        var x = startX
        var y = startY
        val pillH = textSize + padV * 2f
        items.forEachIndexed { idx, raw ->
            val label = raw.take(28)
            val w = (tp.measureText(label) + padH * 2f).coerceAtMost(maxW)
            if (x > startX && x + w > startX + maxW) {
                x = startX
                y += pillH + gap
            }
            drawPill(c, label, x, y, fillColor, textColor, textSize, padH, padV, borderColors?.getOrNull(idx))
            x += w + gap
        }
        return y + pillH
    }

    @Suppress("DEPRECATION")
    private fun drawWrappedText(
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxW: Float,
        color: Int,
        textSize: Float,
        bold: Boolean,
        maxLines: Int
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, tp, maxW.toInt().coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .setLineSpacing(4f, 1.05f)
            .build()
        c.save()
        c.translate(x, y)
        layout.draw(c)
        c.restore()
        return y + layout.height
    }

    private fun uploadPotTexture(dw: Int, dh: Int, tw: Int, th: Int, drawFn: (Canvas, Int, Int) -> Unit): Int {
        val off = createBitmap(dw, dh)
        val cOff = Canvas(off)
        drawFn(cOff, dw, dh)
        // Flip Y for OpenGL bottom-left UV origin while scaling into strict POT bitmap
        val pot = createBitmap(tw, th)
        val cPot = Canvas(pot)
        cPot.translate(0f, th.toFloat())
        cPot.scale(1f, -1f)
        cPot.drawBitmap(off, null, RectF(0f, 0f, tw.toFloat(), th.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        off.recycle()

        val id = IntArray(1)
        GLES20.glGenTextures(1, id, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, pot, 0)
        pot.recycle()
        return id[0]
    }

    // ---------------- Mesh Builders ----------------

    private fun buildAllMeshes() {
        val cHero = buildCardMeshes(2.46f, 3.45f, 0.14f, 0.25f, 6)
        mCardFront = cHero.first; mCardBack = cHero.second; mCardRim = cHero.third
        val cMini = buildCardMeshes(0.68f, 0.96f, 0.05f, 0.08f, 4)
        mMiniCardFront = cMini.first; mMiniCardBack = cMini.second; mMiniCardRim = cMini.third
        mMiniPhone = buildBox(0.32f, 0.56f, 0.06f)
        mSphere = buildSphere(1f, 20, 26)
        mSphereLo = buildSphere(0.16f, 8, 12)
        mCollar = buildCylinder(0.42f, 0.48f, 0.34f, 20)
        mTorus = buildTorus(1.03f, 0.055f, 36, 10)
        mShock = buildTorus(1.0f, 0.075f, 32, 8)
        mShard = buildShard(0.26f)
        mFuse = buildTube(20, 0.065f, 8) { t -> floatArrayOf(sin(t * 2.6f) * 0.42f, 1.12f + t * 0.85f - t * t * 0.32f, cos(t * 2.2f) * 0.16f - 0.16f) }
        mWheelHub = buildCylinder(0.42f, 0.46f, 0.40f, 20)
        mWheelFaceDisc = buildHorizontalDisc(1.98f, 0.16f, 48)
        mWheelRim = buildTorus(2.04f, 0.09f, 40, 10)
        mWheelPin = buildCylinder(0.055f, 0.055f, 0.24f, 8)
        mFlapperArm = buildBox(0.14f, 0.56f, 0.18f)
        mFlapperMount = buildCylinder(0.16f, 0.16f, 0.24f, 12)
        val sliceSpan = (PI.toFloat() * 2f) / 8f
        mWedges = List(8) { i -> buildWedge(0.32f, 1.98f, i * sliceSpan + 0.015f, sliceSpan - 0.03f, 0.28f, 6) }
        mCrownBand = buildCylinder(0.95f, 0.84f, 0.34f, 24)
        mCrownSpikes = buildSpikes(0.84f, 1.06f, 0.15f, 1.02f, 6)
        mCrownBase = buildCylinder(1.25f, 1.38f, 0.22f, 24)
        mConfetti = buildQuad(0.18f, 0.34f)
        mClapBoard = buildBox(3.1f, 2.2f, 0.14f)
        mClapArm = buildBox(3.1f, 0.46f, 0.16f, -1.55f, -0.23f)
        mHingePin = buildSphere(0.14f, 10, 14)
        mOrbRing = buildTorus(1.38f, 0.055f, 28, 8)
        mTablePad = buildBox(3.1f, 0.12f, 4.2f)
        mGyroO = buildTorus(1.75f, 0.09f, 36, 10)
        mGyroM = buildTorus(1.34f, 0.08f, 32, 10)
        mGyroI = buildTorus(0.94f, 0.07f, 28, 8)
        mGaugeBase = buildWedge(0.45f, 2.05f, PI.toFloat(), PI.toFloat(), 0.24f, 20)
        mGB4 = buildWedge(0.55f, 1.98f, 0f, 0.24f, 0.26f, 6)
        mGB3 = buildWedge(0.55f, 1.98f, 0f, 0.56f, 0.25f, 8)
        mGB2 = buildWedge(0.55f, 1.98f, 0f, 0.90f, 0.24f, 10)
        mNeedle = buildBox(0.12f, 1.65f, 0.10f, 0f, -0.82f)
        mCoinDisc = buildCylinder(1.42f, 1.42f, 0.14f, 32)
        mCoinF = buildDisc(1.34f, 32, 0.08f, false)
        mCoinB = buildDisc(1.34f, 32, -0.08f, true)
        mPillar = buildBox(0.28f, 1.8f, 0.28f)
        mBeam = buildBox(2.9f, 0.14f, 0.22f)
        mPan = buildCylinder(0.62f, 0.54f, 0.12f, 20)
        mSpotCone = buildCylinder(0.12f, 0.72f, 2.3f, 20)
        mRingThin = buildTorus(0.65f, 0.045f, 28, 8)
        mBallotBox = buildBox(1.5f, 1.15f, 1.15f)
        mBallotSlot = buildBox(0.85f, 0.12f, 0.20f)
    }

    private fun uploadMesh(pos: List<Float>, norm: List<Float>, uv: List<Float>, idx: List<Short>): Mesh3D {
        fun bufF(arr: List<Float>): Int {
            val id = IntArray(1); GLES20.glGenBuffers(1, id, 0)
            val fb: FloatBuffer = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            arr.forEach { fb.put(it) }; fb.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id[0])
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, arr.size * 4, fb, GLES20.GL_STATIC_DRAW)
            return id[0]
        }
        val ibo = IntArray(1); GLES20.glGenBuffers(1, ibo, 0)
        val sb: ShortBuffer = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        idx.forEach { sb.put(it) }; sb.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo[0])
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, idx.size * 2, sb, GLES20.GL_STATIC_DRAW)
        return Mesh3D(bufF(pos), bufF(norm), bufF(uv), ibo[0], idx.size).also { allMeshes += it }
    }

    private fun buildSphere(r: Float, la: Int, lo: Int): Mesh3D {
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        for (y in 0..la) {
            val v = y.toFloat() / la; val ph = v * PI.toFloat()
            for (x in 0..lo) {
                val u0 = x.toFloat() / lo; val th = u0 * PI.toFloat() * 2f
                val nx = -cos(th) * sin(ph); val ny = cos(ph); val nz = sin(th) * sin(ph)
                p += nx * r; p += ny * r; p += nz * r; n += nx; n += ny; n += nz; u += u0; u += 1f - v
            }
        }
        for (y in 0 until la) for (x in 0 until lo) {
            val a = (y * (lo + 1) + x).toShort(); val b = (a + lo + 1).toShort()
            ix += a; ix += b; ix += (a + 1).toShort(); ix += b; ix += (b + 1).toShort(); ix += (a + 1).toShort()
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildCylinder(rt: Float, rb: Float, h: Float, s: Int): Mesh3D {
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        val hh = h * 0.5f; val sl = (rb - rt) / h
        for (y in 0..1) {
            val r = if (y == 0) rt else rb; val py = if (y == 0) hh else -hh
            for (i in 0..s) {
                val u0 = i.toFloat() / s; val th = u0 * PI.toFloat() * 2f; val cx = cos(th); val sz = sin(th)
                val nm = normVec(cx, sl, sz)
                p += cx * r; p += py; p += sz * r; n += nm[0]; n += nm[1]; n += nm[2]; u += u0; u += 1f - y
            }
        }
        for (i in 0 until s) { val a = i.toShort(); val b = (i + s + 1).toShort(); ix += a; ix += (a + 1).toShort(); ix += b; ix += b; ix += (a + 1).toShort(); ix += (b + 1).toShort() }
        for (top in listOf(true, false)) {
            val bs = (p.size / 3).toShort(); val py = if (top) hh else -hh; val ny = if (top) 1f else -1f; val r = if (top) rt else rb
            p += 0f; p += py; p += 0f; n += 0f; n += ny; n += 0f; u += 0.5f; u += 0.5f
            for (i in 0..s) { val th = (i.toFloat() / s) * PI.toFloat() * 2f; p += cos(th) * r; p += py; p += sin(th) * r; n += 0f; n += ny; n += 0f; u += 0.5f + 0.5f * cos(th); u += 0.5f + 0.5f * sin(th) }
            for (i in 0 until s) { if (top) { ix += bs; ix += (bs + 1 + i + 1).toShort(); ix += (bs + 1 + i).toShort() } else { ix += bs; ix += (bs + 1 + i).toShort(); ix += (bs + 1 + i + 1).toShort() } }
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildHorizontalDisc(r: Float, y: Float, s: Int): Mesh3D {
        val p = mutableListOf(0f, y, 0f)
        val n = mutableListOf(0f, 1f, 0f)
        val u = mutableListOf(0.5f, 0.5f)
        val ix = mutableListOf<Short>()
        for (i in 0..s) {
            val th = (i.toFloat() / s) * PI.toFloat() * 2f
            val x = cos(th) * r
            val z = sin(th) * r
            p += x; p += y; p += z
            n += 0f; n += 1f; n += 0f
            // Matches uploadPotTexture Y-flip so -Z (12 o'clock) maps to Canvas top (y=0)
            u += 0.5f + (x / (2f * r))
            u += 0.5f - (z / (2f * r))
        }
        // Winding order CCW viewed from +Y so back-face culling keeps top visible
        for (i in 0 until s) {
            ix += 0
            ix += (1 + i + 1).toShort()
            ix += (1 + i).toShort()
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildDisc(r: Float, s: Int, z: Float, bk: Boolean): Mesh3D {
        val nz = if (bk) -1f else 1f
        val p = mutableListOf(0f, 0f, z); val n = mutableListOf(0f, 0f, nz); val u = mutableListOf(0.5f, 0.5f); val ix = mutableListOf<Short>()
        for (i in 0..s) { val th = (i.toFloat() / s) * PI.toFloat() * 2f; val c = cos(th); val sn = sin(th); p += c * r; p += sn * r; p += z; n += 0f; n += 0f; n += nz; u += if (bk) 0.5f - 0.5f * c else 0.5f + 0.5f * c; u += 0.5f + 0.5f * sn }
        for (i in 0 until s) { if (bk) { ix += 0; ix += (1 + i + 1).toShort(); ix += (1 + i).toShort() } else { ix += 0; ix += (1 + i).toShort(); ix += (1 + i + 1).toShort() } }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildTorus(R: Float, r: Float, mj: Int, mn: Int): Mesh3D {
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        for (j in 0..mj) {
            val u0 = j.toFloat() / mj; val ph = u0 * PI.toFloat() * 2f; val cp = cos(ph); val sp = sin(ph)
            for (i in 0..mn) {
                val v = i.toFloat() / mn; val th = v * PI.toFloat() * 2f; val ct = cos(th); val st = sin(th)
                p += (R + r * ct) * cp; p += r * st; p += (R + r * ct) * sp; n += ct * cp; n += st; n += ct * sp; u += u0; u += v
            }
        }
        for (j in 0 until mj) for (i in 0 until mn) {
            val a = (j * (mn + 1) + i).toShort(); val b = ((j + 1) * (mn + 1) + i).toShort()
            ix += a; ix += (a + 1).toShort(); ix += b; ix += b; ix += (a + 1).toShort(); ix += (b + 1).toShort()
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildBox(w: Float, h: Float, d: Float, px: Float = 0f, py: Float = 0f): Mesh3D {
        val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
        val faces = listOf(
            floatArrayOf(0f, 0f, 1f) to arrayOf(floatArrayOf(-hw, -hh, hd), floatArrayOf(hw, -hh, hd), floatArrayOf(hw, hh, hd), floatArrayOf(-hw, hh, hd)),
            floatArrayOf(0f, 0f, -1f) to arrayOf(floatArrayOf(hw, -hh, -hd), floatArrayOf(-hw, -hh, -hd), floatArrayOf(-hw, hh, -hd), floatArrayOf(hw, hh, -hd)),
            floatArrayOf(1f, 0f, 0f) to arrayOf(floatArrayOf(hw, -hh, hd), floatArrayOf(hw, -hh, -hd), floatArrayOf(hw, hh, -hd), floatArrayOf(hw, hh, hd)),
            floatArrayOf(-1f, 0f, 0f) to arrayOf(floatArrayOf(-hw, -hh, -hd), floatArrayOf(-hw, -hh, hd), floatArrayOf(-hw, hh, hd), floatArrayOf(-hw, hh, -hd)),
            floatArrayOf(0f, 1f, 0f) to arrayOf(floatArrayOf(-hw, hh, hd), floatArrayOf(hw, hh, hd), floatArrayOf(hw, hh, -hd), floatArrayOf(-hw, hh, -hd)),
            floatArrayOf(0f, -1f, 0f) to arrayOf(floatArrayOf(-hw, -hh, -hd), floatArrayOf(hw, -hh, -hd), floatArrayOf(hw, -hh, hd), floatArrayOf(-hw, -hh, hd))
        )
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        faces.forEachIndexed { fi, (nm, corners) ->
            val b = (fi * 4).toShort()
            corners.forEachIndexed { ci, pt ->
                p += pt[0] - px; p += pt[1] - py; p += pt[2]
                n += nm[0]; n += nm[1]; n += nm[2]
                u += if (ci == 1 || ci == 2) 1f else 0f
                u += if (ci >= 2) 1f else 0f
            }
            ix += b; ix += (b + 1).toShort(); ix += (b + 2).toShort(); ix += b; ix += (b + 2).toShort(); ix += (b + 3).toShort()
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildShard(r: Float): Mesh3D {
        val pts = arrayOf(floatArrayOf(0f, r * 1.3f, 0f), floatArrayOf(-r, -r * 0.7f, r * 0.8f), floatArrayOf(r * 1.1f, -r * 0.6f, r * 0.6f), floatArrayOf(0f, -r * 0.8f, -r))
        val fc = arrayOf(intArrayOf(0, 1, 2), intArrayOf(0, 2, 3), intArrayOf(0, 3, 1), intArrayOf(1, 3, 2))
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        fc.forEachIndexed { fi, f ->
            val a = pts[f[0]]; val b = pts[f[1]]; val c = pts[f[2]]
            val nm = crossNorm(b[0] - a[0], b[1] - a[1], b[2] - a[2], c[0] - a[0], c[1] - a[1], c[2] - a[2])
            val bs = (fi * 3).toShort()
            listOf(a, b, c).forEach { pt -> p += pt[0]; p += pt[1]; p += pt[2]; n += nm[0]; n += nm[1]; n += nm[2]; u += 0.5f; u += 0.5f }
            ix += bs; ix += (bs + 1).toShort(); ix += (bs + 2).toShort()
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildWedge(ir: Float, or: Float, sa: Float, sw: Float, h: Float, s: Int): Mesh3D {
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        val hy = h * 0.5f; val ang = FloatArray(s + 1) { i -> sa + (i.toFloat() / s) * sw }
        fun q(p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray, nm: FloatArray) {
            val b = (p.size / 3).toShort()
            listOf(p0, p1, p2, p3).forEachIndexed { k, pt -> p += pt[0]; p += pt[1]; p += pt[2]; n += nm[0]; n += nm[1]; n += nm[2]; u += if (k == 1 || k == 2) 1f else 0f; u += if (k >= 2) 1f else 0f }
            ix += b; ix += (b + 1).toShort(); ix += (b + 2).toShort(); ix += b; ix += (b + 2).toShort(); ix += (b + 3).toShort()
        }
        for (i in 0 until s) {
            val a0 = ang[i]; val a1 = ang[i + 1]; val c0 = cos(a0); val s0 = sin(a0); val c1 = cos(a1); val s1 = sin(a1); val mA = (a0 + a1) * 0.5f
            q(floatArrayOf(c1 * ir, hy, s1 * ir), floatArrayOf(c1 * or, hy, s1 * or), floatArrayOf(c0 * or, hy, s0 * or), floatArrayOf(c0 * ir, hy, s0 * ir), floatArrayOf(0f, 1f, 0f))
            q(floatArrayOf(c0 * ir, -hy, s0 * ir), floatArrayOf(c0 * or, -hy, s0 * or), floatArrayOf(c1 * or, -hy, s1 * or), floatArrayOf(c1 * ir, -hy, s1 * ir), floatArrayOf(0f, -1f, 0f))
            q(floatArrayOf(c0 * or, hy, s0 * or), floatArrayOf(c1 * or, hy, s1 * or), floatArrayOf(c1 * or, -hy, s1 * or), floatArrayOf(c0 * or, -hy, s0 * or), floatArrayOf(cos(mA), 0f, sin(mA)))
            q(floatArrayOf(c1 * ir, hy, s1 * ir), floatArrayOf(c0 * ir, hy, s0 * ir), floatArrayOf(c0 * ir, -hy, s0 * ir), floatArrayOf(c1 * ir, -hy, s1 * ir), floatArrayOf(-cos(mA), 0f, -sin(mA)))
        }
        val cs = cos(sa); val ss = sin(sa); val ce = cos(sa + sw); val se = sin(sa + sw)
        q(floatArrayOf(cs * ir, hy, ss * ir), floatArrayOf(cs * or, hy, ss * or), floatArrayOf(cs * or, -hy, ss * or), floatArrayOf(cs * ir, -hy, ss * ir), floatArrayOf(ss, 0f, -cs))
        q(floatArrayOf(ce * or, hy, se * or), floatArrayOf(ce * ir, hy, se * ir), floatArrayOf(ce * ir, -hy, se * ir), floatArrayOf(ce * or, -hy, se * or), floatArrayOf(-se, 0f, ce))
        return uploadMesh(p, n, u, ix)
    }

    private fun buildCardMeshes(w: Float, h: Float, d: Float, rad: Float, cs: Int): Triple<Mesh3D, Mesh3D, Mesh3D> {
        val pts = mutableListOf<Pair<Float, Float>>()
        listOf(
            floatArrayOf(w / 2f - rad, h / 2f - rad, 0f, (PI / 2).toFloat()),
            floatArrayOf(-w / 2f + rad, h / 2f - rad, (PI / 2).toFloat(), PI.toFloat()),
            floatArrayOf(-w / 2f + rad, -h / 2f + rad, PI.toFloat(), (PI * 1.5).toFloat()),
            floatArrayOf(w / 2f - rad, -h / 2f + rad, (PI * 1.5).toFloat(), (PI * 2).toFloat())
        ).forEach { (cx, cy, a0, a1) ->
            for (i in 0..cs) {
                val a = a0 + (i.toFloat() / cs) * (a1 - a0)
                pts += (cx + cos(a) * rad) to (cy + sin(a) * rad)
            }
        }
        val nPts = pts.size; val hz = d * 0.5f
        val fp = mutableListOf(0f, 0f, hz); val fn = mutableListOf(0f, 0f, 1f); val fu = mutableListOf(0.5f, 0.5f); val fi = mutableListOf<Short>()
        val bp = mutableListOf(0f, 0f, -hz); val bn = mutableListOf(0f, 0f, -1f); val bu = mutableListOf(0.5f, 0.5f); val bi = mutableListOf<Short>()
        val rp = mutableListOf<Float>(); val rn = mutableListOf<Float>(); val ru = mutableListOf<Float>(); val ri = mutableListOf<Short>()
        pts.forEach { (x, y) ->
            fp += x; fp += y; fp += hz; fn += 0f; fn += 0f; fn += 1f; fu += (x + w / 2f) / w; fu += (y + h / 2f) / h
            bp += x; bp += y; bp += -hz; bn += 0f; bn += 0f; bn += -1f; bu += 1f - (x + w / 2f) / w; bu += (y + h / 2f) / h
        }
        for (i in 0 until nPts) {
            fi += 0; fi += (1 + i).toShort(); fi += (1 + (i + 1) % nPts).toShort()
            bi += 0; bi += (1 + (i + 1) % nPts).toShort(); bi += (1 + i).toShort()
        }
        for (i in 0 until nPts) {
            val p0 = pts[i]; val p1 = pts[(i + 1) % nPts]
            val dx = p1.first - p0.first; val dy = p1.second - p0.second
            val nm = normVec(dy, -dx, 0f); val b = (rp.size / 3).toShort()
            rp += p0.first; rp += p0.second; rp += hz; rp += p0.first; rp += p0.second; rp += -hz
            rp += p1.first; rp += p1.second; rp += -hz; rp += p1.first; rp += p1.second; rp += hz
            repeat(4) { rn += nm[0]; rn += nm[1]; rn += nm[2] }
            ru += 0f; ru += 1f; ru += 1f; ru += 1f; ru += 1f; ru += 0f; ru += 0f; ru += 0f
            ri += b; ri += (b + 1).toShort(); ri += (b + 2).toShort(); ri += b; ri += (b + 2).toShort(); ri += (b + 3).toShort()
        }
        return Triple(uploadMesh(fp, fn, fu, fi), uploadMesh(bp, bn, bu, bi), uploadMesh(rp, rn, ru, ri))
    }

    private fun buildTube(st: Int, r: Float, rs: Int, fn: (Float) -> FloatArray): Mesh3D {
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        val ct = Array(st + 1) { i -> fn(i.toFloat() / st) }
        for (i in 0..st) {
            val pt = ct[i]; val pN = ct[min(i + 1, st)]; val pP = ct[max(i - 1, 0)]
            val tv = normVec(pN[0] - pP[0], pN[1] - pP[1], pN[2] - pP[2])
            val up = if (abs(tv[2]) < 0.9f) floatArrayOf(0f, 0f, 1f) else floatArrayOf(1f, 0f, 0f)
            val bv = crossNorm(tv[0], tv[1], tv[2], up[0], up[1], up[2])
            val nv = crossNorm(bv[0], bv[1], bv[2], tv[0], tv[1], tv[2])
            for (j in 0..rs) {
                val th = (j.toFloat() / rs) * PI.toFloat() * 2f; val cs = cos(th); val sn = sin(th)
                val nx = nv[0] * cs + bv[0] * sn; val ny = nv[1] * cs + bv[1] * sn; val nz = nv[2] * cs + bv[2] * sn
                p += pt[0] + nx * r; p += pt[1] + ny * r; p += pt[2] + nz * r; n += nx; n += ny; n += nz; u += i.toFloat() / st; u += j.toFloat() / rs
            }
        }
        for (i in 0 until st) for (j in 0 until rs) {
            val a = (i * (rs + 1) + j).toShort(); val b = (a + rs + 1).toShort()
            ix += a; ix += (a + 1).toShort(); ix += b; ix += b; ix += (a + 1).toShort(); ix += (b + 1).toShort()
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildSpikes(rb: Float, rt: Float, by: Float, py: Float, pts: Int): Mesh3D {
        val p = mutableListOf<Float>(); val n = mutableListOf<Float>(); val u = mutableListOf<Float>(); val ix = mutableListOf<Short>()
        val ts = pts * 2; val tk = 0.08f
        fun tr(a: FloatArray, b: FloatArray, c: FloatArray) {
            val nm = crossNorm(b[0] - a[0], b[1] - a[1], b[2] - a[2], c[0] - a[0], c[1] - a[1], c[2] - a[2])
            val bs = (p.size / 3).toShort()
            listOf(a, b, c).forEach { pt -> p += pt[0]; p += pt[1]; p += pt[2]; n += nm[0]; n += nm[1]; n += nm[2]; u += 0.5f; u += 0.5f }
            ix += bs; ix += (bs + 1).toShort(); ix += (bs + 2).toShort()
        }
        for (i in 0 until ts) {
            val t0 = (i.toFloat() / ts) * PI.toFloat() * 2f; val t1 = ((i + 1).toFloat() / ts) * PI.toFloat() * 2f
            val pk = i % 2 == 0; val y0 = if (pk) py else by + 0.18f; val y1 = if (!pk) py else by + 0.18f
            val r0 = if (pk) rt else rb + 0.04f; val r1 = if (!pk) rt else rb + 0.04f
            val b0o = floatArrayOf(cos(t0) * (rb + tk), by, sin(t0) * (rb + tk)); val b1o = floatArrayOf(cos(t1) * (rb + tk), by, sin(t1) * (rb + tk))
            val t0o = floatArrayOf(cos(t0) * (r0 + tk * 0.7f), y0, sin(t0) * (r0 + tk * 0.7f)); val t1o = floatArrayOf(cos(t1) * (r1 + tk * 0.7f), y1, sin(t1) * (r1 + tk * 0.7f))
            val b0i = floatArrayOf(cos(t0) * (rb - tk), by, sin(t0) * (rb - tk)); val b1i = floatArrayOf(cos(t1) * (rb - tk), by, sin(t1) * (rb - tk))
            val t0i = floatArrayOf(cos(t0) * (r0 - tk * 0.7f), y0, sin(t0) * (r0 - tk * 0.7f)); val t1i = floatArrayOf(cos(t1) * (r1 - tk * 0.7f), y1, sin(t1) * (r1 - tk * 0.7f))
            tr(b0o, t0o, t1o); tr(b0o, t1o, b1o); tr(b1i, t1i, t0i); tr(b1i, t0i, b0i); tr(t0o, t0i, t1i); tr(t0o, t1i, t1o)
        }
        return uploadMesh(p, n, u, ix)
    }

    private fun buildQuad(w: Float, h: Float): Mesh3D {
        val hw = w * 0.5f; val hh = h * 0.5f
        return uploadMesh(
            listOf(-hw, -hh, 0f, hw, -hh, 0f, hw, hh, 0f, -hw, hh, 0f),
            listOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f),
            listOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f),
            listOf(0, 1, 2, 0, 2, 3)
        )
    }

    private fun cleanup() {
        runCatching {
            textures.values.forEach { GLES20.glDeleteTextures(1, intArrayOf(it), 0) }
            textures.clear()
            allMeshes.forEach { m ->
                GLES20.glDeleteBuffers(4, intArrayOf(m.vboPos, m.vboNorm, m.vboUv, m.ibo), 0)
            }
            allMeshes.clear()
            if (program != 0) {
                GLES20.glDeleteProgram(program)
                program = 0
            }
        }
        runCatching {
            val e = egl ?: return@runCatching
            if (eglDisplay != EGL10.EGL_NO_DISPLAY) {
                e.eglMakeCurrent(eglDisplay, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
                if (eglSurface != EGL10.EGL_NO_SURFACE) e.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext != EGL10.EGL_NO_CONTEXT) e.eglDestroyContext(eglDisplay, eglContext)
                e.eglTerminate(eglDisplay)
            }
        }
        eglSurface = EGL10.EGL_NO_SURFACE
        eglContext = EGL10.EGL_NO_CONTEXT
        eglDisplay = EGL10.EGL_NO_DISPLAY
    }

    private companion object {
        val WHITE3 = floatArrayOf(1f, 1f, 1f)
        val ZERO3 = floatArrayOf(0f, 0f, 0f)
        val DEFAULT_FRESNEL = floatArrayOf(0.8f, 0.8f, 1f)

        const val VERT_SRC = """
            attribute vec3 aPos, aNorm;
            attribute vec2 aUv;
            uniform mat4 uProj, uView, uModel;
            uniform mat3 uNormalMat;
            varying vec3 vWorldPos, vWorldNorm;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNorm = normalize(uNormalMat * aNorm);
                vUv = aUv;
                gl_Position = uProj * uView * wp;
            }
        """

        const val FRAG_SRC = """
            precision mediump float;
            varying vec3 vWorldPos, vWorldNorm;
            varying vec2 vUv;
            uniform vec3 uCamPos, uBaseColor, uEmissive, uDirLightDir, uDirLightCol, uSkyCol, uGroundCol, uPointPos, uPointCol, uFresnelCol;
            uniform float uRoughness, uMetalness, uHoloStrength, uRimAmount, uTime, uUseTex, uPointIntensity, uFresnelPower;
            uniform sampler2D uTex;
            vec3 acesFilm(vec3 x) { return clamp((x*(2.51*x+0.03))/(x*(2.43*x+0.59)+0.14), 0.0, 1.0); }
            vec3 safeNorm(vec3 v, vec3 fb) { float l = length(v); return l > 0.0005 ? v / l : fb; }
            void main() {
                vec3 N = safeNorm(vWorldNorm, vec3(0.0, 0.0, 1.0));
                if (!gl_FrontFacing) N = -N;
                vec3 V = safeNorm(uCamPos - vWorldPos, vec3(0.0, 0.0, 1.0));
                vec3 albedo = uBaseColor;
                if (uUseTex > 0.5) {
                    vec4 tx = texture2D(uTex, vUv);
                    vec3 c = max(tx.rgb, vec3(0.0));
                    albedo *= c * (c * (c * 0.305306 + 0.682171) + 0.012523);
                }
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uGroundCol, uSkyCol, hemi) * albedo * (1.0 - uMetalness * 0.42);
                vec3 L = safeNorm(uDirLightDir, vec3(0.0, 1.0, 0.0));
                vec3 H = safeNorm(L + V, N);
                float ndl = max(dot(N, L), 0.0);
                float shin = mix(72.0, 10.0, clamp(uRoughness, 0.08, 1.0));
                float specR = pow(clamp(dot(N, H), 0.001, 1.0), shin);
                float specS = mix(0.08, 0.46, uMetalness) * (1.0 - uRoughness * 0.8);
                vec3 specT = mix(vec3(1.0), albedo, uMetalness);
                vec3 direct = (albedo * (1.0 - uMetalness * 0.5) * ndl + specT * specR * specS) * uDirLightCol;
                vec3 pV = uPointPos - vWorldPos;
                float pD2 = max(dot(pV, pV), 0.40);
                vec3 pL = safeNorm(pV, L);
                vec3 pH = safeNorm(pL + V, N);
                float pSpec = pow(clamp(dot(N, pH), 0.001, 1.0), shin * 0.8) * specS * 0.55;
                float atten = uPointIntensity / (1.0 + pD2 * 1.45);
                vec3 pointC = (albedo * max(dot(N, pL), 0.0) + specT * pSpec) * uPointCol * atten;
                float ndv = clamp(dot(N, V), 0.0, 1.0);
                float fres = pow(clamp(1.0 - ndv, 0.001, 1.0), max(uFresnelPower, 2.5));
                vec3 holo = 0.5 + 0.5 * cos(vec3(0.0, 2.09, 4.18) + (V.x * 2.4 + V.y * 1.6 + uTime * 1.1));
                vec3 rimG = mix(uFresnelCol, holo, uHoloStrength) * fres * uRimAmount;
                vec3 hdr = max(ambient + direct + pointC + rimG + uEmissive, vec3(0.0));
                gl_FragColor = vec4(pow(max(acesFilm(hdr), vec3(0.0005)), vec3(0.454545)), 1.0);
            }
        """

        fun springStep(v: Float, vel: Float, tgt: Float, k: Float, d: Float, dt: Float): Pair<Float, Float> {
            val f = (tgt - v) * k
            val nv = vel + (f - vel * d) * dt
            return (v + nv * dt) to nv
        }

        fun Color.toLin3(): FloatArray = floatArrayOf(red.pow(2.2f), green.pow(2.2f), blue.pow(2.2f))

        fun normVec(x: Float, y: Float, z: Float): FloatArray {
            val l = hypot(hypot(x, y), z).coerceAtLeast(1e-5f)
            return floatArrayOf(x / l, y / l, z / l)
        }

        fun crossNorm(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): FloatArray =
            normVec(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx)

        fun computeNormalMat3(m: FloatArray, out: FloatArray) {
            val a00 = m[0]; val a01 = m[1]; val a02 = m[2]
            val a10 = m[4]; val a11 = m[5]; val a12 = m[6]
            val a20 = m[8]; val a21 = m[9]; val a22 = m[10]
            val b01 = a22 * a11 - a12 * a21
            val b11 = -a22 * a10 + a12 * a20
            val b21 = a21 * a10 - a11 * a20
            var d = a00 * b01 + a01 * b11 + a02 * b21
            if (abs(d) < 1e-6f) {
                out[0] = 1f; out[1] = 0f; out[2] = 0f
                out[3] = 0f; out[4] = 1f; out[5] = 0f
                out[6] = 0f; out[7] = 0f; out[8] = 1f
                return
            }
            d = 1f / d
            out[0] = b01 * d; out[1] = (-a22 * a01 + a02 * a21) * d; out[2] = (a12 * a01 - a02 * a11) * d
            out[3] = b11 * d; out[4] = (a22 * a00 - a02 * a20) * d; out[5] = (-a12 * a00 + a02 * a10) * d
            out[6] = b21 * d; out[7] = (-a21 * a00 + a01 * a20) * d; out[8] = (a11 * a00 - a01 * a10) * d
        }

        fun copyMat(src: FloatArray, dst: FloatArray) {
            System.arraycopy(src, 0, dst, 0, 16)
        }
    }
}
