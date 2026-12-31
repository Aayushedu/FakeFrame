package com.fakeframes.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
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
import java.util.concurrent.ThreadLocalRandom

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
    WHEEL_LAND,
    BOMB_TICK,
    BOMB_EXPLODE,
    SWIPE_STEP,
    TILT_CORRECT,
    TILT_SKIP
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
                    R.raw.sfx_win_fanfare,
                    R.raw.sfx_bomb_blast,
                    R.raw.sfx_buzzer,
                    R.raw.sfx_urgent_tick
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

    private fun microPitchRate(baseRate: Float, spread: Float = 0.045f): Float {
        val offset = (ThreadLocalRandom.current().nextFloat() * 2f - 1f) * spread
        return (baseRate + offset).coerceIn(0.6f, 1.5f)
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
            playSample(R.raw.sfx_wheel_tick, volume = 0.58f, rate = microPitchRate(speedRate, spread = 0.03f))
        }
        if (hapticsEnabled) {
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
            "bomb_tick" -> HapticEvent.BOMB_TICK
            "bomb_explode" -> HapticEvent.BOMB_EXPLODE
            "swipe_step" -> HapticEvent.SWIPE_STEP
            "tilt_correct" -> HapticEvent.TILT_CORRECT
            "tilt_skip" -> HapticEvent.TILT_SKIP
            else -> HapticEvent.TAP
        }
        haptic(parsed)
    }

    fun haptic(event: HapticEvent) {
        if (!hapticsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastHapticAtMs < 50L) return
        lastHapticAtMs = now

        runCatching {
            val vibrator = resolveVibrator()
            val hasMotor = vibrator?.hasVibrator() == true
            if (hasMotor && Build.VERSION.SDK_INT >= 26) {
                val effect: VibrationEffect = when (event) {
                    HapticEvent.TAP, HapticEvent.CARD_FLIP, HapticEvent.SWIPE_STEP, HapticEvent.TILT_SKIP -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    } else {
                        VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    HapticEvent.SELECT -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    } else {
                        VibrationEffect.createOneShot(15L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    HapticEvent.CONFIRM, HapticEvent.WHEEL_LAND, HapticEvent.TILT_CORRECT -> VibrationEffect.createOneShot(25L, 185)
                    HapticEvent.BUZZ -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    } else {
                        VibrationEffect.createOneShot(40L, 230)
                    }
                    HapticEvent.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0L, 20L, 40L, 20L), -1)
                    HapticEvent.ERROR -> VibrationEffect.createWaveform(longArrayOf(0L, 40L, 60L, 40L), -1)
                    HapticEvent.TICK, HapticEvent.BOMB_TICK -> VibrationEffect.createOneShot(14L, 150)
                    HapticEvent.BOMB_EXPLODE -> VibrationEffect.createWaveform(longArrayOf(0L, 70L, 35L, 95L, 35L, 130L), -1)
                    HapticEvent.SPIN -> VibrationEffect.createWaveform(longArrayOf(0L, 12L, 55L, 14L, 65L, 18L, 85L, 28L), -1)
                    HapticEvent.WIN -> VibrationEffect.createWaveform(longArrayOf(0L, 22L, 50L, 22L, 60L, 75L), -1)
                }
                vibrator.vibrate(effect)
            } else if (hasMotor) {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(
                    when (event) {
                        HapticEvent.TAP, HapticEvent.TICK, HapticEvent.CARD_FLIP, HapticEvent.SWIPE_STEP, HapticEvent.TILT_SKIP -> 10L
                        HapticEvent.SELECT, HapticEvent.BOMB_TICK -> 15L
                        HapticEvent.CONFIRM, HapticEvent.WHEEL_LAND, HapticEvent.TILT_CORRECT -> 25L
                        HapticEvent.BUZZ, HapticEvent.ERROR, HapticEvent.WIN -> 40L
                        HapticEvent.BOMB_EXPLODE -> 120L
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
                HapticEvent.TAP, HapticEvent.SELECT, HapticEvent.SWIPE_STEP, HapticEvent.TILT_SKIP -> {
                    if (!playSample(R.raw.sfx_soft_tap, volume = 0.50f, rate = microPitchRate(1.0f, 0.05f))) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.CARD_FLIP -> {
                    if (!playSample(R.raw.sfx_card_flip, volume = 0.72f, rate = microPitchRate(1.0f, 0.04f))) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.WHEEL_LAND -> {
                    if (!playSample(R.raw.sfx_wheel_land, volume = 0.78f, rate = microPitchRate(1.0f, 0.03f))) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.CONFIRM, HapticEvent.SUCCESS, HapticEvent.TILT_CORRECT -> {
                    if (!playSample(R.raw.sfx_soft_tap, volume = 0.68f, rate = microPitchRate(1.18f, 0.045f))) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.WIN -> {
                    playSample(R.raw.sfx_win_fanfare, volume = 0.80f, rate = 1.0f)
                }
                HapticEvent.TICK, HapticEvent.BOMB_TICK -> {
                    val base = if (event == HapticEvent.BOMB_TICK) 1.18f else 0.96f
                    if (!playSample(R.raw.sfx_urgent_tick, volume = if (event == HapticEvent.BOMB_TICK) 0.64f else 0.52f, rate = microPitchRate(base, 0.045f))) {
                        view?.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                }
                HapticEvent.BOMB_EXPLODE -> {
                    playSample(R.raw.sfx_bomb_blast, volume = 0.88f, rate = microPitchRate(1.0f, 0.03f))
                }
                HapticEvent.SPIN -> {
                    playSample(R.raw.sfx_wheel_tick, volume = 0.60f, rate = microPitchRate(1.14f, 0.05f))
                }
                HapticEvent.ERROR, HapticEvent.BUZZ -> {
                    playSample(R.raw.sfx_buzzer, volume = 0.72f, rate = microPitchRate(1.0f, 0.04f))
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
