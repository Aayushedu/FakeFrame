package com.fakeframes.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

enum class HapticEvent {
    TAP,
    SELECT,
    CONFIRM,
    BUZZ,
    SUCCESS,
    ERROR,
    TICK,
    SPIN,
    WIN,
    CARD_FLIP,
    WHEEL_LAND
}

@Immutable
class AppFeedbackService(
    private val context: Context,
    private val view: View?,
    private val composeHaptics: HapticFeedback?,
    var hapticsEnabled: Boolean,
    var soundEnabled: Boolean,
    var reducedMotion: Boolean
) {
    private var lastHapticAtMs = 0L
    private var lastSegmentTickMs = 0L

    @Volatile
    private var soundPool: SoundPool? = null
    private val sampleIds = ConcurrentHashMap<Int, Int>()
    private val loadedIds: MutableSet<Int> = Collections.newSetFromMap(ConcurrentHashMap())

    suspend fun preloadSoundsOffMainThread() {
        if (soundPool != null) return
        withContext(Dispatchers.IO) {
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build()
                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loadedIds.add(sampleId)
                }
                val raws = listOf(
                    R.raw.sfx_wheel_tick,
                    R.raw.sfx_soft_tap,
                    R.raw.sfx_card_flip,
                    R.raw.sfx_wheel_land,
                    R.raw.sfx_win_fanfare
                )
                raws.forEach { resId ->
                    sampleIds[resId] = pool.load(context, resId, 1)
                }
                soundPool = pool
            }
        }
    }

    fun release() {
        runCatching { soundPool?.release() }
        soundPool = null
        sampleIds.clear()
        loadedIds.clear()
    }

    private fun playSample(resId: Int, volume: Float = 0.72f, rate: Float = 1f): Boolean {
        if (!soundEnabled) return false
        val pool = soundPool ?: return false
        val id = sampleIds[resId] ?: return false
        if (id !in loadedIds) return false
        return runCatching {
            pool.play(id, volume, volume, 1, 0, rate.coerceIn(0.6f, 1.5f)) != 0
        }.getOrDefault(false)
    }

    fun tickSegment(speedRate: Float = 1.0f) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastSegmentTickMs < 38L) return
        lastSegmentTickMs = now
        if (soundEnabled) {
            playSample(R.raw.sfx_wheel_tick, volume = 0.58f, rate = speedRate)
        }
        if (hapticsEnabled && !reducedMotion) {
            runCatching {
                composeHaptics?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    private fun resolveVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) {
            val vm = context.getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun haptic(event: String) {
        val parsed = when (event.lowercase()) {
            "tap" -> HapticEvent.TAP
            "select" -> HapticEvent.SELECT
            "confirm" -> HapticEvent.CONFIRM
            "buzz" -> HapticEvent.BUZZ
            "success" -> HapticEvent.SUCCESS
            "error" -> HapticEvent.ERROR
            "tick" -> HapticEvent.TICK
            "spin" -> HapticEvent.SPIN
            "win" -> HapticEvent.WIN
            "card_flip" -> HapticEvent.CARD_FLIP
            "wheel_land" -> HapticEvent.WHEEL_LAND
            else -> HapticEvent.TAP
        }
        haptic(parsed)
    }

    fun haptic(event: HapticEvent) {
        if (!hapticsEnabled || reducedMotion) return
        val now = System.currentTimeMillis()
        if (now - lastHapticAtMs < 50L) return
        lastHapticAtMs = now

        runCatching {
            val vibrator = resolveVibrator()
            val hasMotor = vibrator?.hasVibrator() == true
            if (hasMotor && Build.VERSION.SDK_INT >= 26) {
                val effect: VibrationEffect = when (event) {
                    HapticEvent.TAP, HapticEvent.CARD_FLIP -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    } else {
                        VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    HapticEvent.SELECT -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    } else {
                        VibrationEffect.createOneShot(15L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    HapticEvent.CONFIRM, HapticEvent.WHEEL_LAND -> VibrationEffect.createOneShot(25L, 175)
                    HapticEvent.BUZZ -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    } else {
                        VibrationEffect.createOneShot(40L, 230)
                    }
                    HapticEvent.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0L, 20L, 40L, 20L), -1)
                    HapticEvent.ERROR -> VibrationEffect.createWaveform(longArrayOf(0L, 40L, 60L, 40L), -1)
                    HapticEvent.TICK -> VibrationEffect.createOneShot(12L, 120)
                    HapticEvent.SPIN -> VibrationEffect.createWaveform(longArrayOf(0L, 12L, 55L, 14L, 65L, 18L, 85L, 28L), -1)
                    HapticEvent.WIN -> VibrationEffect.createWaveform(longArrayOf(0L, 22L, 50L, 22L, 60L, 75L), -1)
                }
                vibrator.vibrate(effect)
            } else if (hasMotor) {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(
                    when (event) {
                        HapticEvent.TAP, HapticEvent.TICK, HapticEvent.CARD_FLIP -> 10L
                        HapticEvent.SELECT -> 15L
                        HapticEvent.CONFIRM, HapticEvent.WHEEL_LAND -> 25L
                        HapticEvent.BUZZ, HapticEvent.ERROR, HapticEvent.WIN -> 40L
                        HapticEvent.SUCCESS, HapticEvent.SPIN -> 20L
                    }
                )
            } else {
                val feedbackType = if (event == HapticEvent.BUZZ || event == HapticEvent.ERROR) {
                    HapticFeedbackType.LongPress
                } else {
                    HapticFeedbackType.TextHandleMove
                }
                composeHaptics?.performHapticFeedback(feedbackType)
            }
        }
    }

    fun playSound(event: HapticEvent) {
        if (!soundEnabled) return
        runCatching {
            when (event) {
                HapticEvent.TAP, HapticEvent.SELECT -> {
                    if (!playSample(R.raw.sfx_soft_tap, volume = 0.50f)) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.CARD_FLIP -> {
                    if (!playSample(R.raw.sfx_card_flip, volume = 0.72f)) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.WHEEL_LAND -> {
                    if (!playSample(R.raw.sfx_wheel_land, volume = 0.78f)) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.CONFIRM, HapticEvent.SUCCESS -> {
                    if (!playSample(R.raw.sfx_soft_tap, volume = 0.65f, rate = 1.15f)) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.WIN -> {
                    if (!playSample(R.raw.sfx_win_fanfare, volume = 0.80f)) {
                        val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 34)
                        tg.startTone(ToneGenerator.TONE_PROP_ACK, 90)
                        view?.postDelayed({ runCatching { tg.release() } }, 180L) ?: tg.release()
                    }
                }
                HapticEvent.TICK -> {
                    if (!playSample(R.raw.sfx_wheel_tick, volume = 0.45f, rate = 0.95f)) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.SPIN -> {
                    playSample(R.raw.sfx_wheel_tick, volume = 0.60f, rate = 1.15f)
                }
                HapticEvent.ERROR, HapticEvent.BUZZ -> {
                    val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 34)
                    tg.startTone(ToneGenerator.TONE_PROP_NACK, 110)
                    view?.postDelayed({ runCatching { tg.release() } }, 180L) ?: tg.release()
                }
            }
        }
    }

    fun trigger(event: HapticEvent) {
        haptic(event)
        playSound(event)
    }
}

val LocalFeedback = staticCompositionLocalOf<AppFeedbackService?> { null }

@Composable
fun rememberFeedbackService(
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    reducedMotion: Boolean
): AppFeedbackService {
    val context = LocalContext.current.applicationContext
    val view = LocalView.current
    val composeHaptics = LocalHapticFeedback.current
    val service = remember(context, view, composeHaptics) {
        AppFeedbackService(
            context = context,
            view = view,
            composeHaptics = composeHaptics,
            hapticsEnabled = hapticsEnabled,
            soundEnabled = soundEnabled,
            reducedMotion = reducedMotion
        )
    }.apply {
        this.hapticsEnabled = hapticsEnabled
        this.soundEnabled = soundEnabled
        this.reducedMotion = reducedMotion
    }
    LaunchedEffect(service) {
        service.preloadSoundsOffMainThread()
    }
    DisposableEffect(service) {
        onDispose { service.release() }
    }
    return service
}
