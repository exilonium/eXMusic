package app.exmusic.exilonium.ui.screens.player

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.onOverlay
import app.exmusic.core.ui.onOverlayShimmer
import app.exmusic.core.ui.overlay
import app.exmusic.core.ui.utils.dp
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Lyrics
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.service.LOCAL_KEY_PREFIX
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.ui.components.LocalMenuState
import app.exmusic.exilonium.ui.components.themed.CircularProgressIndicator
import app.exmusic.exilonium.ui.components.themed.DefaultDialog
import app.exmusic.exilonium.ui.components.themed.DialogTextButton
import app.exmusic.exilonium.ui.components.themed.Menu
import app.exmusic.exilonium.ui.components.themed.MenuEntry
import app.exmusic.exilonium.ui.components.themed.TextField
import app.exmusic.exilonium.ui.components.themed.TextFieldDialog
import app.exmusic.exilonium.ui.components.themed.TextPlaceholder
import app.exmusic.exilonium.ui.modifiers.verticalFadingEdge
import app.exmusic.exilonium.utils.DisposableListener
import app.exmusic.exilonium.utils.LyricSentence
import app.exmusic.exilonium.utils.LyricWord
import app.exmusic.exilonium.utils.LyricsPlus
import app.exmusic.exilonium.utils.SynchronizedLyrics
import app.exmusic.exilonium.utils.SynchronizedLyricsParser
import app.exmusic.exilonium.utils.SynchronizedLyricsState
import app.exmusic.exilonium.utils.bold
import app.exmusic.exilonium.utils.center
import app.exmusic.exilonium.utils.color
import app.exmusic.exilonium.utils.isInPip
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.performToggleHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.toast
import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.models.bodies.NextBody
import app.exmusic.providers.innertube.requests.lyrics
import app.exmusic.providers.kugou.KuGou
import app.exmusic.providers.lrclib.LrcLib
import app.exmusic.providers.lrclib.models.Track
import com.valentinilk.shimmer.shimmer
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val UPDATE_DELAY = 50L
private const val MAX_UPDATE_DELAY = 500L

private const val SNAP_BACK_NEAR_MS = 600L
private const val SNAP_BACK_FAR_MS = 5_000L

