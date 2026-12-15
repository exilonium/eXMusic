package app.exmusic.exilonium.utils

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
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

private const val SCRUB_TICK_COOLDOWN_MS = 20L

private fun buildScrubTickEffect(vibrator: Vibrator?): VibrationEffect? {
    if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) ->
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f)
                .compose()

        vibrator.hasAmplitudeControl() -> VibrationEffect.createOneShot(12L, 85)

        else -> VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
    }
}

@Composable
fun rememberScrubTickHaptic(): () -> Unit {
    val context = LocalContext.current
    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    return remember(vibrator) {
        val effect = buildScrubTickEffect(vibrator)
        val legacyAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        var lastTickMs = 0L
        {
            val now = SystemClock.uptimeMillis()
            if (AppearancePreferences.hapticFeedback &&
                vibrator?.hasVibrator() == true &&
                now - lastTickMs >= SCRUB_TICK_COOLDOWN_MS
            ) {
                lastTickMs = now
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && effect != null ->
                        vibrator.vibrate(
                            effect,
                            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH)
                        )

                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && effect != null ->
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(effect, legacyAttrs)

                    else -> @Suppress("DEPRECATION") vibrator.vibrate(18L)
                }
            }
        }
    }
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
