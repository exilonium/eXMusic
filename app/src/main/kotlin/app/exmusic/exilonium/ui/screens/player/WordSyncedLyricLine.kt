package app.exmusic.exilonium.ui.screens.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.exmusic.exilonium.utils.LyricSentence
import app.exmusic.exilonium.utils.color

private fun horizontalAt(
    layout: TextLayoutResult,
    chars: Float,
    visualLine: Int,
    spans: List<IntRange>,
    inset: Float
): Float {
    val lineStart = layout.getLineStart(visualLine)
    val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
    val word = spans.firstOrNull { chars >= it.first && chars < it.last + 1 }
    if (word != null && word.first >= lineStart && word.last + 1 <= lineEndVisible) {
        val from = layout.xAt(word.first, visualLine, inset)
        val to = layout.xAt(word.last + 1, visualLine, inset)
        val spanWidth = (word.last + 1 - word.first).coerceAtLeast(1)
        return from + (to - from) * (chars - word.first) / spanWidth
    }
    val textLen = layout.layoutInput.text.length
    val index = chars.toInt().coerceIn(lineStart, layout.getLineEnd(visualLine, visibleEnd = false))
    val here = layout.xAt(index, visualLine, inset)
    val nextIdx = (index + 1).coerceAtMost(textLen)
    val next = if (layout.getLineForOffset(nextIdx) != visualLine) {
        val rtl = layout.getParagraphDirection(lineStart.coerceIn(0, (textLen - 1).coerceAtLeast(0))) ==
            ResolvedTextDirection.Rtl
        if (rtl) layout.getLineLeft(visualLine) + inset else layout.getLineRight(visualLine) + inset
    } else {
        layout.xAt(nextIdx, visualLine, inset)
    }
    return here + (next - here) * (chars - index)
}

private fun ContentDrawScope.drawSweptVisualLine(
    layout: TextLayoutResult,
    visualLine: Int,
    revealedChars: Float,
    spans: List<IntRange>,
    rtl: Boolean,
    inset: Float,
    maxFeatherPx: Float
) {
    val lineEndAll = layout.getLineEnd(visualLine, visibleEnd = false)
    val lineLeft = layout.getLineLeft(visualLine) + inset
    val lineRight = layout.getLineRight(visualLine) + inset
    val cut = revealedChars < lineEndAll
    val charPos = if (cut) {
        horizontalAt(layout, revealedChars, visualLine, spans, inset)
    } else {
        if (rtl) lineLeft else lineRight
    }.coerceIn(lineLeft, lineRight)

    val featherPx = if (cut) {
        minOf(maxFeatherPx, if (rtl) lineRight - charPos else charPos - lineLeft)
    } else {
        0f
    }
    val lead = if (rtl) (charPos - featherPx).coerceAtLeast(lineLeft) else (charPos + featherPx).coerceAtMost(lineRight)
    val (clipLeft, clipRight) = if (rtl) lead to lineRight else lineLeft to lead
    if (clipLeft >= clipRight) return

    val pad = 4.dp.toPx()
    val descenderPad = 1.dp.toPx()
    val safeLeft = if (clipLeft <= lineLeft + 0.5f) clipLeft - pad else clipLeft
    val safeRight = if (clipRight >= lineRight - 0.5f) clipRight + pad else clipRight
    val top = layout.getLineTop(visualLine) + inset - if (visualLine == 0) pad else 0f
    val bottomPad = if (visualLine == layout.lineCount - 1) pad else descenderPad
    val bottom = layout.getLineBottom(visualLine) + inset + bottomPad
    clipRect(safeLeft, top, safeRight, bottom) { this@drawSweptVisualLine.drawContent() }
    if (featherPx < 0.5f) return
    clipRect(top = top, bottom = bottom) {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.White,
                1f to Color.Transparent,
                startX = charPos,
                endX = if (rtl) charPos - featherPx else charPos + featherPx
            ),
            blendMode = BlendMode.DstIn
        )
    }
}

private fun ContentDrawScope.drawSweptLine(
    layout: TextLayoutResult,
    revealedChars: Float,
    spans: List<IntRange>,
    inset: Float,
    feather: Boolean
) {
    if (revealedChars <= 0f) return
    val textLen = layout.layoutInput.text.length
    if (revealedChars >= textLen) {
        drawContent()
        return
    }
    val offset = layout.getLineStart(0).coerceIn(0, (textLen - 1).coerceAtLeast(0))
    val rtl = layout.getParagraphDirection(offset) == ResolvedTextDirection.Rtl

    val maxFeatherPx = if (feather) WIPE_FEATHER.toPx() else 0f
    for (visualLine in 0 until layout.lineCount) {
        if (revealedChars <= layout.getLineStart(visualLine)) return
        drawSweptVisualLine(layout, visualLine, revealedChars, spans, rtl, inset, maxFeatherPx)
    }
}

