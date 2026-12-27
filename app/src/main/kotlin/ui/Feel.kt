package com.wakit.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * What a finger feels. These are the phone's own small vibrations: they need no permission, and are off when the
 * person turned them off in Android. A long press has its own already, and a simple press on a button has none.
 */
class Feel(
    private val phone: HapticFeedback,
) {
    /** Another one of a few, or one step further on a slider. */
    fun step() = phone.performHapticFeedback(HapticFeedbackType.SegmentTick)

    fun turned(isOn: Boolean) =
        phone.performHapticFeedback(if (isOn) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    /** Only after it really happened, not when the button is pressed. */
    fun ended(isGood: Boolean) =
        phone.performHapticFeedback(if (isGood) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
}

@Composable
fun rememberFeel(): Feel {
    val phone = LocalHapticFeedback.current
    return remember(phone) { Feel(phone) }
}

/** Tells the finger how long work ended. [isGood] is null when the person stopped it. */
@Composable
fun FeelTheEnd(
    isBusy: Boolean,
    isGood: Boolean?,
) {
    val feel = rememberFeel()
    var wasBusy by remember { mutableStateOf(false) } // why: only an end that was seen here counts
    LaunchedEffect(isBusy) {
        if (wasBusy && !isBusy && isGood != null) feel.ended(isGood)
        wasBusy = isBusy
    }
}
