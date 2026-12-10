package app.exmusic.exilonium.ui.screens.player

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.exmusic.exilonium.utils.LyricSentence
import app.exmusic.exilonium.utils.LyricWord

internal val WORD_RISE = 2.dp
internal val WIPE_FEATHER = 30.dp
internal val GLOW_RADIUS = 6.dp
internal val GLOW_ROOM = 10.dp
internal const val GLOW_ALPHA = 0.62f
internal const val UNSUNG_ALPHA = 0.45f
internal const val BROWSING_ALPHA = 0.8f
internal const val INACTIVE_SCALE = 0.98f
internal val DUET_LANE = 44.dp
internal const val SCROLL_LEAD_MIN_MS = 350L
internal const val SCROLL_LEAD_MAX_MS = 500L
internal const val LYRIC_SETTLE_MS = 400
internal val LYRIC_EASING = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)
internal const val STAGGER_STEPS = 3
internal const val STAGGER_FRACTION = 0.06f
internal val LINE_FALLOFF_ALPHA = floatArrayOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f)
internal val LINE_FALLOFF_BLUR = arrayOf(0.dp, 1.dp, 1.dp, 1.7.dp, 2.4.dp)

internal class LyricScrollRun(val id: Int, val delta: Float, val durationMs: Int) {
    val spanMs: Float get() = durationMs * (1f + STAGGER_FRACTION * STAGGER_STEPS)
}

private const val GROW_HEADROOM = 3f
private const val RISE_MS = 700f
private const val RISE_MIN_MS = 250f
private const val LIFT_QUICK_MS = 150f
private const val LIFT_HELD_MS = 900f
private const val LIFT_FLOOR = 0.25f

private const val GROW_MAX_CHARS = 7
private const val GROW_MIN_SOLO_MS = 1_100L
private const val GROW_MIN_SHORT_MS = 1_360L
private const val GROW_SHORT_STEP_MS = 140L
private const val GROW_MIN_FOUR_MS = 1_050L
private const val GROW_MIN_LONG_MS = 900L
private const val GROW_MS_PER_CHAR = 200L

private const val GROW_DECAY_LONG_CHARS = 5
private const val GROW_DECAY_QUICK_MS = 1_200f
private const val GROW_DECAY_QUICK_FLOOR_MS = 800f
private const val GROW_DECAY_LONG = 0.4f
private const val GROW_DECAY_QUICK = 0.3f
private const val GROW_DECAY_QUICK_TINY = 0.1f
private const val GROW_DECAY_MAX = 0.7f

private const val GROW_STAGGER = 0.09f
private const val GROW_SPAN = 1.5f
private const val GROW_IN = 0.25f
private const val GROW_HOLD = 0.30f
private const val GROW_OUT = 0.75f
private const val GROW_REST = 1f
private const val GROW_RAMP_MIN_MS = 400f
private const val GROW_RAMP_MAX_MS = 3_000f
private const val GROW_BASE_SHORT = 0.05f
private const val GROW_BASE_LONG = 0.04f
private const val GROW_SCALE_RANGE = 0.08f
private const val GROW_SCALE_CEILING = 0.1f
private const val GROW_SCALE_TRIM = 0.98f
private const val GROW_SHIFT_EM = 25f / 34f
private const val GROW_BLOOM_FLOOR = 0.35f
private const val GROW_BLOOM_RANGE = 0.45f
private const val GROW_BLOOM_PACE_MS = 1_500f
private const val GROW_BLOOM_PACE_MAX = 1.1f
private const val GROW_BLOOM_SHORT = 0.85f
private const val GROW_BLOOM_LONG = 1.1f
private const val GROW_LIFT_PACE_MS = 2_000f
private const val GROW_LIFT_FLOOR = 0.3f

internal class CharGrowth {
    var scale: Float = 1f
    var shift: Float = 0f
    var rise: Float = 0f
    var bloom: Float = 0f
}

