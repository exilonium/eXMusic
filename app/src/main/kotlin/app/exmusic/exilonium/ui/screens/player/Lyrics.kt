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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import app.exmusic.exilonium.ui.components.themed.ValueSelectorDialogBody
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
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val UPDATE_DELAY = 50L
private const val MAX_UPDATE_DELAY = 500L

// How long after a manual scroll settles the lyrics stay where they were put before re-centering
private val AUTO_SCROLL_RESUME_DELAY = 2.5.seconds

// How much a synchronized lyrics line shrinks while it is being pressed, so a tap is visible
private const val PRESSED_LINE_SCALE = 0.94f

private val WIPE_FEATHER = 30.dp

private data class WordCharRange(
    val word: LyricWord,
    val startOffset: Int,
    val endOffset: Int
)

private fun TextLayoutResult.xOn(offset: Int, visualLine: Int): Float {
    val lineStart = getLineStart(visualLine)
    val lineEndVisible = getLineEnd(visualLine, visibleEnd = true)
    val lineLeft = getLineLeft(visualLine)
    val lineRight = getLineRight(visualLine)
    val safeOffset = lineStart.coerceIn(0, (layoutInput.text.length - 1).coerceAtLeast(0))
    val rtl = getParagraphDirection(safeOffset) == ResolvedTextDirection.Rtl

    return when {
        offset <= lineStart -> if (rtl) lineRight else lineLeft
        offset >= lineEndVisible -> if (rtl) lineLeft else lineRight
        else -> getHorizontalPosition(offset, true)
    }
}

private fun revealedChars(wordRanges: List<WordCharRange>, currentPos: Long): Float {
    val activeIndex = wordRanges.indexOfLast { currentPos >= it.word.startMs }
    if (activeIndex == -1) return 0f
    val active = wordRanges[activeIndex]
    if (currentPos >= active.word.endMs) return active.endOffset.toFloat()

    val trimmedLen = active.word.text.trimEnd().length.coerceAtLeast(1)
    val glyphEnd = (active.startOffset + trimmedLen).coerceAtMost(active.endOffset)
    val duration = (active.word.endMs - active.word.startMs).coerceAtLeast(1L)
    val progress = ((currentPos - active.word.startMs).toFloat() / duration).coerceIn(0f, 1f)
    return active.startOffset + (glyphEnd - active.startOffset) * progress
}

