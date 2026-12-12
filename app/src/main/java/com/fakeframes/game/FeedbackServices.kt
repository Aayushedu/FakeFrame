package com.fakeframes.game

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

enum class HapticEvent {
    TAP,
    SELECT,
    CONFIRM,
    BUZZ,
    SUCCESS,
    ERROR,
    TICK,
    SPIN,
    WIN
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

    fun tickSegment() {
        if (!hapticsEnabled || reducedMotion) return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastSegmentTickMs < 40L) return
        lastSegmentTickMs = now
        runCatching {
            composeHaptics?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                    HapticEvent.TAP -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    } else {
                        VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    HapticEvent.SELECT -> if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    } else {
                        VibrationEffect.createOneShot(15L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    HapticEvent.CONFIRM -> VibrationEffect.createOneShot(25L, 175)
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
                        HapticEvent.TAP, HapticEvent.TICK -> 10L
                        HapticEvent.SELECT -> 15L
                        HapticEvent.CONFIRM -> 25L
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
                HapticEvent.TAP, HapticEvent.SELECT -> view?.playSoundEffect(SoundEffectConstants.CLICK)
                HapticEvent.CONFIRM, HapticEvent.SUCCESS, HapticEvent.WIN -> {
                    val toneType = when (event) {
                        HapticEvent.WIN -> ToneGenerator.TONE_PROP_ACK
                        HapticEvent.SUCCESS -> ToneGenerator.TONE_PROP_BEEP2
                        else -> ToneGenerator.TONE_PROP_BEEP
                    }
                    val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 38)
                    tg.startTone(toneType, 90)
                    view?.postDelayed({ runCatching { tg.release() } }, 180L) ?: tg.release()
                }
                HapticEvent.ERROR -> {
                    val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 38)
                    tg.startTone(ToneGenerator.TONE_PROP_NACK, 120)
                    view?.postDelayed({ runCatching { tg.release() } }, 200L) ?: tg.release()
                }
                HapticEvent.TICK -> {
                    val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 24)
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
                    view?.postDelayed({ runCatching { tg.release() } }, 120L) ?: tg.release()
                }
                else -> view?.playSoundEffect(SoundEffectConstants.CLICK)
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
    return remember(context, view, composeHaptics) {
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
}