internal class GrowingWord(
    val index: Int,
    word: LyricWord
) {
    val startMs: Long = word.startMs
    val endMs: Long = word.endMs

    private val chars: Int = word.text.length
    private val scalePeak = FloatArray(chars)
    private val shiftPeak = FloatArray(chars)
    private val risePeak = FloatArray(chars)
    private val bloomPeak = FloatArray(chars)

    val restsAtMs: Long

    init {
        val held = (endMs - startMs).coerceAtLeast(1L).toFloat()
        val earned = ((held - GROW_RAMP_MIN_MS) / (GROW_RAMP_MAX_MS - GROW_RAMP_MIN_MS))
            .coerceIn(0f, 1f)
            .let { it * it * it }
        val decay = decayRate(chars, held)
        val bloomPace = minOf(GROW_BLOOM_PACE_MAX, held / GROW_BLOOM_PACE_MS)
        val bloomSpread = when {
            chars <= 3 -> GROW_BLOOM_SHORT
            chars >= 6 -> GROW_BLOOM_LONG
            else -> 1f
        }
        val base = if (chars <= 3) GROW_BASE_SHORT else GROW_BASE_LONG
        val liftPace = (held / GROW_LIFT_PACE_MS).coerceIn(GROW_LIFT_FLOOR, 1f)

        for (i in 0 until chars) {
            val place = if (chars > 1) i.toFloat() / (chars - 1) else 0f
            val reach = earned * (1f - place * decay)
            val scale = 1f + base + reach * GROW_SCALE_RANGE
            scalePeak[i] = scale * GROW_SCALE_TRIM
            bloomPeak[i] = (GROW_BLOOM_FLOOR + reach * GROW_BLOOM_RANGE) * bloomPace * bloomSpread
            risePeak[i] = ((scale - 1f) / GROW_SCALE_CEILING) * liftPace
            val centre = (i + 0.5f) / chars
            shiftPeak[i] = (centre - 0.5f) * 2f * (scale - 1f) * GROW_SHIFT_EM * GROW_SCALE_TRIM
        }

        val last = (chars - 1).coerceAtLeast(0) * GROW_STAGGER + GROW_SPAN
        restsAtMs = startMs + (held * last).toLong()
    }

    fun sampleInto(charIndex: Int, positionMs: Long, into: CharGrowth) {
        val span = (endMs - startMs).coerceAtLeast(1L).toFloat()
        val elapsed = positionMs - startMs - charIndex * span * GROW_STAGGER
        val phase = (elapsed / (span * GROW_SPAN)).coerceIn(0f, 1f)
        val peakScale = scalePeak[charIndex]
        when {
            phase < GROW_IN -> {
                val t = smoothStep(phase / GROW_IN)
                into.scale = 1f + (peakScale - 1f) * t
                into.shift = shiftPeak[charIndex] * t
                into.rise = risePeak[charIndex] * t
                into.bloom = bloomPeak[charIndex] * t
            }

            phase < GROW_HOLD -> {
                into.scale = peakScale
                into.shift = shiftPeak[charIndex]
                into.rise = risePeak[charIndex]
                into.bloom = bloomPeak[charIndex]
            }

            phase < GROW_OUT -> {
                val t = smoothStep((phase - GROW_HOLD) / (GROW_OUT - GROW_HOLD))
                into.scale = peakScale + (1f - peakScale) * t
                into.shift = shiftPeak[charIndex] * (1f - t)
                into.rise = risePeak[charIndex] + (GROW_REST - risePeak[charIndex]) * t
                into.bloom = bloomPeak[charIndex] * (1f - t)
            }

            else -> {
                into.scale = 1f
                into.shift = 0f
                into.rise = GROW_REST
                into.bloom = 0f
            }
        }
    }
}

internal class LyricLineMotion(val sentence: LyricSentence) {
    val words: List<LyricWord> = sentence.words
    val text: String = sentence.text

    val wordSpans: List<IntRange> by lazy(LazyThreadSafetyMode.NONE) {
        var offset = 0
        words.map { word ->
            val start = text.indexOf(word.text, offset, ignoreCase = true).takeIf { it >= 0 }
                ?: text.indexOf(word.text.trim(), offset, ignoreCase = true).takeIf { it >= 0 }
                ?: offset.coerceAtMost(text.length)
            val end = (start + word.text.length).coerceAtMost(text.length)
            offset = end
            start until end
        }
    }

    val growingWords: List<GrowingWord> by lazy(LazyThreadSafetyMode.NONE) {
        words.mapIndexedNotNull { index, word ->
            if (word.canGrow()) GrowingWord(index, word) else null
        }
    }