private fun ContentDrawScope.sweepWordSlice(
    layout: TextLayoutResult,
    line: Int,
    startX: Float,
    endX: Float,
    progress: Float,
    activeInLine: Boolean,
    inset: Float,
    maxFeatherPx: Float
) {
    val factor = if (activeInLine) 1f else 0f
    val wipeX = startX + (endX - startX) * (if (activeInLine) progress else 1f)
    val dir = if (endX < startX) -1f else 1f
    val featherPx = minOf(maxFeatherPx, kotlin.math.abs(wipeX - startX)) * factor
    val lead = (wipeX + dir * featherPx).coerceIn(minOf(startX, endX), maxOf(startX, endX))
    val clipLeft = minOf(startX, lead)
    val clipRight = maxOf(startX, lead)
    if (clipRight <= clipLeft) return

    val top = layout.getLineTop(line) + inset
    val bottom = layout.getLineBottom(line) + inset
    val popScale = 1f + 0.05f * kotlin.math.sin(kotlin.math.PI * progress).toFloat() * factor

    clipRect(clipLeft, top, clipRight, bottom) {
        scale(scaleX = popScale, scaleY = popScale, pivot = Offset((startX + endX) / 2f, (top + bottom) / 2f)) {
            this@sweepWordSlice.drawContent()
        }
        if (featherPx >= 0.5f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.White,
                    1f to Color.Transparent,
                    startX = wipeX,
                    endX = wipeX + dir * featherPx
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }
}

private fun ContentDrawScope.drawPerWordWipe(
    layout: TextLayoutResult,
    motion: LyricLineMotion,
    currentPos: Long,
    inset: Float,
    feather: Boolean
) {
    val maxFeatherPx = if (feather) WIPE_FEATHER.toPx() else 0f
    for (index in motion.words.indices) {
        val word = motion.words[index]
        val span = motion.wordSpans.getOrNull(index)
        if (currentPos >= word.startMs && span != null && !span.isEmpty()) {
            val startLine = layout.getLineForOffset(span.first)
            val endLine = layout.getLineForOffset(span.last.coerceAtLeast(span.first))
            val duration = (word.endMs - word.startMs).coerceAtLeast(1L)
            val progress = ((currentPos - word.startMs).toFloat() / duration).coerceIn(0f, 1f)
            val trimmedLen = word.text.trimEnd().length.coerceAtLeast(1)
            val glyphEnd = (span.first + trimmedLen).coerceAtMost(layout.layoutInput.text.length)

            for (l in startLine..endLine) {
                val startX = if (l == startLine) layout.xAt(span.first, l, inset) else layout.getLineLeft(l) + inset
                val endX = if (l == endLine) layout.xAt(glyphEnd, l, inset) else layout.getLineRight(l) + inset
                sweepWordSlice(
                    layout = layout,
                    line = l,
                    startX = startX,
                    endX = endX,
                    progress = progress,
                    activeInLine = currentPos < word.endMs && l == endLine,
                    inset = inset,
                    maxFeatherPx = maxFeatherPx
                )
            }
        }
    }
}

@Composable
internal fun rememberWordSyncPositionProvider(
    key: Any?,
    positionProvider: () -> Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    active: Boolean
): () -> Long {
    val currentPositionProvider by rememberUpdatedState(positionProvider)
    val currentPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    val clockState = remember(key) { mutableLongStateOf(positionProvider()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(key, isPlaying, active, lifecycleOwner) {
        if (!active) return@LaunchedEffect
        if (!isPlaying) {
            clockState.longValue = currentPositionProvider()
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastFrameNanos = 0L
            var currentPos = currentPositionProvider().toDouble()
            clockState.longValue = currentPos.toLong()

            while (true) {
                withFrameNanos { frameNanos ->
                    val dtMs = if (lastFrameNanos == 0L) {
                        0.0
                    } else {
                        ((frameNanos - lastFrameNanos) / 1_000_000.0).coerceIn(0.0, 100.0)
                    }
                    lastFrameNanos = frameNanos

                    val freshPos = currentPositionProvider().toDouble()
                    val speed = currentPlaybackSpeed.toDouble().coerceAtLeast(0.1)
                    val step = dtMs * speed
                    val error = freshPos - currentPos

                    if (kotlin.math.abs(error) > 1200.0) {
                        currentPos = freshPos
                    } else {
                        val closing = (error * (dtMs / (dtMs + 400.0))).coerceIn(-0.5 * step, 0.35 * step)
                        currentPos += step + closing
                    }
                    clockState.longValue = currentPos.toLong()
                }
            }
        }
    }

    return remember(clockState, isPlaying) {
        { if (isPlaying) clockState.longValue else currentPositionProvider() }
    }
}

@Composable
internal fun WordSyncedLyricLine(
    sentence: LyricSentence,
    positionProvider: () -> Long,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    glow: Boolean = false,
    rise: Boolean = glow,
    roomDp: Dp = if (glow) GLOW_ROOM else 0.dp,
    tailAlpha: Float = UNSUNG_ALPHA,
    contentAlignment: Alignment = Alignment.Center
) {
    val currentPositionProvider by rememberUpdatedState(positionProvider)
    val motion = remember(sentence) { LyricLineMotion(sentence) }
    val growth = remember(sentence) { CharGrowth() }

    if (motion.words.isEmpty()) {
        BasicText(
            text = sentence.text,
            style = textStyle.color(Color.White),
            modifier = modifier
        )
        return
    }

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val minStartMs = remember(motion) { motion.words.minOf { it.startMs } }
    val maxEndMs = remember(motion) { motion.words.maxOf { it.endMs } }
    val glowAlpha by animateFloatAsState(
        targetValue = if (glow) GLOW_ALPHA else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "lyricGlow"
    )
    val showGlow by remember { derivedStateOf { glowAlpha > 0.01f } }
    val roomModifier = if (roomDp > 0.dp) Modifier.padding(roomDp) else Modifier

    val riseModifier: (Modifier) -> Modifier = { inner ->
        Modifier
            .drawWithContent {
                val measured = textLayoutResult
                if (measured == null || !rise) {
                    drawContent()
                } else {
                    val currentPos = currentPositionProvider()
                    drawRisenLine(
                        layout = measured,
                        motion = motion,
                        positionMs = currentPos,
                        inset = roomDp.toPx(),
                        peak = WORD_RISE.toPx(),
                        growth = growth
                    )
                }
            }
            .then(inner)
    }

    Box(
        modifier = modifier,
        contentAlignment = contentAlignment
    ) {
        BasicText(
            text = sentence.text,
            style = textStyle.color(Color.White.copy(alpha = tailAlpha)),
            onTextLayout = { textLayoutResult = it },
            modifier = riseModifier(roomModifier)
        )

        if (showGlow) BasicText(
            text = sentence.text,
            style = textStyle.color(Color.White),
            modifier = Modifier
                .let {
                    if (roomDp > 0.dp) it.drawWithCache {
                        val outsetPx = roomDp.toPx()
                        val bounds = Rect(-outsetPx, -outsetPx, size.width + outsetPx, size.height + outsetPx)
                        val paint = Paint()
                        onDrawWithContent {
                            paint.alpha = glowAlpha
                            val canvas = drawContext.canvas
                            canvas.saveLayer(bounds, paint)
                            try {
                                drawContent()
                            } finally {
                                canvas.restore()
                            }
                        }
                    } else it.graphicsLayer { alpha = glowAlpha }
                }
                .blur(GLOW_RADIUS, BlurredEdgeTreatment.Unbounded)
                .then(roomModifier)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    val measured = textLayoutResult ?: return@drawWithContent
                    val currentPos = currentPositionProvider()
                    drawGlowGrown(
                        layout = measured,
                        motion = motion,
                        positionMs = currentPos,
                        inset = 0f,
                        peak = WORD_RISE.toPx(),
                        growth = growth
                    )
                }
        )

        BasicText(
            text = sentence.text,
            style = textStyle.color(Color.White),
            modifier = riseModifier(
                Modifier
                    .graphicsLayer {
                        compositingStrategy = if (isActive) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                    }
                    .then(roomModifier)
                    .drawWithContent {
                        val layout = textLayoutResult
                        val currentPos = currentPositionProvider()
                        if (layout == null || currentPos < minStartMs) return@drawWithContent
                        if (!rise && !isActive && currentPos >= maxEndMs) return@drawWithContent
                        if (currentPos >= maxEndMs) {
                            drawContent()
                            return@drawWithContent
                        }
                        if (motion.isMonotonic) {
                            drawSweptLine(
                                layout = layout,
                                revealedChars = motion.revealedChars(currentPos),
                                spans = motion.wordSpans,
                                inset = 0f,
                                feather = isActive
                            )
                        } else {
                            drawPerWordWipe(layout, motion, currentPos, 0f, feather = isActive)
                        }
                    }
            )
        )
    }
}
