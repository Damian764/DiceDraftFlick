package com.dicedraft.flick.feedback

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

fun HapticFeedback.tick() = performHapticFeedback(HapticFeedbackType.TextHandleMove)
fun HapticFeedback.thud() = performHapticFeedback(HapticFeedbackType.LongPress)
