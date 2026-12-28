package com.dicedraft.flick.feedback

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.dicedraft.flick.model.StepKind

/** Placeholder beeps. Swap for SoundPool samples once there are audio assets. */
class SoundHooks(enabled: Boolean = true) {
    private val tone: ToneGenerator? =
        if (!enabled) null else runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 45) }.getOrNull()

    fun place() = play(ToneGenerator.TONE_PROP_BEEP, 35)
    fun reject() = play(ToneGenerator.TONE_PROP_NACK, 90)
    fun roll() = play(ToneGenerator.TONE_PROP_ACK, 70)

    fun step(kind: StepKind) = when (kind) {
        StepKind.PARRY, StepKind.HEAVY_STRIKE -> play(ToneGenerator.TONE_PROP_BEEP2, 140)
        StepKind.ENEMY_HIT, StepKind.THORNS -> play(ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE, 120)
        else -> play(ToneGenerator.TONE_PROP_BEEP, 60)
    }

    fun release() {
        tone?.release()
    }

    private fun play(type: Int, ms: Int) {
        tone?.startTone(type, ms)
    }
}

fun HapticFeedback.tick() = performHapticFeedback(HapticFeedbackType.TextHandleMove)
fun HapticFeedback.thud() = performHapticFeedback(HapticFeedbackType.LongPress)
