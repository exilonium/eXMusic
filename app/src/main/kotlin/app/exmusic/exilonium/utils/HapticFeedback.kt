package app.exmusic.exilonium.utils

import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import app.exmusic.exilonium.preferences.AppearancePreferences

@Composable
fun rememberHapticFeedback(): HapticFeedback? =
    LocalHapticFeedback.current.takeIf { AppearancePreferences.hapticFeedback }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.hapticCombinedClickable(
    onLongClick: () -> Unit,
    onClick: () -> Unit
): Modifier {
    val haptic = rememberHapticFeedback()
    return combinedClickable(
        hapticFeedbackEnabled = false,
        onLongClick = {
            haptic.performConfirmHaptic()
            onLongClick()
        },
        onClick = {
            haptic.performTickHaptic()
            onClick()
        }
    )
}

fun HapticFeedback?.performToggleHaptic(enabled: Boolean) {
    if (this == null) return
    val type = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> if (enabled) {
            HapticFeedbackType.ToggleOn
        } else {
            HapticFeedbackType.ToggleOff
        }

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackType.Confirm

        else -> HapticFeedbackType.VirtualKey
    }
    performHapticFeedback(type)
}

fun HapticFeedback?.performTickHaptic() {
    if (this == null) return
    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        HapticFeedbackType.SegmentTick
    } else {
        HapticFeedbackType.VirtualKey
    }
    performHapticFeedback(type)
}

fun HapticFeedback?.performThresholdHaptic() {
    if (this == null) return
    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        HapticFeedbackType.GestureThresholdActivate
    } else {
        HapticFeedbackType.VirtualKey
    }
    performHapticFeedback(type)
}

fun HapticFeedback?.performScrubTickHaptic() {
    if (this == null) return
    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        HapticFeedbackType.SegmentFrequentTick
    } else {
        HapticFeedbackType.TextHandleMove
    }
    performHapticFeedback(type)
}

fun HapticFeedback?.performConfirmHaptic() {
    if (this == null) return
    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackType.Confirm
    } else {
        HapticFeedbackType.LongPress
    }
    performHapticFeedback(type)
}

fun HapticFeedback?.performDragStartHaptic() {
    this?.performHapticFeedback(HapticFeedbackType.LongPress)
}

fun HapticFeedback?.performDragEndHaptic() {
    if (this == null) return
    val type = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackType.GestureEnd
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackType.Confirm
        else -> HapticFeedbackType.LongPress
    }
    performHapticFeedback(type)
}
