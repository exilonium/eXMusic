package app.exmusic.exilonium.ui.screens.player

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.exmusic.exilonium.utils.LyricSentence
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal val BACKING_FONT_SIZE = 23.sp
internal val BACKING_LINE_HEIGHT = 29.sp
internal const val BACKING_ALPHA = 0.72f
internal const val BACKING_OPEN_MS = 400
internal const val BACKING_CLOSE_MS = 450
internal const val BACKING_LEAD_MS = 250L

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FullscreenGapIndicator(
    sentence: LyricSentence,
    positionProvider: () -> Long,
    isActive: Boolean,
    isSung: Boolean,
    isPlaying: Boolean,
    playbackSpeed: Float,
    color: Color
) {
    val currentPositionProvider by rememberUpdatedState(positionProvider)
    val duration = (sentence.endMs - sentence.startMs).coerceAtLeast(1L)
    var progress by remember(sentence) {
        mutableFloatStateOf(if (isSung && !isActive) 1f else 0f)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(sentence, isActive, isSung, isPlaying, lifecycleOwner) {
        if (!isActive) {
            progress = if (isSung) 1f else 0f
            return@LaunchedEffect
        }
        val speed = playbackSpeed.coerceAtLeast(0.1f)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                progress = ((currentPositionProvider() - sentence.startMs).toFloat() / duration)
                    .coerceIn(0f, 1f)
                if (!isPlaying) break
                delay((33L / speed).toLong().coerceAtLeast(16L))
            }
        }
    }

    val activeWave = isPlaying && isActive
    CircularWavyProgressIndicator(
        progress = { progress },
        modifier = Modifier.size(32.dp),
        color = color,
        trackColor = color.copy(alpha = 0.2f),
        amplitude = { if (activeWave) WavyProgressIndicatorDefaults.indicatorAmplitude(it) else 0f }
    )
}
private val BACKING_RISE = 6.dp
private val CONTROLS_SCROLL_SLOP = 20.dp
private const val BACKING_REST_SCALE = 0.94f
private const val BACKING_FADE_LEAD = 1.6f

internal data class SplitLyricSentence(
    val lead: LyricSentence,
    val background: LyricSentence?
)

internal fun LyricSentence.splitBackgroundVocal(): SplitLyricSentence {
    val open = trailingBracketStart(text) ?: return SplitLyricSentence(this, null)
    val leadText = text.substring(0, open).trimEnd()
    val backingClean = text.substring(open).replace("(", "").replace(")", "").trim()
    if (leadText.isEmpty() || backingClean.none { it.isLetterOrDigit() }) {
        return SplitLyricSentence(this, null)
    }

    if (words.isEmpty()) {
        return SplitLyricSentence(
            lead = LyricSentence(leadText, startMs, endMs),
            background = LyricSentence(backingClean, startMs, endMs)
        )
    }

    var searchIdx = 0
    var splitIdx = -1
    for (i in words.indices) {
        val found = text.indexOf(words[i].text, searchIdx)
        if (found >= open) {
            splitIdx = i
            break
        }
        if (found != -1) searchIdx = found + words[i].text.length
    }
    if (splitIdx <= 0) return SplitLyricSentence(this, null)

    val leadWords = words.subList(0, splitIdx)
    val backingWords = words.subList(splitIdx, words.size).mapNotNull { word ->
        val cleaned = word.text.replace("(", "").replace(")", "").trim()
        cleaned.takeIf { it.isNotEmpty() }?.let { word.copy(text = it) }
    }
    return SplitLyricSentence(
        lead = LyricSentence(
            text = leadText,
            startMs = startMs,
            endMs = leadWords.lastOrNull()?.endMs ?: endMs,
            words = leadWords
        ),
        background = LyricSentence(
            text = backingClean,
            startMs = backingWords.firstOrNull()?.startMs ?: startMs,
            endMs = backingWords.lastOrNull()?.endMs ?: endMs,
            words = backingWords
        )
    )
}

private fun trailingBracketStart(text: String): Int? {
    if (!text.endsWith(')')) return null
    var depth = 0
    for (index in text.indices.reversed()) {
        when (text[index]) {
            ')' -> depth++

            '(' -> {
                depth--
                if (depth == 0) return index.takeIf { it > 0 }
            }
        }
    }
    return null
}

internal fun Modifier.revealBacking(
    progress: State<Float>,
    transformOriginX: Float = 0f
): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val open = progress.value
    val rise = BACKING_RISE.toPx()
    layout(placeable.width, (placeable.height * open).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            alpha = (open * BACKING_FADE_LEAD).coerceAtMost(1f)
            translationY = rise * (1f - open)
            val grow = BACKING_REST_SCALE + (1f - BACKING_REST_SCALE) * open
            scaleX = grow
            scaleY = grow
            transformOrigin = TransformOrigin(transformOriginX, 0f)
        }
    }
}

@Composable
internal fun rememberLyricsControlsOnScroll(
    onReveal: (() -> Unit)?,
    onHide: (() -> Unit)?
): NestedScrollConnection {
    val slopPx = with(LocalDensity.current) { CONTROLS_SCROLL_SLOP.toPx() }
    val currentReveal by rememberUpdatedState(onReveal)
    val currentHide by rememberUpdatedState(onHide)
    return remember(slopPx) {
        object : NestedScrollConnection {
            private var travel = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    if (travel != 0f && (travel > 0f) != (available.y > 0f)) travel = 0f
                    travel += available.y
                    if (travel <= -slopPx) {
                        travel = 0f
                        currentHide?.invoke()
                    } else if (travel >= slopPx) {
                        travel = 0f
                        currentReveal?.invoke()
                    }
                }
                return Offset.Zero
            }
        }
    }
}
