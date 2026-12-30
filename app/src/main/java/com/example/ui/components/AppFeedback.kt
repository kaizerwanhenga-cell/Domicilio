package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

enum class FeedbackKind {
    TAP,
    LIKE,
    SUCCESS,
    NOTIFY,
    ERROR
}

interface AppFeedback {
    fun play(kind: FeedbackKind = FeedbackKind.TAP)
    fun tap() = play(FeedbackKind.TAP)
    fun like() = play(FeedbackKind.LIKE)
    fun success() = play(FeedbackKind.SUCCESS)
    fun notifyAlert() = play(FeedbackKind.NOTIFY)
    fun error() = play(FeedbackKind.ERROR)
    fun preview(sound: Boolean, vibration: Boolean)
}

private object NoOpFeedback : AppFeedback {
    override fun play(kind: FeedbackKind) = Unit
    override fun preview(sound: Boolean, vibration: Boolean) = Unit
}

val LocalAppFeedback = staticCompositionLocalOf<AppFeedback> { NoOpFeedback }

/**
 * Uses authentic Android system sounds (AudioManager system effects and default
 * device notification ringtone) plus native haptics — identical to standard
 * phone apps and automatically respecting silent/vibrate mode.
 */
class AndroidAppFeedback(
    context: Context,
    @Volatile var soundEnabled: Boolean = true,
    @Volatile var vibrationEnabled: Boolean = true
) : AppFeedback {
    private val appContext = context.applicationContext
    private val audioManager: AudioManager? by lazy(LazyThreadSafetyMode.NONE) {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val vibrator: Vibrator? by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun play(kind: FeedbackKind) {
        if (soundEnabled) playSystemSound(kind)
        if (vibrationEnabled) vibrate(kind)
    }

    override fun preview(sound: Boolean, vibration: Boolean) {
        if (sound) playSystemSound(FeedbackKind.TAP)
        if (vibration) vibrate(FeedbackKind.TAP)
    }

    private fun playSystemSound(kind: FeedbackKind) {
        val am = audioManager ?: return
        try {
            // Respect the phone's Silent / Vibrate switch like all standard Android apps
            if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            when (kind) {
                FeedbackKind.TAP -> am.playSoundEffect(AudioManager.FX_KEY_CLICK)
                FeedbackKind.LIKE -> am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
                FeedbackKind.SUCCESS -> am.playSoundEffect(AudioManager.FX_KEYPRESS_RETURN)
                FeedbackKind.ERROR -> am.playSoundEffect(AudioManager.FX_KEYPRESS_DELETE)
                FeedbackKind.NOTIFY -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (uri != null) {
                        RingtoneManager.getRingtone(appContext, uri)?.play()
                    } else {
                        am.playSoundEffect(AudioManager.FX_KEYPRESS_RETURN)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("AppFeedback", "Erro ao reproduzir som do sistema", e)
        }
    }

    private fun vibrate(kind: FeedbackKind) {
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                when (kind) {
                    FeedbackKind.TAP ->
                        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                    FeedbackKind.LIKE ->
                        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    FeedbackKind.SUCCESS ->
                        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
                    FeedbackKind.NOTIFY ->
                        vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 28L, 65L, 28L), intArrayOf(0, 150, 0, 150), -1))
                    FeedbackKind.ERROR ->
                        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (kind) {
                    FeedbackKind.TAP -> VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
                    FeedbackKind.LIKE -> VibrationEffect.createOneShot(16L, VibrationEffect.DEFAULT_AMPLITUDE)
                    FeedbackKind.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0L, 16L, 45L, 22L), -1)
                    FeedbackKind.NOTIFY -> VibrationEffect.createWaveform(longArrayOf(0L, 28L, 65L, 28L), -1)
                    FeedbackKind.ERROR -> VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                when (kind) {
                    FeedbackKind.TAP -> vib.vibrate(12L)
                    FeedbackKind.LIKE -> vib.vibrate(16L)
                    FeedbackKind.SUCCESS -> vib.vibrate(longArrayOf(0L, 16L, 45L, 22L), -1)
                    FeedbackKind.NOTIFY -> vib.vibrate(longArrayOf(0L, 28L, 65L, 28L), -1)
                    FeedbackKind.ERROR -> vib.vibrate(32L)
                }
            }
        } catch (e: Exception) {
            Log.w("AppFeedback", "Erro ao vibrar", e)
        }
    }
}

@Composable
fun rememberAppFeedback(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean
): AppFeedback {
    val context = LocalContext.current
    val feedback = remember(context) { AndroidAppFeedback(context, soundEnabled, vibrationEnabled) }
    feedback.soundEnabled = soundEnabled
    feedback.vibrationEnabled = vibrationEnabled
    return feedback
}