    val isMonotonic: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        words.zipWithNext().all { (a, b) -> a.startMs <= b.startMs }
    }

    fun growingAt(index: Int): GrowingWord? =
        growingWords.firstOrNull { it.index == index }

    fun isLifted(positionMs: Long): Boolean {
        val first = words.firstOrNull() ?: return false
        if (positionMs <= first.startMs) return false
        val growing = growingWords.any { positionMs in it.startMs..it.restsAtMs }
        return positionMs < (words.last().endMs + RISE_MS) || growing
    }

    fun wordLift(index: Int, positionMs: Long): Float {
        val word = words.getOrNull(index) ?: return 0f
        val riseMs = (word.endMs - word.startMs).toFloat().coerceIn(RISE_MIN_MS, RISE_MS)
        val rising = ((positionMs - word.startMs) / riseMs).coerceIn(0f, 1f)
        val falling = (1f - (positionMs - word.endMs) / RISE_MS).coerceIn(0f, 1f)
        return liftHeight(word) * smoothStep(minOf(rising, falling))
    }

    fun wordFall(index: Int, positionMs: Long): Float {
        val word = words.getOrNull(index) ?: return 0f
        val falling = (1f - (positionMs - word.endMs) / RISE_MS).coerceIn(0f, 1f)
        return liftHeight(word) * smoothStep(falling)
    }

    fun revealedChars(positionMs: Long): Float {
        if (words.isEmpty()) return if (positionMs >= sentence.startMs) text.length.toFloat() else 0f
        var offset = 0
        words.forEachIndexed { index, word ->
            val start = text.indexOf(word.text, offset, ignoreCase = true).takeIf { it >= 0 }
                ?: text.indexOf(word.text.trim(), offset, ignoreCase = true).takeIf { it >= 0 }
                ?: offset.coerceAtMost(text.length)
            val end = (start + word.text.length).coerceAtMost(text.length)
            if (positionMs < word.startMs) return start.toFloat()
            if (positionMs < word.endMs) {
                val trimmedLen = word.text.trimEnd().length.coerceAtLeast(1)
                val glyphEnd = (start + trimmedLen).coerceAtMost(end)
                val span = (word.endMs - word.startMs).coerceAtLeast(1L)
                val progress = ((positionMs - word.startMs).toFloat() / span).coerceIn(0f, 1f)
                return start + (glyphEnd - start) * progress
            }
            val next = words.getOrNull(index + 1)
            if (next != null && positionMs < next.startMs) {
                val gapStart = text.indexOf(next.text, end, ignoreCase = true).takeIf { it >= 0 } ?: end
                val pause = (next.startMs - word.endMs).coerceAtLeast(1L)
                val through = (positionMs - word.endMs).toFloat() / pause
                return end + through * (gapStart - end)
            }
            offset = end
        }
        return text.length.toFloat()
    }
}

private fun smoothStep(fraction: Float): Float = fraction * fraction * (3f - 2f * fraction)

private fun liftHeight(word: LyricWord): Float {
    val held = (word.endMs - word.startMs).toFloat()
    val through = ((held - LIFT_QUICK_MS) / (LIFT_HELD_MS - LIFT_QUICK_MS)).coerceIn(0f, 1f)
    return LIFT_FLOOR + (1f - LIFT_FLOOR) * smoothStep(through)
}

private val BLOCKED_SCRIPT_RANGES = arrayOf(
    '\u4E00'..'\u9FFF',
    '\u3040'..'\u309F',
    '\u30A0'..'\u30FF',
    '\uAC00'..'\uD7AF',
    '\u0590'..'\u08FF',
    '\u0900'..'\u0DFF'
)

private fun LyricWord.canGrow(): Boolean {
    val length = text.length
    val hasBlockedScript = '-' in text || text.any { ch -> BLOCKED_SCRIPT_RANGES.any { ch in it } }
    if (length == 0 || length > GROW_MAX_CHARS || hasBlockedScript) return false
    val held = endMs - startMs
    return when {
        length == 1 -> held >= GROW_MIN_SOLO_MS
        length <= 3 -> held >= GROW_MIN_SHORT_MS + (length - 2) * GROW_SHORT_STEP_MS
        length == 4 -> held >= GROW_MIN_FOUR_MS
        else -> held >= GROW_MIN_LONG_MS && held >= length * GROW_MS_PER_CHAR
    }
}