// How much a synchronized lyrics line shrinks while it is being pressed, so a tap is visible
private const val PRESSED_LINE_SCALE = 0.94f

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
    inset: Float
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
        minOf(WIPE_FEATHER.toPx(), if (rtl) lineRight - charPos else charPos - lineLeft)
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
    inset: Float
) {
    if (revealedChars <= 0f) return
    val textLen = layout.layoutInput.text.length
    if (revealedChars >= textLen) {
        drawContent()
        return
    }
    val offset = layout.getLineStart(0).coerceIn(0, (textLen - 1).coerceAtLeast(0))
    val rtl = layout.getParagraphDirection(offset) == ResolvedTextDirection.Rtl

    for (visualLine in 0 until layout.lineCount) {
        if (revealedChars <= layout.getLineStart(visualLine)) return
        drawSweptVisualLine(layout, visualLine, revealedChars, spans, rtl, inset)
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
    inset: Float
) {
    val maxFeatherPx = WIPE_FEATHER.toPx()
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
private fun WordSyncedLyricLine(
    sentence: LyricSentence,
    positionProvider: () -> Long,
    isPlaying: Boolean,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    playbackSpeed: Float = 1f,
    glow: Boolean = false,
    rise: Boolean = glow,
    roomDp: Dp = if (glow) GLOW_ROOM else 0.dp,
    tailAlpha: Float = UNSUNG_ALPHA,
    contentAlignment: Alignment = Alignment.Center
) {
    val currentPositionProvider by rememberUpdatedState(positionProvider)
    val currentPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    var position by remember(sentence) { mutableLongStateOf(positionProvider()) }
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

    LaunchedEffect(isPlaying, sentence, isActive) {
        val initialPos = currentPositionProvider()
        val settling = !isActive && initialPos in minStartMs..(maxEndMs + 800L)
        if (!isPlaying || (!isActive && !settling)) {
            position = initialPos
            return@LaunchedEffect
        }

        var lastFrameMs = SystemClock.elapsedRealtime()
        var currentPos = initialPos.toDouble()
        position = currentPos.toLong()

        while (isActive || currentPos <= maxEndMs + 800L) {
            withFrameMillis {
                val now = SystemClock.elapsedRealtime()
                val dt = (now - lastFrameMs).coerceAtLeast(0L)
                lastFrameMs = now

                val freshPos = currentPositionProvider().toDouble()
                val error = freshPos - currentPos
                if (kotlin.math.abs(error) > 300.0) {
                    currentPos = freshPos
                } else {
                    val step = dt * currentPlaybackSpeed.toDouble()
                    val closing = error * (dt / (dt + 600.0))
                    currentPos += step + closing.coerceIn(-0.5 * step, 0.25 * step)
                }
                position = currentPos.toLong()
            }
        }
    }
    val glowAlpha by animateFloatAsState(
        targetValue = if (glow) GLOW_ALPHA else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "lyricGlow"
    )
    val roomModifier = if (roomDp > 0.dp) Modifier.padding(roomDp) else Modifier

    val riseModifier: (Modifier) -> Modifier = { inner ->
        Modifier
            .drawWithContent {
                val measured = textLayoutResult
                if (measured == null || !rise) {
                    drawContent()
                } else {
                    val currentPos = if (isPlaying) position else positionProvider()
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

        if (glowAlpha > 0.01f) BasicText(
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
                    val currentPos = if (isPlaying) position else positionProvider()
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
                        val currentPos = if (isPlaying) position else positionProvider()
                        if (layout == null || currentPos < minStartMs) return@drawWithContent
                        if (!isActive && currentPos >= maxEndMs) return@drawWithContent
                        if (currentPos >= maxEndMs) {
                            drawContent()
                            return@drawWithContent
                        }
                        if (motion.isMonotonic) {
                            drawSweptLine(
                                layout = layout,
                                revealedChars = motion.revealedChars(currentPos),
                                spans = motion.wordSpans,
                                inset = 0f
                            )
                        } else {
                            drawPerWordWipe(layout, motion, currentPos, 0f)
                        }
                    }
            )
        )
    }
}

enum class LyricsMode {
    WORD_SYNC,
    LINE_SYNC,
    UNSYNC
}

@Composable
fun Lyrics(
    mediaId: String,
    isDisplayed: Boolean,
    onDismiss: () -> Unit,
    mediaMetadataProvider: () -> MediaMetadata,
    durationProvider: () -> Long,
    ensureSongInserted: () -> Unit,
    modifier: Modifier = Modifier,
    onMenuLaunch: () -> Unit = { },
    onOpenDialog: (() -> Unit)? = null,
    onClose: () -> Unit = onDismiss,
    shouldShowSynchronizedLyrics: Boolean = PlayerPreferences.isShowingSynchronizedLyrics,
    setShouldShowSynchronizedLyrics: (Boolean) -> Unit = {
        PlayerPreferences.isShowingSynchronizedLyrics = it
    },
    isWordSyncedEnabled: Boolean = PlayerPreferences.wordSyncedLyrics,
    setIsWordSyncedEnabled: (Boolean) -> Unit = {
        PlayerPreferences.wordSyncedLyrics = it
    },
    shouldKeepScreenAwake: Boolean = PlayerPreferences.lyricsKeepScreenAwake,
    shouldUpdateLyrics: Boolean = true,
    showControls: Boolean = true,
    fullScreen: Boolean = false,
    onToggleControls: (() -> Unit)? = null,
    onShowControls: (() -> Unit)? = null,
    onHideControls: (() -> Unit)? = null
) = AnimatedVisibility(
    visible = isDisplayed,
    enter = fadeIn(),
    exit = fadeOut()
) {
    val currentEnsureSongInserted by rememberUpdatedState(ensureSongInserted)
    val currentMediaMetadataProvider by rememberUpdatedState(mediaMetadataProvider)
    val currentDurationProvider by rememberUpdatedState(durationProvider)

    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val binder = LocalPlayerServiceBinder.current
    val density = LocalDensity.current
    val view = LocalView.current

    val pip = isInPip()

    var isPlaying by remember { mutableStateOf(binder?.player?.isPlaying == true) }
    binder?.player.DisposableListener {
        object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
    }

    var lyrics by remember { mutableStateOf<Lyrics?>(null) }

    val showSynchronizedLyrics = remember(shouldShowSynchronizedLyrics, lyrics) {
        shouldShowSynchronizedLyrics && lyrics?.synced?.isBlank() != true
    }

    var editing by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var picking by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var adjustingOffset by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var error by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }

    val text = remember(lyrics, showSynchronizedLyrics) {
        if (showSynchronizedLyrics) lyrics?.synced else lyrics?.fixed
    }
    var invalidLrc by remember(text) { mutableStateOf(false) }

    DisposableEffect(shouldKeepScreenAwake) {
        view.keepScreenOn = shouldKeepScreenAwake

        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(mediaId, shouldShowSynchronizedLyrics, isWordSyncedEnabled) {
        runCatching {
            withContext(Dispatchers.IO) {
                Database
                    .lyrics(mediaId)
                    .distinctUntilChanged()
                    .cancellable()
                    .collect { currentLyrics ->
                        val hasSynced = !currentLyrics?.synced.isNullOrBlank()
                        val hasFixed = !currentLyrics?.fixed.isNullOrBlank()
                        val isWordSynced = hasSynced &&
                            SynchronizedLyricsParser.hasWordSync(currentLyrics.synced.orEmpty())
                        val isManuallyPickedSynced =
                            currentLyrics?.synced?.startsWith(MANUAL_SYNC_TAG) == true

                        if (currentLyrics != null) {
                            withContext(Dispatchers.Main) {
                                lyrics = currentLyrics
                                error = (shouldShowSynchronizedLyrics && !hasSynced) ||
                                    (!shouldShowSynchronizedLyrics && !hasFixed)
                            }
                        }

                        val missingLyrics = !hasFixed || !hasSynced
                        val missingWordSync = shouldShowSynchronizedLyrics &&
                            isWordSyncedEnabled &&
                            !isWordSynced &&
                            !isManuallyPickedSynced
                        val needsFetch = (!shouldUpdateLyrics && currentLyrics == null) ||
                            (shouldUpdateLyrics && (missingLyrics || missingWordSync))

                        if (!needsFetch) return@collect

                        val mediaMetadata = currentMediaMetadataProvider()
                        var duration = withContext(Dispatchers.Main) { currentDurationProvider() }
                        var attempts = 0
                        while (duration == C.TIME_UNSET && attempts < 10) {
                            delay(100.milliseconds)
                            duration = withContext(Dispatchers.Main) { currentDurationProvider() }
                            attempts++
                        }
                        val durationSeconds = if (duration != C.TIME_UNSET) duration / 1000 else 0L

                        val album = mediaMetadata.albumTitle?.toString()
                        val artist = mediaMetadata.artist?.toString().orEmpty()
                        val title = mediaMetadata.title?.toString().orEmpty().let {
                            if (mediaId.startsWith(LOCAL_KEY_PREFIX)) it
                                .substringBeforeLast('.')
                                .trim()
                            else it
                        }

                        val youLySynced = if (!isWordSynced && !isManuallyPickedSynced && isWordSyncedEnabled) {
                            LyricsPlus.fetchLyrics(
                                title = title,
                                artist = artist,
                                durationSeconds = durationSeconds,
                                videoId = mediaId.takeUnless { it.startsWith(LOCAL_KEY_PREFIX) }
                            )
                        } else null

                        val currentFixed = currentLyrics?.fixed?.takeIf { it.isNotBlank() }
                        val fixed = currentFixed
                            ?: Innertube
                                .lyrics(NextBody(videoId = mediaId))
                                ?.getOrNull()
                            ?: youLySynced?.let {
                                SynchronizedLyricsParser.extractPlainText(it)
                            }
                            ?: LrcLib.bestLyrics(
                                artist = artist,
                                title = title,
                                duration = duration.milliseconds,
                                album = album,
                                synced = false
                            )?.map { it?.text }?.getOrNull()

                        val currentSynced = currentLyrics?.synced?.takeIf { it.isNotBlank() }
                        val synced = youLySynced
                            ?: currentSynced
                            ?: LrcLib.bestLyrics(
                                artist = artist,
                                title = title,
                                duration = duration.milliseconds,
                                album = album
                            )?.map { it?.text }?.getOrNull()
                            ?: LrcLib.bestLyrics(
                                artist = artist,
                                title = title.split("(")[0].trim(),
                                duration = duration.milliseconds,
                                album = album
                            )?.map { it?.text }?.getOrNull()
                            ?: KuGou.lyrics(
                                artist = artist,
                                title = title,
                                duration = durationSeconds
                            )?.map { it?.value }?.getOrNull()

                        val updated = Lyrics(
                            songId = mediaId,
                            fixed = fixed.orEmpty(),
                            synced = synced.orEmpty()
                        )

                        withContext(Dispatchers.Main) {
                            lyrics = updated
                            error = (shouldShowSynchronizedLyrics && updated.synced?.isBlank() == true) ||
                                (!shouldShowSynchronizedLyrics && updated.fixed?.isBlank() == true)
                        }

                        this@withContext.ensureActive()
                        transaction {
                            runCatching {
                                currentEnsureSongInserted()
                                Database.upsert(updated)
                            }
                        }
                    }
            }
        }.exceptionOrNull()?.let {
            if (it is CancellationException) throw it
            else it.printStackTrace()
        }
    }

    if (editing) TextFieldDialog(
        hintText = stringResource(R.string.enter_lyrics),
        initialTextInput = (if (shouldShowSynchronizedLyrics) {
            lyrics?.synced?.let { SynchronizedLyricsParser.toLrcString(it) }
        } else lyrics?.fixed).orEmpty(),
        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 10),
        isTextInputValid = { true },
        onDismiss = { editing = false },
        onAccept = {
            transaction {
                runCatching {
                    currentEnsureSongInserted()

                    Database.upsert(
                        if (shouldShowSynchronizedLyrics) Lyrics(
                            songId = mediaId,
                            fixed = lyrics?.fixed,
                            synced = it
                        ) else Lyrics(
                            songId = mediaId,
                            fixed = it,
                            synced = lyrics?.synced
                        )
                    )
                }.let { }
            }
        }
    )

    if (adjustingOffset && shouldShowSynchronizedLyrics) {
        val currentLyrics = lyrics
        if (currentLyrics != null) {
            val savedStartTime = remember(adjustingOffset) { currentLyrics.startTime }
            LyricsOffsetDialog(
                initialOffsetMs = (-(savedStartTime ?: 0L)).coerceIn(-MAX_LYRICS_OFFSET_MS, MAX_LYRICS_OFFSET_MS),
                onOffsetChange = { newOffsetMs ->
                    lyrics = currentLyrics.copy(startTime = if (newOffsetMs == 0L) null else -newOffsetMs)
                },
                onDismiss = {
                    lyrics = currentLyrics.copy(startTime = savedStartTime)
                    adjustingOffset = false
                },
                onSave = { finalOffsetMs ->
                    val newStartTime = if (finalOffsetMs == 0L) null else -finalOffsetMs
                    lyrics = currentLyrics.copy(startTime = newStartTime)
                    query {
                        currentEnsureSongInserted()
                        Database.upsert(currentLyrics.copy(startTime = newStartTime))
                    }
                    adjustingOffset = false
                }
            )
        } else {
            adjustingOffset = false
        }
    }

    if (picking) {
        val mediaMetadata = currentMediaMetadataProvider()
        val defaultQuery = mediaMetadata.title?.toString().orEmpty().let {
            if (mediaId.startsWith(LOCAL_KEY_PREFIX)) it
                .substringBeforeLast('.')
                .trim()
            else it
        }
        var query by rememberSaveable { mutableStateOf(defaultQuery) }
        val durationMs = currentDurationProvider()
        val durationSeconds = if (durationMs != C.TIME_UNSET) durationMs / 1000 else 0L
        val initialTab = when {
            !shouldShowSynchronizedLyrics -> LyricsMode.UNSYNC
            isWordSyncedEnabled -> LyricsMode.WORD_SYNC
            else -> LyricsMode.LINE_SYNC
        }

        fun savePickedLyrics(
            fixed: String? = lyrics?.fixed,
            synced: String? = lyrics?.synced,
            showSynced: Boolean
        ) {
            runCatching {
                transaction {
                    currentEnsureSongInserted()
                    Database.upsert(
                        Lyrics(
                            songId = mediaId,
                            fixed = fixed,
                            synced = synced
                        )
                    )
                }
            }.let { }
            setShouldShowSynchronizedLyrics(showSynced)
        }

        PickLyricsDialog(
            query = query,
            setQuery = { query = it },
            defaultQuery = defaultQuery,
            artist = mediaMetadata.artist?.toString().orEmpty(),
            durationSeconds = durationSeconds,
            videoId = mediaId.takeUnless { it.startsWith(LOCAL_KEY_PREFIX) },
            initialTab = initialTab,
            onDismiss = { picking = false },
            onSelectWordSync = { savePickedLyrics(synced = it, showSynced = true) },
            onSelectSync = { track ->
                val rawSynced = track.syncedLyrics.orEmpty()
                val taggedSynced = if (
                    SynchronizedLyricsParser.hasWordSync(rawSynced) ||
                    rawSynced.startsWith(MANUAL_SYNC_TAG)
                ) rawSynced else "$MANUAL_SYNC_TAG\n$rawSynced"
                savePickedLyrics(synced = taggedSynced, showSynced = true)
            },
            onSelectUnsync = { savePickedLyrics(fixed = it.plainLyrics, showSynced = false) }
        )
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .let {
                if (fullScreen && onToggleControls == null) it
                else it.pointerInput(fullScreen, onToggleControls) {
                    detectTapGestures(
                        onTap = {
                            if (fullScreen) onToggleControls?.invoke()
                            else onDismiss()
                        }
                    )
                }
            }
            .fillMaxSize()
            .background(if (fullScreen) Color.Transparent else colorPalette.overlay)
    ) {
        val animatedHeight by animateDpAsState(
            targetValue = this.maxHeight, // `this` needed, thanks Android Lint!
            label = ""
        )

        AnimatedVisibility(
            visible = error,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            BasicText(
                text = stringResource(
                    if (shouldShowSynchronizedLyrics) R.string.synchronized_lyrics_not_available
                    else R.string.lyrics_not_available
                ),
                style = typography.xs.center.medium.color(colorPalette.onOverlay),
                modifier = Modifier
                    .background(Color.Black.copy(0.4f))
                    .padding(all = 8.dp)
                    .fillMaxWidth(),
                maxLines = if (pip) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedVisibility(
            visible = !text.isNullOrBlank() && !error && invalidLrc && shouldShowSynchronizedLyrics,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            BasicText(
                text = stringResource(R.string.invalid_synchronized_lyrics),
                style = typography.xs.center.medium.color(colorPalette.onOverlay),
                modifier = Modifier
                    .background(Color.Black.copy(0.4f))
                    .padding(all = 8.dp)
                    .fillMaxWidth(),
                maxLines = if (pip) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )
        }

        val lyricsState = rememberSaveable(text) {
            text?.takeIf { it.isNotBlank() }?.let {
                SynchronizedLyricsParser.parse(it)
            } ?: SynchronizedLyricsState(sentences = null, offset = 0L)
        }

        val synchronizedLyrics = remember(lyricsState) {
            invalidLrc = lyricsState.sentences == null
            lyricsState.sentences?.let {
                SynchronizedLyrics(it.toImmutableList()) {
                    binder?.player?.let { player ->
                        player.currentPosition + UPDATE_DELAY + lyricsState.offset -
                            (lyrics?.startTime ?: 0L)
                    } ?: 0L
                }
            }
        }

        AnimatedContent(
            targetState = showSynchronizedLyrics,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = ""
        ) { synchronized ->
            val lazyListState = rememberLazyListState()
            if (synchronized) {
                // Bumped whenever a line is tapped, so the scroll loop restarts and re-centers on
                // the line we just seeked to instead of waiting for the next poll
                var seekTrigger by remember { mutableIntStateOf(0) }

                // Reading ahead means scrolling away from the playing line, so the automatic
                // scrolling stands down while a user drag or fling is in progress and for a moment
                // after it settles, then re-centers. Without tracking programmatic scrolls vs user
                // scroll/fling, lifting a finger after a fling would start the resume timer early
                // or let auto-scroll fight the fling.
                var scrollInCode by remember(synchronizedLyrics) { mutableStateOf(false) }
                val dragged by lazyListState.interactionSource.collectIsDraggedAsState()
                val isManualScrolling by remember(lazyListState, dragged) {
                    derivedStateOf { dragged || (lazyListState.isScrollInProgress && !scrollInCode) }
                }
                var autoScroll by remember(synchronizedLyrics) { mutableStateOf(true) }
                val controlsOnScroll = rememberLyricsControlsOnScroll(
                    onReveal = onShowControls,
                    onHide = onHideControls
                )

                val activeIndex = synchronizedLyrics?.index ?: 0
                val activeTargetIndex = if (fullScreen) {
                    activeIndex.coerceIn(0, (synchronizedLyrics?.sentences?.lastIndex ?: 0).coerceAtLeast(0))
                } else {
                    (activeIndex + 1).coerceIn(0, synchronizedLyrics?.sentences?.size ?: 0)
                }
                val activeOnScreen by remember(lazyListState, activeTargetIndex) {
                    derivedStateOf {
                        lazyListState.layoutInfo.visibleItemsInfo.any { it.index == activeTargetIndex }
                    }
                }

                LaunchedEffect(isPlaying) {
                    if (isPlaying && !isManualScrolling) {
                        autoScroll = true
                    }
                }

                LaunchedEffect(isManualScrolling, isPlaying, activeOnScreen) {
                    if (isManualScrolling) {
                        autoScroll = false
                    } else if (!autoScroll && isPlaying) {
                        delay(if (activeOnScreen) SNAP_BACK_NEAR_MS else SNAP_BACK_FAR_MS)
                        autoScroll = true
                    }
                }

                LaunchedEffect(synchronizedLyrics) {
                    val currentSynchronizedLyrics = synchronizedLyrics ?: return@LaunchedEffect
                    currentSynchronizedLyrics.update()
                    while (true) {
                        // Sleep until the next sentence is due instead of polling at 20 Hz; the
                        // cap keeps seeks and speed changes from stalling the scroll for long
                        val speed = binder?.player?.playbackParameters?.speed
                            ?.takeIf { it > 0f } ?: 1f

                        delay(
                            currentSynchronizedLyrics.millisUntilNextSentence()
                                ?.let { (it / speed).toLong() }
                                ?.coerceIn(UPDATE_DELAY, MAX_UPDATE_DELAY)
                                ?: MAX_UPDATE_DELAY
                        )
                        currentSynchronizedLyrics.update()
                    }
                }

                var lastSyncedIndex by remember(synchronizedLyrics) { mutableIntStateOf(-1) }
                var lastSeekTrigger by remember(synchronizedLyrics) { mutableIntStateOf(0) }
                var scrollRun by remember(synchronizedLyrics) {
                    mutableStateOf(LyricScrollRun(0, 0f, LYRIC_SETTLE_MS))
                }
                val scrollSince = remember(synchronizedLyrics) { mutableFloatStateOf(0f) }

                LaunchedEffect(scrollRun.id) {
                    if (scrollRun.id == 0) return@LaunchedEffect
                    animate(
                        initialValue = 0f,
                        targetValue = scrollRun.spanMs,
                        animationSpec = tween(scrollRun.spanMs.toInt(), easing = LinearEasing)
                    ) { value, _ -> scrollSince.floatValue = value }
                }

                LaunchedEffect(
                    synchronizedLyrics,
                    synchronizedLyrics?.index,
                    density,
                    if (fullScreen) Unit else animatedHeight,
                    seekTrigger,
                    autoScroll,
                    isManualScrolling
                ) {
                    if (!autoScroll || isManualScrolling) return@LaunchedEffect
                    val currentSynchronizedLyrics = synchronizedLyrics ?: return@LaunchedEffect
                    if (fullScreen) {
                        snapshotFlow { lazyListState.layoutInfo }.first { it.viewportSize.height > 0 }
                    }
                    val centerOffset = with(density) {
                        if (fullScreen) 0 else (-animatedHeight / 3).roundToPx()
                    }
                    val targetIndex = if (fullScreen) {
                        currentSynchronizedLyrics.index
                            .coerceIn(0, currentSynchronizedLyrics.sentences.lastIndex.coerceAtLeast(0))
                    } else {
                        (currentSynchronizedLyrics.index + 1)
                            .coerceIn(0, currentSynchronizedLyrics.sentences.size)
                    }
                    val shouldAnimate = lastSyncedIndex != -1 && (
                        lastSyncedIndex != currentSynchronizedLyrics.index ||
                            lastSeekTrigger != seekTrigger
                        )
                    lastSyncedIndex = currentSynchronizedLyrics.index
                    lastSeekTrigger = seekTrigger

                    val visible = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }

                    scrollInCode = true
                    try {
                        when {
                            !shouldAnimate -> lazyListState.scrollToItem(
                                index = targetIndex,
                                scrollOffset = centerOffset
                            )

                            visible != null -> {
                                val distance = (visible.offset - centerOffset).toFloat()
                                val span = if (fullScreen) {
                                    val sentences = currentSynchronizedLyrics.sentences
                                    val current = sentences.getOrNull(currentSynchronizedLyrics.index)
                                    val next = sentences.getOrNull(currentSynchronizedLyrics.index + 1)
                                    val gap = if (current != null && next != null) {
                                        next.startMs - current.endMs
                                    } else {
                                        SCROLL_LEAD_MIN_MS
                                    }
                                    val leadMs = gap.coerceIn(SCROLL_LEAD_MIN_MS, SCROLL_LEAD_MAX_MS).toInt()
                                    scrollRun = LyricScrollRun(scrollRun.id + 1, distance, leadMs)
                                    leadMs
                                } else {
                                    LYRIC_SETTLE_MS
                                }
                                lazyListState.animateScrollBy(
                                    value = distance,
                                    animationSpec = tween(durationMillis = span, easing = LYRIC_EASING)
                                )
                            }

                            else -> lazyListState.animateScrollToItem(
                                index = targetIndex,
                                scrollOffset = centerOffset
                            )
                        }
                    } finally {
                        scrollInCode = false
                    }
                }

                val lyricStyle = if (fullScreen) typography.xxl.bold.copy(
                    fontSize = 34.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Start
                ) else typography.xs.center.medium

                val lineRoom = if (fullScreen) GLOW_ROOM else 0.dp
                val haptic = rememberHapticFeedback()
                val hasDuet = remember(synchronizedLyrics) {
                    synchronizedLyrics?.sentences?.any { it.agent != null } == true
                }
                val browsing = fullScreen && (!autoScroll || isManualScrolling || dragged)

                if (synchronizedLyrics != null) LazyColumn(
                    state = lazyListState,
                    horizontalAlignment = if (fullScreen) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    contentPadding = if (fullScreen) PaddingValues(
                        top = 56.dp - lineRoom,
                        bottom = maxHeight * 0.8f,
                        start = 24.dp - lineRoom,
                        end = 24.dp - lineRoom
                    ) else PaddingValues(horizontal = 48.dp),
                    modifier = Modifier
                        .let {
                            if (fullScreen) it.nestedScroll(controlsOnScroll).lyricsFadingEdges(48.dp)
                            else it.verticalFadingEdge()
                        }
                        .fillMaxWidth()
                ) {
                    if (!fullScreen) item(key = "header", contentType = 0) {
                        Spacer(modifier = Modifier.height(maxHeight * 0.35f))
                    }
                    itemsIndexed(
                        items = synchronizedLyrics.sentences,
                        key = { index, _ -> index },
                        contentType = { _, _ -> 1 }
                    ) { index, sentence ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val isCurrentLine = index == synchronizedLyrics.index
                        val step = kotlin.math.abs(index - synchronizedLyrics.index)
                            .coerceAtMost(LINE_FALLOFF_ALPHA.lastIndex)
                        val isSung = index < synchronizedLyrics.index

                        val lineAlpha by animateFloatAsState(
                            targetValue = when {
                                pressed || isCurrentLine -> 1f
                                browsing -> BROWSING_ALPHA
                                fullScreen -> LINE_FALLOFF_ALPHA[step]
                                else -> 1f
                            },
                            animationSpec = tween(
                                durationMillis = LYRIC_SETTLE_MS,
                                easing = LYRIC_EASING
                            ),
                            label = ""
                        )
                        val split = remember(sentence) { sentence.splitBackgroundVocal() }
                        val leadSentence = split.lead
                        val backingSentence = split.background
                        val useWordSync = leadSentence.isWordSynced &&
                            isWordSyncedEnabled &&
                            (fullScreen || isCurrentLine)

                        val tailAlpha by if (fullScreen && leadSentence.isWordSynced && isWordSyncedEnabled) {
                            animateFloatAsState(
                                targetValue = if (isSung) 1f else UNSUNG_ALPHA,
                                label = ""
                            )
                        } else {
                            remember { mutableFloatStateOf(UNSUNG_ALPHA) }
                        }

                        val color by if (!useWordSync || sentence.text.isBlank()) {
                            animateColorAsState(
                                when {
                                    pressed || isCurrentLine -> Color.White
                                    fullScreen -> Color.White.copy(alpha = if (isSung) 1f else UNSUNG_ALPHA)
                                    else -> colorPalette.textDisabled
                                },
                                animationSpec = tween(
                                    durationMillis = LYRIC_SETTLE_MS,
                                    easing = LYRIC_EASING
                                )
                            )
                        } else {
                            remember { mutableStateOf(Color.White) }
                        }
                        val scale by animateFloatAsState(
                            targetValue = when {
                                pressed -> PRESSED_LINE_SCALE
                                fullScreen && !isCurrentLine -> INACTIVE_SCALE
                                else -> 1f
                            },
                            animationSpec = tween(
                                durationMillis = if (pressed) 120 else LYRIC_SETTLE_MS,
                                easing = LYRIC_EASING
                            ),
                            label = ""
                        )
                        val blurRadius by animateDpAsState(
                            targetValue = if (!fullScreen || isCurrentLine || browsing) 0.dp
                            else LINE_FALLOFF_BLUR[step.coerceAtMost(LINE_FALLOFF_BLUR.lastIndex)],
                            animationSpec = tween(
                                durationMillis = LYRIC_SETTLE_MS,
                                easing = LYRIC_EASING
                            ),
                            label = ""
                        )

                        val lineAlign = if (!fullScreen) TextAlign.Center else when (sentence.agent?.lowercase()) {
                            "v2", "v2000", "opposite", "right" -> TextAlign.End
                            "v1000", "group" -> TextAlign.Center
                            else -> TextAlign.Start
                        }
                        val lineAlignment = when (lineAlign) {
                            TextAlign.End -> Alignment.CenterEnd
                            TextAlign.Center -> Alignment.Center
                            else -> Alignment.CenterStart
                        }
                        val lineTransformOriginX = when (lineAlign) {
                            TextAlign.End -> 1f
                            TextAlign.Center -> 0.5f
                            else -> 0f
                        }
                        val lineStyle = if (fullScreen) lyricStyle.copy(textAlign = lineAlign) else lyricStyle

                        val behind = if (scrollRun.delta >= 0f) {
                            index - synchronizedLyrics.index
                        } else {
                            synchronizedLyrics.index - index
                        }
                        val staggerDelay = behind.coerceIn(0, STAGGER_STEPS) *
                            STAGGER_FRACTION * scrollRun.durationMs

                        val lineModifier = Modifier
                            .fillMaxWidth()
                            .let {
                                if (fullScreen && hasDuet && lineAlign != TextAlign.Center) {
                                    it.padding(
                                        start = if (lineAlign == TextAlign.End) DUET_LANE else 0.dp,
                                        end = if (lineAlign == TextAlign.Start) DUET_LANE else 0.dp
                                    )
                                } else it
                            }
                            .let { if (fullScreen) it.clip(RoundedCornerShape(10.dp)) else it }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(),
                                enabled = binder?.player != null
                            ) {
                                haptic.performTickHaptic()
                                binder?.player?.seekTo(
                                    (sentence.startMs - lyricsState.offset + (lyrics?.startTime ?: 0L))
                                        .coerceAtLeast(0L)
                                )
                                synchronizedLyrics.update()
                                autoScroll = true
                                seekTrigger++
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                if (fullScreen) {
                                    alpha = lineAlpha
                                    transformOrigin = TransformOrigin(lineTransformOriginX, 0.5f)
                                    translationY = if (staggerDelay > 0f) {
                                        val elapsed = scrollSince.floatValue
                                        scrollRun.delta * (
                                            LYRIC_EASING.transform((elapsed / scrollRun.durationMs).coerceIn(0f, 1f)) -
                                                LYRIC_EASING.transform(
                                                    ((elapsed - staggerDelay) / scrollRun.durationMs).coerceIn(0f, 1f)
                                                )
                                            )
                                    } else {
                                        0f
                                    }
                                }
                            }
                            .blur(blurRadius, BlurredEdgeTreatment.Unbounded)
                            .padding(vertical = if (fullScreen) 12.dp - lineRoom else 4.dp)

                        val nonWordModifier = if (lineRoom > 0.dp) lineModifier.padding(lineRoom) else lineModifier

                        if (sentence.text.isBlank()) Box(
                            modifier = nonWordModifier,
                            contentAlignment = lineAlignment
                        ) {
                            if (fullScreen) FullscreenGapIndicator(
                                sentence = sentence,
                                positionProvider = synchronizedLyrics.positionProvider,
                                isActive = isCurrentLine,
                                isSung = isSung,
                                isPlaying = isPlaying,
                                playbackSpeed = binder?.player?.playbackParameters?.speed ?: 1f,
                                color = color
                            ) else Image(
                                painter = painterResource(R.drawable.musical_notes),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(color),
                                modifier = Modifier.height(typography.xs.fontSize.dp)
                            )
                        } else if (backingSentence == null) {
                            if (useWordSync) WordSyncedLyricLine(
                                sentence = leadSentence,
                                positionProvider = synchronizedLyrics.positionProvider,
                                isPlaying = isPlaying,
                                textStyle = lineStyle,
                                modifier = lineModifier,
                                isActive = isCurrentLine,
                                playbackSpeed = binder?.player?.playbackParameters?.speed ?: 1f,
                                glow = fullScreen && isCurrentLine,
                                rise = fullScreen,
                                roomDp = lineRoom,
                                tailAlpha = if (fullScreen) tailAlpha else 0.35f,
                                contentAlignment = lineAlignment
                            ) else BasicText(
                                text = leadSentence.text,
                                style = lineStyle.color(color),
                                modifier = nonWordModifier
                            )
                        } else {
                            var backingVisible by remember(backingSentence) { mutableStateOf(false) }
                            if (backingSentence.isWordSynced && isWordSyncedEnabled) {
                                LaunchedEffect(isCurrentLine, isPlaying, backingSentence) {
                                    val openAt = backingSentence.startMs - BACKING_LEAD_MS
                                    val closeAt = backingSentence.endMs
                                    val initialNow = synchronizedLyrics.positionProvider()
                                    if (!isCurrentLine && initialNow !in openAt until closeAt) {
                                        backingVisible = false
                                        return@LaunchedEffect
                                    }
                                    val speed = (binder?.player?.playbackParameters?.speed ?: 1f).coerceAtLeast(0.1f)
                                    while (true) {
                                        val now = synchronizedLyrics.positionProvider()
                                        backingVisible = now in openAt until closeAt
                                        if (!isPlaying || now >= closeAt || (!isCurrentLine && now < openAt)) break
                                        val target = if (now < openAt) openAt else closeAt
                                        delay(((target - now) / speed).toLong().coerceIn(16L, 250L))
                                    }
                                }
                            } else {
                                backingVisible = isCurrentLine
                            }

                            val backingOpen = animateFloatAsState(
                                targetValue = if (backingVisible) 1f else 0f,
                                animationSpec = if (backingVisible) tween(
                                    durationMillis = BACKING_OPEN_MS,
                                    easing = LYRIC_EASING
                                ) else tween(
                                    durationMillis = BACKING_CLOSE_MS,
                                    delayMillis = if (isSung) LYRIC_SETTLE_MS else 0,
                                    easing = FastOutSlowInEasing
                                ),
                                label = "backingOpen"
                            )
                            val backingStyle = if (fullScreen) lineStyle.copy(
                                fontSize = BACKING_FONT_SIZE,
                                lineHeight = BACKING_LINE_HEIGHT
                            ) else lineStyle.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                            val backingUseWordSync = backingSentence.isWordSynced &&
                                isWordSyncedEnabled &&
                                (fullScreen || isCurrentLine || backingVisible)

                            Column(modifier = lineModifier) {
                                if (useWordSync) WordSyncedLyricLine(
                                    sentence = leadSentence,
                                    positionProvider = synchronizedLyrics.positionProvider,
                                    isPlaying = isPlaying,
                                    textStyle = lineStyle,
                                    isActive = isCurrentLine,
                                    playbackSpeed = binder?.player?.playbackParameters?.speed ?: 1f,
                                    glow = fullScreen && isCurrentLine,
                                    rise = fullScreen,
                                    roomDp = lineRoom,
                                    tailAlpha = if (fullScreen) tailAlpha else 0.35f,
                                    contentAlignment = lineAlignment,
                                    modifier = Modifier.fillMaxWidth()
                                ) else BasicText(
                                    text = leadSentence.text,
                                    style = lineStyle.color(color),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .let { if (lineRoom > 0.dp) it.padding(lineRoom) else it }
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .revealBacking(
                                            progress = backingOpen,
                                            transformOriginX = lineTransformOriginX
                                        )
                                        .let {
                                            if (lineRoom > 0.dp) it.padding(
                                                start = lineRoom,
                                                end = lineRoom,
                                                bottom = lineRoom
                                            ) else it.padding(top = 2.dp)
                                        }
                                        .graphicsLayer { alpha = BACKING_ALPHA }
                                ) {
                                    if (backingUseWordSync) WordSyncedLyricLine(
                                        sentence = backingSentence,
                                        positionProvider = synchronizedLyrics.positionProvider,
                                        isPlaying = isPlaying,
                                        textStyle = backingStyle,
                                        isActive = isCurrentLine || backingVisible,
                                        playbackSpeed = binder?.player?.playbackParameters?.speed ?: 1f,
                                        glow = false,
                                        roomDp = 0.dp,
                                        tailAlpha = if (fullScreen) tailAlpha else 0.35f,
                                        contentAlignment = lineAlignment,
                                        modifier = Modifier.fillMaxWidth()
                                    ) else BasicText(
                                        text = backingSentence.text,
                                        style = backingStyle.color(color),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    if (!fullScreen) item(key = "footer", contentType = 0) {
                        Spacer(modifier = Modifier.height(maxHeight * 0.55f))
                    }
                }
            } else BasicText(
                text = lyrics?.fixed.orEmpty(),
                style = if (fullScreen) typography.l.bold.color(Color.White.copy(alpha = 0.9f))
                else typography.xs.center.medium.color(colorPalette.onOverlay),
                modifier = Modifier
                    .let {
                        if (fullScreen) it.lyricsFadingEdges(48.dp)
                        else it.verticalFadingEdge()
                    }
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .padding(vertical = maxHeight / 4, horizontal = 28.dp)
            )
        }

        if (text == null && !error) Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.shimmer()
        ) {
            repeat(4) {
                TextPlaceholder(
                    color = colorPalette.onOverlayShimmer,
                    modifier = Modifier.alpha(1f - it * 0.2f)
                )
            }
        }

        if (showControls) {
            val controlsHaptic = rememberHapticFeedback()
            // With no lyrics the overlay is a bare scrim, so a tap anywhere already dismisses it and
            // an explicit close button is only clutter. It exists because tapping a synchronized
            // line seeks instead of dismissing, which cannot happen when there are no lines.
            if (!fullScreen && !text.isNullOrBlank() && !error) Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(56.dp)
                    .clickable(
                        indication = ripple(bounded = false, radius = 24.dp),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            controlsHaptic.performTickHaptic()
                            onClose()
                        }
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.close),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                    modifier = Modifier.size(20.dp)
                )
            }

            if (onOpenDialog != null) Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(56.dp)
                    .clickable(
                        indication = ripple(bounded = false, radius = 24.dp),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            controlsHaptic.performTickHaptic()
                            onOpenDialog()
                        }
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.expand),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(56.dp)
                    .clickable(
                        indication = ripple(bounded = false, radius = 24.dp),
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            controlsHaptic.performTickHaptic()
                            onMenuLaunch()
                            menuState.display {
                                Menu {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 6.dp)
                                    ) {
                                        val currentMode = when {
                                            !shouldShowSynchronizedLyrics -> LyricsMode.UNSYNC
                                            isWordSyncedEnabled -> LyricsMode.WORD_SYNC
                                            else -> LyricsMode.LINE_SYNC
                                        }

                                        val pills = listOf(
                                            Triple(LyricsMode.WORD_SYNC, "Word-sync", R.drawable.sparkles),
                                            Triple(LyricsMode.LINE_SYNC, "Sync", R.drawable.time),
                                            Triple(LyricsMode.UNSYNC, "Unsync", R.drawable.text)
                                        )

                                        pills.forEach { (mode, label, icon) ->
                                            val isSelected = currentMode == mode

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(thumbnailShape)
                                                    .clickable {
                                                        controlsHaptic.performToggleHaptic(true)
                                                        when (mode) {
                                                            LyricsMode.WORD_SYNC -> {
                                                                setShouldShowSynchronizedLyrics(true)
                                                                setIsWordSyncedEnabled(true)
                                                            }

                                                            LyricsMode.LINE_SYNC -> {
                                                                setShouldShowSynchronizedLyrics(true)
                                                                setIsWordSyncedEnabled(false)
                                                            }

                                                            LyricsMode.UNSYNC -> {
                                                                setShouldShowSynchronizedLyrics(false)
                                                            }
                                                        }
                                                        menuState.hide()
                                                    }
                                                    .background(
                                                        if (isSelected) colorPalette.accent
                                                        else colorPalette.background0,
                                                        thumbnailShape
                                                    )
                                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(icon),
                                                    contentDescription = null,
                                                    colorFilter = ColorFilter.tint(
                                                        if (isSelected) colorPalette.onAccent
                                                        else colorPalette.textSecondary
                                                    ),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                BasicText(
                                                    text = label,
                                                    style = typography.xxs.medium.center.copy(
                                                        color = if (isSelected) colorPalette.onAccent
                                                        else colorPalette.textSecondary
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    MenuEntry(
                                        icon = R.drawable.pencil,
                                        text = stringResource(R.string.edit_lyrics),
                                        onClick = {
                                            menuState.hide()
                                            editing = true
                                        }
                                    )

                                    val errorMsg = stringResource(R.string.no_browser_installed)
                                    MenuEntry(
                                        icon = R.drawable.search,
                                        text = stringResource(R.string.search_lyrics_online),
                                        onClick = {
                                            menuState.hide()
                                            val mediaMetadata = currentMediaMetadataProvider()

                                            try {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_WEB_SEARCH).apply {
                                                        putExtra(
                                                            SearchManager.QUERY,
                                                            "${mediaMetadata.title} ${mediaMetadata.artist} lyrics"
                                                        )
                                                    }
                                                )
                                            } catch (_: ActivityNotFoundException) {
                                                context.toast(errorMsg)
                                            }
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.sync,
                                        text = stringResource(R.string.refetch_lyrics),
                                        enabled = lyrics != null,
                                        onClick = {
                                            menuState.hide()

                                            transaction {
                                                runCatching {
                                                    currentEnsureSongInserted()

                                                    Database.upsert(
                                                        if (shouldShowSynchronizedLyrics) Lyrics(
                                                            songId = mediaId,
                                                            fixed = lyrics?.fixed,
                                                            synced = null
                                                        ) else Lyrics(
                                                            songId = mediaId,
                                                            fixed = null,
                                                            synced = lyrics?.synced
                                                        )
                                                    )
                                                }.let { }
                                            }
                                        }
                                    )

                                    MenuEntry(
                                        icon = R.drawable.download,
                                        text = stringResource(R.string.pick_lyrics),
                                        onClick = {
                                            menuState.hide()
                                            picking = true
                                        }
                                    )

                                    if (shouldShowSynchronizedLyrics) {
                                        MenuEntry(
                                            icon = R.drawable.play_skip_forward,
                                            text = stringResource(R.string.set_lyrics_start_offset),
                                            secondaryText = lyrics?.startTime
                                                ?.takeIf { it != 0L }
                                                ?.let { formatOffsetLabel(-it) }
                                                ?: stringResource(R.string.set_lyrics_start_offset_description),
                                            onClick = {
                                                menuState.hide()
                                                adjustingOffset = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.ellipsis_horizontal),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private const val MAX_LYRICS_OFFSET_MS = 20_000L
private const val OFFSET_STEP_MS = 100L

private fun formatOffsetLabel(offsetMs: Long): String =
    if (offsetMs == 0L) "0.0 s"
    else String.format(Locale.ROOT, "%+.1f s", offsetMs / 1000f)

@Composable
private fun OffsetRimDial(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onTick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, _, _, thumbnailShape) = LocalAppearance.current
    var rawOffset by remember { mutableFloatStateOf(offsetMs.toFloat()) }
    var lastSnapped by remember { mutableLongStateOf(offsetMs) }
    val currentOnChange by rememberUpdatedState(onOffsetChange)

    LaunchedEffect(offsetMs) {
        if (kotlin.math.abs(rawOffset - offsetMs) >= OFFSET_STEP_MS) {
            rawOffset = offsetMs.toFloat()
            lastSnapped = offsetMs
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(thumbnailShape)
            .background(colorPalette.background0)
            .border(1.dp, colorPalette.background2, thumbnailShape)
            .pointerInput(Unit) {
                val stepPx = 10.dp.toPx()
                val max = MAX_LYRICS_OFFSET_MS.toFloat()
                detectHorizontalDragGestures(
                    onDragEnd = { rawOffset = lastSnapped.toFloat() }
                ) { _, dragAmount ->
                    rawOffset = (rawOffset - (dragAmount / stepPx) * OFFSET_STEP_MS).coerceIn(-max, max)
                    val snapped = (rawOffset / OFFSET_STEP_MS).roundToLong() * OFFSET_STEP_MS
                    if (snapped != lastSnapped) {
                        lastSnapped = snapped
                        onTick()
                        currentOnChange(snapped)
                    }
                }
            }
    ) {
        val stepPx = 10.dp.toPx()
        val centerX = size.width / 2f
        val centerTick = rawOffset / OFFSET_STEP_MS
        val halfVisible = (centerX / stepPx).toInt() + 2
        val maxTick = (MAX_LYRICS_OFFSET_MS / OFFSET_STEP_MS).toInt()

        val startTick = (centerTick.roundToInt() - halfVisible).coerceAtLeast(-maxTick)
        val endTick = (centerTick.roundToInt() + halfVisible).coerceAtMost(maxTick)

        for (tick in startTick..endTick) {
            val x = centerX + (tick - centerTick) * stepPx
            val dist = (kotlin.math.abs(x - centerX) / centerX).coerceIn(0f, 1f)
            val (height, stroke, color) = when {
                tick % 10 == 0 -> Triple(26.dp.toPx(), 2.dp.toPx(), colorPalette.text)
                tick % 5 == 0 -> Triple(18.dp.toPx(), 1.5.dp.toPx(), colorPalette.textSecondary)
                else -> Triple(10.dp.toPx(), 1.dp.toPx(), colorPalette.textDisabled)
            }
            val topY = (size.height - height) / 2f
            drawLine(
                color = color.copy(alpha = (1f - dist * dist).coerceIn(0f, 1f)),
                start = Offset(x, topY),
                end = Offset(x, topY + height),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        val needleHeight = 38.dp.toPx()
        val needleTop = (size.height - needleHeight) / 2f
        drawLine(
            color = colorPalette.accent,
            start = Offset(centerX, needleTop),
            end = Offset(centerX, needleTop + needleHeight),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun LyricsOffsetDialog(
    initialOffsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    modifier: Modifier = Modifier
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 20.dp,
    modifier = modifier
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val context = LocalContext.current
    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    val onTick = remember(vibrator) {
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
        } else null
        {
            if (AppearancePreferences.hapticFeedback && vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && effect != null) vibrator.vibrate(effect)
                else @Suppress("DEPRECATION") vibrator.vibrate(12L)
            }
        }
    }
    var offsetMs by remember { mutableLongStateOf(initialOffsetMs) }

    @Composable
    fun NudgeButton(label: String, deltaMs: Long) = BasicText(
        text = label,
        style = typography.xs.semiBold,
        modifier = Modifier
            .clip(thumbnailShape)
            .background(colorPalette.background2)
            .clickable {
                val next = (offsetMs + deltaMs).coerceIn(-MAX_LYRICS_OFFSET_MS, MAX_LYRICS_OFFSET_MS)
                if (next != offsetMs) {
                    offsetMs = next
                    onTick()
                    onOffsetChange(next)
                }
            }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )

    BasicText(
        text = stringResource(R.string.set_lyrics_start_offset),
        style = typography.m.semiBold
    )
    Spacer(modifier = Modifier.height(12.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NudgeButton("-0.1s", -OFFSET_STEP_MS)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(
                text = formatOffsetLabel(offsetMs),
                style = typography.l.semiBold.copy(fontFeatureSettings = "tnum")
            )
            BasicText(
                text = when {
                    offsetMs > 0L -> "Earlier"
                    offsetMs < 0L -> "Later"
                    else -> "Default"
                },
                style = typography.xxs.medium.color(colorPalette.textSecondary)
            )
        }
        NudgeButton("+0.1s", OFFSET_STEP_MS)
    }

    Spacer(modifier = Modifier.height(16.dp))

    OffsetRimDial(
        offsetMs = offsetMs,
        onOffsetChange = {
            offsetMs = it
            onOffsetChange(it)
        },
        onTick = onTick
    )

    Spacer(modifier = Modifier.height(16.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        modifier = Modifier.fillMaxWidth()
    ) {
        DialogTextButton(
            text = stringResource(R.string.reset),
            onClick = {
                offsetMs = 0L
                onOffsetChange(0L)
                onSave(0L)
            }
        )
        DialogTextButton(
            text = stringResource(R.string.done),
            primary = true,
            onClick = { onSave(offsetMs) }
        )
    }
}

private const val MANUAL_SYNC_TAG = "[re:exmusic-picked]"

@Composable
fun PickLyricsDialog(
    query: String,
    setQuery: (String) -> Unit,
    defaultQuery: String,
    artist: String,
    durationSeconds: Long,
    videoId: String?,
    initialTab: LyricsMode,
    onDismiss: () -> Unit,
    onSelectWordSync: (String) -> Unit,
    onSelectSync: (Track) -> Unit,
    onSelectUnsync: (Track) -> Unit,
    modifier: Modifier = Modifier
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 0.dp,
    modifier = modifier
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val haptic = rememberHapticFeedback()

    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var wordSyncedMatches by remember { mutableStateOf<List<LyricsPlus.WordSyncMatch>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var clearNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, selectedTab) {
        if (query.isBlank()) {
            tracks = emptyList()
            wordSyncedMatches = emptyList()
            loading = false
            error = false
            return@LaunchedEffect
        }

        loading = true
        error = false
        tracks = emptyList()
        wordSyncedMatches = emptyList()

        delay(if (query == defaultQuery) 150.milliseconds else 450.milliseconds)

        when (selectedTab) {
            LyricsMode.WORD_SYNC -> {
                val useMetadata = query.trim().equals(defaultQuery.trim(), ignoreCase = true)
                val matches = LyricsPlus.fetchAllLyrics(
                    title = query.trim(),
                    artist = if (useMetadata) artist else "",
                    durationSeconds = if (useMetadata) durationSeconds else 0L,
                    videoId = if (useMetadata) videoId else null
                )
                wordSyncedMatches = matches
                loading = false
                error = matches.isEmpty()
            }

            LyricsMode.LINE_SYNC,
            LyricsMode.UNSYNC -> {
                val isSyncedTab = selectedTab == LyricsMode.LINE_SYNC
                LrcLib.lyrics(
                    query = query.trim(),
                    synced = isSyncedTab
                )?.onSuccess { newTracks ->
                    tracks = newTracks.filter {
                        if (isSyncedTab) !it.syncedLyrics.isNullOrBlank()
                        else !it.plainLyrics.isNullOrBlank()
                    }
                    loading = false
                    error = false
                }?.onFailure {
                    loading = false
                    error = true
                    it.printStackTrace()
                } ?: run { loading = false }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            key(clearNonce) {
                TextField(
                    initialText = query,
                    onValueChange = setQuery,
                    hintText = "Search song or artist",
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine
                )
            }
        }
        if (query.isNotEmpty()) Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(20.dp)
                .clip(thumbnailShape)
                .clickable {
                    haptic.performTickHaptic()
                    setQuery("")
                    clearNonce++
                }
        ) {
            Image(
                painter = painterResource(R.drawable.close),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                modifier = Modifier.size(13.dp)
            )
        }
    }
    Spacer(modifier = Modifier.height(12.dp))

    val tabs = listOf(
        LyricsMode.WORD_SYNC to "Word-sync",
        LyricsMode.LINE_SYNC to "Sync",
        LyricsMode.UNSYNC to "Unsync"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        tabs.forEach { (tab, label) ->
            val selected = selectedTab == tab
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(thumbnailShape)
                    .background(
                        if (selected) colorPalette.accent else colorPalette.background0,
                        thumbnailShape
                    )
                    .clickable {
                        haptic.performTickHaptic()
                        selectedTab = tab
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp)
            ) {
                BasicText(
                    text = label,
                    style = typography.xxs.medium.center.copy(
                        color = if (selected) colorPalette.onAccent else colorPalette.textSecondary
                    ),
                    maxLines = 1
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp, max = 300.dp)
    ) {
        val isEmpty = if (selectedTab == LyricsMode.WORD_SYNC) wordSyncedMatches.isEmpty() else tracks.isEmpty()
        when {
            loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center)
            )

            error || isEmpty -> BasicText(
                text = stringResource(R.string.no_lyrics_found),
                style = typography.xs.semiBold.center.secondary,
                modifier = Modifier
                    .padding(all = 24.dp)
                    .align(Alignment.Center)
            )

            selectedTab == LyricsMode.WORD_SYNC -> LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(wordSyncedMatches) { match ->
                    val preview = remember(match.lyrics) {
                        SynchronizedLyricsParser.extractPlainText(match.lyrics)
                            ?.lineSequence()
                            ?.firstOrNull { it.isNotBlank() }
                            .orEmpty()
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performConfirmHaptic()
                                onSelectWordSync(match.lyrics)
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        BasicText(
                            text = if (match.isWordSynced) "${match.source} • Word-sync" else match.source,
                            style = typography.xs.medium
                        )
                        if (preview.isNotBlank()) BasicText(
                            text = preview,
                            style = typography.xxs.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(tracks) { track ->
                    val durationLabel = track.duration.seconds.toComponents { minutes, seconds, _ ->
                        "$minutes:${seconds.toString().padStart(2, '0')}"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performConfirmHaptic()
                                if (selectedTab == LyricsMode.LINE_SYNC) {
                                    onSelectSync(track)
                                } else {
                                    onSelectUnsync(track)
                                }
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        BasicText(
                            text = track.trackName,
                            style = typography.xs.medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            text = "${track.artistName} • $durationLabel",
                            style = typography.xxs.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        DialogTextButton(
            text = stringResource(R.string.cancel),
            onClick = {
                haptic.performTickHaptic()
                onDismiss()
            }
        )
    }
}