private fun ContentDrawScope.sweepVisualLine(
    layout: TextLayoutResult,
    visualLine: Int,
    revealedChars: Float,
    rtl: Boolean,
    maxFeatherPx: Float
) {
    val lineStart = layout.getLineStart(visualLine)
    val lineLeft = layout.getLineLeft(visualLine)
    val lineRight = layout.getLineRight(visualLine)
    val textLen = layout.layoutInput.text.length
    val cut = revealedChars < layout.getLineEnd(visualLine, visibleEnd = false)
    val charPos = if (cut) {
        val base = revealedChars.toInt().coerceIn(lineStart, textLen)
        val frac = (revealedChars - base).coerceIn(0f, 1f)
        val x0 = layout.xOn(base, visualLine)
        val x1 = layout.xOn((base + 1).coerceAtMost(textLen), visualLine)
        (x0 + (x1 - x0) * frac).coerceIn(lineLeft, lineRight)
    } else {
        if (rtl) lineLeft else lineRight
    }

    val featherPx = if (cut) {
        minOf(maxFeatherPx, if (rtl) lineRight - charPos else charPos - lineLeft)
    } else 0f
    val lead = if (rtl) {
        (charPos - featherPx).coerceAtLeast(lineLeft)
    } else {
        (charPos + featherPx).coerceAtMost(lineRight)
    }
    val (clipLeft, clipRight) = if (rtl) lead to lineRight else lineLeft to lead
    if (clipLeft >= clipRight) return

    val top = layout.getLineTop(visualLine)
    val bottom = layout.getLineBottom(visualLine)
    clipRect(clipLeft, top, clipRight, bottom) {
        this@sweepVisualLine.drawContent()
    }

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

private fun ContentDrawScope.sweepTo(layout: TextLayoutResult, revealedChars: Float) {
    if (revealedChars <= 0f) return
    if (revealedChars >= layout.layoutInput.text.length) {
        drawContent()
        return
    }

    val safeOffset = layout.getLineStart(0).coerceIn(0, (layout.layoutInput.text.length - 1).coerceAtLeast(0))
    val rtl = layout.getParagraphDirection(safeOffset) == ResolvedTextDirection.Rtl
    val maxFeatherPx = WIPE_FEATHER.toPx()

    for (visualLine in 0 until layout.lineCount) {
        if (revealedChars <= layout.getLineStart(visualLine)) break
        sweepVisualLine(layout, visualLine, revealedChars, rtl, maxFeatherPx)
    }
}

private fun ContentDrawScope.drawPerWordWipe(
    layout: TextLayoutResult,
    wordRanges: List<WordCharRange>,
    currentPos: Long
) {
    for (range in wordRanges) {
        if (currentPos < range.word.startMs) continue
        val startLine = layout.getLineForOffset(range.startOffset)
        val endLine = layout.getLineForOffset((range.endOffset - 1).coerceAtLeast(range.startOffset))
        val duration = (range.word.endMs - range.word.startMs).coerceAtLeast(1L)
        val progress = ((currentPos - range.word.startMs).toFloat() / duration).coerceIn(0f, 1f)
        val trimmedLen = range.word.text.trimEnd().length.coerceAtLeast(1)
        val glyphEnd = (range.startOffset + trimmedLen).coerceAtMost(layout.layoutInput.text.length)

        for (l in startLine..endLine) {
            val startX = if (l == startLine) layout.xOn(range.startOffset, l) else layout.getLineLeft(l)
            val endX = if (l == endLine) layout.xOn(glyphEnd, l) else layout.getLineRight(l)
            val wipeX = if (currentPos < range.word.endMs && l == endLine) {
                startX + (endX - startX) * progress
            } else endX
            val clipLeft = minOf(startX, wipeX)
            val clipRight = maxOf(startX, wipeX)
            if (clipRight > clipLeft) {
                clipRect(clipLeft, layout.getLineTop(l), clipRight, layout.getLineBottom(l)) {
                    this@drawPerWordWipe.drawContent()
                }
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
    playbackSpeed: Float = 1f,
    contentAlignment: Alignment = Alignment.Center
) {
    val currentPositionProvider by rememberUpdatedState(positionProvider)
    val currentPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    var position by remember(sentence) { mutableLongStateOf(positionProvider()) }

    LaunchedEffect(isPlaying, sentence) {
        if (!isPlaying) {
            position = currentPositionProvider()
            return@LaunchedEffect
        }

        var lastFrameMs = SystemClock.elapsedRealtime()
        var currentPos = currentPositionProvider().toDouble()
        position = currentPos.toLong()

        while (true) {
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

    val wordRanges = remember(sentence) {
        val ranges = mutableListOf<WordCharRange>()
        var searchIdx = 0
        for (word in sentence.words) {
            if (word.text.isEmpty()) continue
            var start = sentence.text.indexOf(word.text, searchIdx)
            if (start == -1) {
                start = sentence.text.indexOf(word.text)
            }
            if (start != -1) {
                val end = (start + word.text.length).coerceAtMost(sentence.text.length)
                ranges.add(WordCharRange(word, start, end))
                searchIdx = end
            }
        }
        ranges
    }

    if (wordRanges.isEmpty()) {
        BasicText(
            text = sentence.text,
            style = textStyle.color(Color.White),
            modifier = modifier
        )
        return
    }

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val minStartMs = remember(wordRanges) { wordRanges.minOf { it.word.startMs } }
    val maxEndMs = remember(wordRanges) { wordRanges.maxOf { it.word.endMs } }
    val isMonotonic = remember(wordRanges) {
        wordRanges.zipWithNext().all { (a, b) -> a.word.startMs <= b.word.startMs }
    }

    Box(
        modifier = modifier,
        contentAlignment = contentAlignment
    ) {
        BasicText(
            text = sentence.text,
            style = textStyle.color(Color.White.copy(alpha = 0.35f)),
            onTextLayout = { textLayoutResult = it }
        )

        BasicText(
            text = sentence.text,
            style = textStyle.color(Color.White),
            modifier = Modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    val layout = textLayoutResult
                    val currentPos = if (isPlaying) position else positionProvider()
                    if (layout == null || currentPos < minStartMs) return@drawWithContent
                    if (currentPos >= maxEndMs) {
                        drawContent()
                        return@drawWithContent
                    }
                    if (isMonotonic) {
                        sweepTo(layout, revealedChars(wordRanges, currentPos))
                    } else {
                        drawPerWordWipe(layout, wordRanges, currentPos)
                    }
                }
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
    onShowControls: (() -> Unit)? = null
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
                            !isWordSynced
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

                        val youLySynced = if (!isWordSynced && isWordSyncedEnabled) {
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

    if (picking && shouldShowSynchronizedLyrics) {
        var query by rememberSaveable {
            mutableStateOf(
                currentMediaMetadataProvider().title?.toString().orEmpty().let {
                    if (mediaId.startsWith(LOCAL_KEY_PREFIX)) it
                        .substringBeforeLast('.')
                        .trim()
                    else it
                }
            )
        }

        LrcLibSearchDialog(
            query = query,
            setQuery = { query = it },
            onDismiss = { picking = false },
            onPick = {
                runCatching {
                    transaction {
                        Database.upsert(
                            Lyrics(
                                songId = mediaId,
                                fixed = lyrics?.fixed,
                                synced = it.syncedLyrics
                            )
                        )
                    }
                }.let { }
            }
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

                LaunchedEffect(dragged) {
                    if (fullScreen && dragged) onShowControls?.invoke()
                }

                LaunchedEffect(isPlaying) {
                    if (isPlaying && !isManualScrolling) {
                        autoScroll = true
                    }
                }

                LaunchedEffect(isManualScrolling, isPlaying) {
                    if (isManualScrolling) {
                        autoScroll = false
                    } else if (!autoScroll && isPlaying) {
                        delay(AUTO_SCROLL_RESUME_DELAY)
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

                LaunchedEffect(
                    synchronizedLyrics,
                    synchronizedLyrics?.index,
                    density,
                    animatedHeight,
                    seekTrigger,
                    autoScroll,
                    isManualScrolling
                ) {
                    if (!autoScroll || isManualScrolling) return@LaunchedEffect
                    val currentSynchronizedLyrics = synchronizedLyrics ?: return@LaunchedEffect
                    val centerOffset = with(density) {
                        if (fullScreen) (-animatedHeight * 0.18f).roundToPx()
                        else (-animatedHeight / 3).roundToPx()
                    }

                    scrollInCode = true
                    try {
                        lazyListState.animateScrollToItem(
                            index = (currentSynchronizedLyrics.index + 1)
                                .coerceIn(0, currentSynchronizedLyrics.sentences.size),
                            scrollOffset = centerOffset
                        )
                    } finally {
                        scrollInCode = false
                    }
                }

                val lyricStyle = if (fullScreen) typography.xxl.bold.copy(
                    fontSize = 32.sp,
                    lineHeight = 40.sp,
                    textAlign = TextAlign.Start
                ) else typography.xs.center.medium

                if (synchronizedLyrics != null) LazyColumn(
                    state = lazyListState,
                    horizontalAlignment = if (fullScreen) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .verticalFadingEdge()
                        .fillMaxWidth()
                ) {
                    item(key = "header", contentType = 0) {
                        Spacer(
                            modifier = Modifier.height(
                                if (fullScreen) maxHeight * 0.2f else maxHeight * 0.35f
                            )
                        )
                    }
                    itemsIndexed(
                        items = synchronizedLyrics.sentences
                    ) { index, sentence ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val isCurrentLine = index == synchronizedLyrics.index

                        val color by animateColorAsState(
                            when {
                                pressed || isCurrentLine -> Color.White
                                fullScreen -> Color.White.copy(alpha = 0.35f)
                                else -> colorPalette.textDisabled
                            }
                        )
                        val scale by animateFloatAsState(
                            targetValue = when {
                                pressed -> PRESSED_LINE_SCALE
                                fullScreen && !isCurrentLine -> 0.98f
                                else -> 1f
                            },
                            label = ""
                        )
                        val blurRadius by animateDpAsState(
                            targetValue = if (!fullScreen || isCurrentLine || dragged) 0.dp
                            else (kotlin.math.abs(index - synchronizedLyrics.index) * 0.75f)
                                .coerceAtMost(2.5f).dp,
                            label = ""
                        )

                        val lineModifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (fullScreen) 24.dp else 48.dp)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(),
                                enabled = binder?.player != null
                            ) {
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
                                if (fullScreen) transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)
                            .padding(vertical = if (fullScreen) 12.dp else 4.dp)

                        if (sentence.text.isBlank()) Box(
                            modifier = lineModifier,
                            contentAlignment = if (fullScreen) Alignment.CenterStart else Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(
                                    if (fullScreen) R.drawable.ellipsis_horizontal
                                    else R.drawable.musical_notes
                                ),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(color),
                                modifier = if (fullScreen) Modifier.size(28.dp)
                                else Modifier.height(typography.xs.fontSize.dp)
                            )
                        } else if (isCurrentLine && sentence.isWordSynced && isWordSyncedEnabled) WordSyncedLyricLine(
                            sentence = sentence,
                            positionProvider = synchronizedLyrics.positionProvider,
                            isPlaying = isPlaying,
                            textStyle = lyricStyle,
                            modifier = lineModifier,
                            playbackSpeed = binder?.player?.playbackParameters?.speed ?: 1f,
                            contentAlignment = if (fullScreen) Alignment.CenterStart else Alignment.Center
                        ) else BasicText(
                            text = sentence.text,
                            style = lyricStyle.color(color),
                            modifier = lineModifier
                        )
                    }
                    item(key = "footer", contentType = 0) {
                        Spacer(
                            modifier = Modifier.height(
                                if (fullScreen) maxHeight * 0.65f else maxHeight * 0.55f
                            )
                        )
                    }
                }
            } else BasicText(
                text = lyrics?.fixed.orEmpty(),
                style = if (fullScreen) typography.l.bold.color(Color.White.copy(alpha = 0.9f))
                else typography.xs.center.medium.color(colorPalette.onOverlay),
                modifier = Modifier
                    .verticalFadingEdge()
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
                        onClick = onClose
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

                                    if (shouldShowSynchronizedLyrics) {
                                        MenuEntry(
                                            icon = R.drawable.download,
                                            text = stringResource(R.string.pick_from_lrclib),
                                            onClick = {
                                                menuState.hide()
                                                picking = true
                                            }
                                        )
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

@Composable
fun LrcLibSearchDialog(
    query: String,
    setQuery: (String) -> Unit,
    onDismiss: () -> Unit,
    onPick: (Track) -> Unit,
    modifier: Modifier = Modifier
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 0.dp,
    modifier = modifier
) {
    val (_, typography) = LocalAppearance.current

    val tracks = remember { mutableStateListOf<Track>() }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        loading = true
        error = false

        delay(1000.milliseconds)

        LrcLib.lyrics(
            query = query,
            synced = true
        )?.onSuccess { newTracks ->
            tracks.clear()
            tracks.addAll(newTracks.filter { !it.syncedLyrics.isNullOrBlank() })
            loading = false
            error = false
        }?.onFailure {
            loading = false
            error = true
            it.printStackTrace()
        } ?: run { loading = false }
    }

    TextField(
        initialText = query,
        onValueChange = setQuery,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        lineLimits = TextFieldLineLimits.SingleLine
    )
    Spacer(modifier = Modifier.height(8.dp))

    when {
        loading -> CircularProgressIndicator(
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        error || tracks.isEmpty() -> BasicText(
            text = stringResource(R.string.no_lyrics_found),
            style = typography.s.semiBold.center,
            modifier = Modifier
                .padding(all = 24.dp)
                .align(Alignment.CenterHorizontally)
        )

        else -> ValueSelectorDialogBody(
            onDismiss = onDismiss,
            title = stringResource(R.string.choose_lyric_track),
            selectedValue = null,
            values = tracks.toImmutableList(),
            onValueSelect = {
                transaction {
                    onPick(it)
                    onDismiss()
                }
            },
            valueText = {
                "${it.artistName} - ${it.trackName} (${
                    it.duration.seconds.toComponents { minutes, seconds, _ ->
                        "$minutes:${seconds.toString().padStart(2, '0')}"
                    }
                })"
            }
        )
    }
}