private fun decayRate(length: Int, heldMs: Float): Float {
    val long = length > GROW_DECAY_LONG_CHARS
    val quick = heldMs < GROW_DECAY_QUICK_MS
    if (!long && !quick) return 0f
    var strength = 0f
    if (long) {
        strength += minOf((length - GROW_DECAY_LONG_CHARS) / 5f, 1f) * GROW_DECAY_LONG
    }
    if (quick) {
        val short = maxOf(0f, 1f - (heldMs - GROW_DECAY_QUICK_FLOOR_MS) / 400f)
        strength += short * if (length > 3) GROW_DECAY_QUICK else GROW_DECAY_QUICK_TINY
    }
    return minOf(strength, GROW_DECAY_MAX)
}

internal fun TextLayoutResult.xAt(offset: Int, visualLine: Int, inset: Float = 0f): Float {
    val lineStart = getLineStart(visualLine)
    val lineEndVisible = getLineEnd(visualLine, visibleEnd = true)
    val lineLeft = getLineLeft(visualLine) + inset
    val lineRight = getLineRight(visualLine) + inset
    val rtl = getParagraphDirection(lineStart.coerceIn(0, (layoutInput.text.length - 1).coerceAtLeast(0))) ==
        ResolvedTextDirection.Rtl

    return when {
        offset <= lineStart -> if (rtl) lineRight else lineLeft
        offset >= lineEndVisible -> if (rtl) lineLeft else lineRight
        else -> (getHorizontalPosition(offset, usePrimaryDirection = true) + inset).coerceIn(lineLeft, lineRight)
    }
}

internal fun ContentDrawScope.drawGlowGrown(
    layout: TextLayoutResult,
    motion: LyricLineMotion,
    positionMs: Long,
    inset: Float,
    peak: Float,
    growth: CharGrowth
) {
    val em = layout.layoutInput.style.fontSize.toPx()
    val textLen = layout.layoutInput.text.length
    for (word in motion.growingWords) {
        val span = motion.wordSpans.getOrNull(word.index)
        if (positionMs !in word.startMs..word.restsAtMs || span == null) continue
        val fall = motion.wordFall(word.index, positionMs)
        val first = span.first
        for (char in span) {
            if (char < textLen) {
                word.sampleInto(char - first, positionMs, growth)
                val visualLine = layout.getLineForOffset(char)
                val from = layout.xAt(char, visualLine, inset)
                val to = layout.xAt(char + 1, visualLine, inset)
                if (growth.bloom > 0.01f && to > from) {
                    val dx = growth.shift * em
                    val dy = -growth.rise * peak * fall
                    val rowTop = layout.getLineTop(visualLine) + inset
                    val bottom = layout.getLineBottom(visualLine) + inset
                    val overhang = (to - from) * (growth.scale - 1f) / 2f
                    val descenderRoom = (bottom - rowTop) * (growth.scale - 1f) / 2f
                    clipRect(
                        left = from - overhang + dx,
                        top = rowTop - peak * GROW_HEADROOM,
                        right = to + overhang + dx,
                        bottom = bottom + descenderRoom
                    ) {
                        translate(left = dx, top = dy) {
                            scale(growth.scale, growth.scale, Offset((from + to) / 2f, (rowTop + bottom) / 2f)) {
                                this@drawGlowGrown.drawContent()
                            }
                        }
                        drawRect(color = Color.White.copy(alpha = growth.bloom), blendMode = BlendMode.DstIn)
                    }
                }
            }
        }
    }
}

internal fun ContentDrawScope.drawRisenLine(
    layout: TextLayoutResult,
    motion: LyricLineMotion,
    positionMs: Long,
    inset: Float,
    peak: Float,
    growth: CharGrowth
) {
    if (!motion.isLifted(positionMs)) {
        drawContent()
        return
    }
    val em = layout.layoutInput.style.fontSize.toPx()
    for (visualLine in 0 until layout.lineCount) {
        drawRisenVisualLine(layout, motion, positionMs, visualLine, inset, peak, em, growth)
    }
}

