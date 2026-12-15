package app.exmusic.exilonium.ui.components.themed

import androidx.annotation.IntRange
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.surface
import app.exmusic.exilonium.utils.performDragEndHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.rememberScrubTickHaptic

@Composable
fun Slider(
    state: Float,
    setState: (Float) -> Unit,
    onSlideComplete: () -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    @IntRange(from = 0) steps: Int = 0,
    showTicks: Boolean = steps != 0
) {
    val (colorPalette) = LocalAppearance.current
    val haptic = rememberHapticFeedback()
    val scrubTick = rememberScrubTickHaptic()
    val sliderState = key(steps, range) {
        rememberSliderState(
            value = state,
            steps = steps,
            trackRange = range
        )
    }

    LaunchedEffect(state) {
        sliderState.value = state
    }

    androidx.compose.material3.Slider(
        state = sliderState,
        onValueChange = { next ->
            if (steps > 0 && next != state) scrubTick()
            setState(next)
        },
        onValueChangeFinished = {
            haptic.performDragEndHaptic()
            onSlideComplete()
        },
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = colorPalette.onAccent,
            activeTrackColor = colorPalette.accent,
            inactiveTrackColor = colorPalette.surface.copy(alpha = 0.75f),
            activeTickColor = if (showTicks) colorPalette.surface else Color.Transparent,
            inactiveTickColor = if (showTicks) colorPalette.accent else Color.Transparent
        )
    )
}
