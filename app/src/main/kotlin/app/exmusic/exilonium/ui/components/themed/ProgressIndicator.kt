package app.exmusic.exilonium.ui.components.themed

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.exmusic.core.ui.LocalAppearance

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    animateProgress: Boolean = progress != null,
    strokeCap: StrokeCap? = null
) {
    val (colorPalette) = LocalAppearance.current

    if (progress == null) LoadingIndicator(
        modifier = modifier,
        color = colorPalette.accent
    ) else {
        val animatedProgress by (
            if (animateProgress) animateFloatAsState(targetValue = progress)
            else remember { derivedStateOf { progress } }
            )

        androidx.compose.material3.CircularProgressIndicator(
            modifier = modifier,
            color = colorPalette.accent,
            strokeCap = strokeCap ?: ProgressIndicatorDefaults.CircularDeterminateStrokeCap,
            progress = { animatedProgress }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    animateProgress: Boolean = progress != null,
    strokeCap: StrokeCap = ProgressIndicatorDefaults.LinearStrokeCap
) {
    val (colorPalette) = LocalAppearance.current
    val stroke = with(LocalDensity.current) {
        Stroke(width = 4.dp.toPx(), cap = strokeCap)
    }

    if (progress == null) LinearWavyProgressIndicator(
        modifier = modifier,
        color = colorPalette.accent,
        trackColor = colorPalette.background1,
        stroke = stroke,
        trackStroke = stroke
    ) else {
        val animatedProgress by (
            if (animateProgress) animateFloatAsState(targetValue = progress)
            else remember { derivedStateOf { progress } }
            )

        LinearWavyProgressIndicator(
            modifier = modifier,
            color = colorPalette.accent,
            trackColor = colorPalette.background1,
            stroke = stroke,
            trackStroke = stroke,
            progress = { animatedProgress }
        )
    }
}