private fun ContentDrawScope.drawRisenVisualLine(
    layout: TextLayoutResult,
    motion: LyricLineMotion,
    positionMs: Long,
    visualLine: Int,
    inset: Float,
    peak: Float,
    em: Float,
    growth: CharGrowth
) {
    val lineStart = layout.getLineStart(visualLine)
    val lineEnd = layout.getLineEnd(visualLine, visibleEnd = true)
    val top = layout.getLineTop(visualLine) + inset
    val bottom = layout.getLineBottom(visualLine) + inset
    var at = lineStart
    var edge = layout.getLineLeft(visualLine) + inset

    for (index in motion.words.indices) {
        val span = motion.wordSpans.getOrNull(index) ?: continue
        val start = maxOf(span.first, lineStart)
        val end = minOf(span.last + 1, lineEnd)
        val held = motion.growingAt(index)?.takeIf { positionMs in it.startMs..it.restsAtMs }
        val lift = motion.wordLift(index, positionMs)
        if (start < end && (held != null || lift > 0.01f)) {
            val from = layout.xAt(start, visualLine, inset)
            val to = layout.xAt(end, visualLine, inset)
            if (to > from) {
                if (start > at) {
                    clipRect(edge, top, from, bottom) { this@drawRisenVisualLine.drawContent() }
                }
                drawRisenWord(
                    layout = layout,
                    held = held,
                    lift = lift,
                    motion = motion,
                    positionMs = positionMs,
                    visualLine = visualLine,
                    start = start,
                    end = end,
                    from = from,
                    to = to,
                    top = top,
                    bottom = bottom,
                    inset = inset,
                    peak = peak,
                    em = em,
                    growth = growth
                )
                at = end
                edge = to
            }
        }
    }
    if (at < lineEnd) {
        clipRect(edge, top, layout.getLineRight(visualLine) + inset, bottom) {
            this@drawRisenVisualLine.drawContent()
        }
    }
}

private fun ContentDrawScope.drawRisenWord(
    layout: TextLayoutResult,
    held: GrowingWord?,
    lift: Float,
    motion: LyricLineMotion,
    positionMs: Long,
    visualLine: Int,
    start: Int,
    end: Int,
    from: Float,
    to: Float,
    top: Float,
    bottom: Float,
    inset: Float,
    peak: Float,
    em: Float,
    growth: CharGrowth
) {
    if (held != null) {
        drawGrowEach(
            layout = layout,
            word = held,
            motion = motion,
            positionMs = positionMs,
            visualLine = visualLine,
            start = start,
            end = end,
            top = top,
            bottom = bottom,
            inset = inset,
            peak = peak,
            em = em,
            growth = growth
        )
    } else {
        clipRect(from, top - peak, to, bottom) {
            translate(top = -lift * peak) { this@drawRisenWord.drawContent() }
        }
    }
}

private fun ContentDrawScope.drawGrowEach(
    layout: TextLayoutResult,
    word: GrowingWord,
    motion: LyricLineMotion,
    positionMs: Long,
    visualLine: Int,
    start: Int,
    end: Int,
    top: Float,
    bottom: Float,
    inset: Float,
    peak: Float,
    em: Float,
    growth: CharGrowth
) {
    val fall = motion.wordFall(word.index, positionMs)
    val first = motion.wordSpans.getOrNull(word.index)?.first ?: 0
    val ceiling = top - peak * GROW_HEADROOM
    val middle = (top + bottom) / 2f
    for (char in start until end) {
        word.sampleInto(char - first, positionMs, growth)
        val from = layout.xAt(char, visualLine, inset)
        val to = layout.xAt(char + 1, visualLine, inset)
        if (to > from) {
            val dx = growth.shift * em
            val dy = -growth.rise * peak * fall
            val overhang = (to - from) * (growth.scale - 1f) / 2f
            val descenderRoom = (bottom - top) * (growth.scale - 1f) / 2f
            clipRect(from - overhang + dx, ceiling, to + overhang + dx, bottom + descenderRoom) {
                translate(left = dx, top = dy) {
                    scale(growth.scale, growth.scale, Offset((from + to) / 2f, middle)) {
                        this@drawGrowEach.drawContent()
                    }
                }
            }
        }
    }
}

internal fun Modifier.lyricsFadingEdges(fadeDp: Dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        clipRect {
            this@drawWithContent.drawContent()
            val fade = fadeDp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = 0f,
                    endY = fade
                ),
                blendMode = BlendMode.DstIn
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = (size.height - fade).coerceAtLeast(0f),
                    endY = size.height
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }
