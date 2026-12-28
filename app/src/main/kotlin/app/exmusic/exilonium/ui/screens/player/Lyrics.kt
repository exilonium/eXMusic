package app.exmusic.exilonium.ui.screens.player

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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.onOverlay
import app.exmusic.core.ui.onOverlayShimmer
import app.exmusic.core.ui.overlay
import app.exmusic.core.ui.surface
import app.exmusic.core.ui.utils.dp
import app.exmusic.core.ui.utils.isAtLeastAndroid12
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Lyrics
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.service.LOCAL_KEY_PREFIX
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.ui.components.LocalMenuState
import app.exmusic.exilonium.ui.components.themed.Menu
import app.exmusic.exilonium.ui.components.themed.MenuActionCard
import app.exmusic.exilonium.ui.components.themed.MenuGroupedItem
import app.exmusic.exilonium.ui.components.themed.MenuGroupedList
import app.exmusic.exilonium.ui.components.themed.TextFieldDialog
import app.exmusic.exilonium.ui.components.themed.TextPlaceholder
import app.exmusic.exilonium.ui.modifiers.verticalFadingEdge
import app.exmusic.exilonium.utils.DisposableListener
import app.exmusic.exilonium.utils.LyricsRepository
import app.exmusic.exilonium.utils.LyricsSource
import app.exmusic.exilonium.utils.LyricsVideoSync
import app.exmusic.exilonium.utils.SynchronizedLyrics
import app.exmusic.exilonium.utils.SynchronizedLyricsParser
import app.exmusic.exilonium.utils.SynchronizedLyricsState
import app.exmusic.exilonium.utils.bold
import app.exmusic.exilonium.utils.center
import app.exmusic.exilonium.utils.color
import app.exmusic.exilonium.utils.isInPip
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.performToggleHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.secondary
import com.valentinilk.shimmer.shimmer
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

private const val UPDATE_DELAY = 50L
private const val MAX_UPDATE_DELAY = 500L

private const val SNAP_BACK_NEAR_MS = 600L
private const val SNAP_BACK_FAR_MS = 5_000L

// How much a synchronized lyrics line shrinks while it is being pressed, so a tap is visible
private const val PRESSED_LINE_SCALE = 0.94f

enum class LyricsMode {
    WORD_SYNC,
    LINE_SYNC,
    UNSYNC
}

@OptIn(ExperimentalFoundationApi::class)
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
    val menuState = LocalMenuState.current
    val binder = LocalPlayerServiceBinder.current
    val density = LocalDensity.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val pip = isInPip()

    var isPlaying by remember(binder?.player) { mutableStateOf(binder?.player?.isPlaying == true) }
    binder?.player.DisposableListener {
        object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
    }

    var lyrics by remember { mutableStateOf<Lyrics?>(null) }

    val showSynchronizedLyrics = remember(shouldShowSynchronizedLyrics, lyrics) {
        shouldShowSynchronizedLyrics && (lyrics == null || !lyrics?.synced.isNullOrBlank())
    }

    var editing by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var picking by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var adjustingOffset by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    var switchingProvider by remember(mediaId) { mutableStateOf(false) }
    var configuringSources by remember(mediaId) { mutableStateOf(false) }
    var error by remember(mediaId, shouldShowSynchronizedLyrics) { mutableStateOf(false) }
    val providerStates by remember(mediaId) {
        LyricsRepository.providerStatesFlow(mediaId)
    }.collectAsState()
    var currentSource by remember(mediaId) {
        mutableStateOf(LyricsRepository.currentSource(mediaId))
    }
    val scope = rememberCoroutineScope()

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

    LaunchedEffect(mediaId, shouldShowSynchronizedLyrics, isWordSyncedEnabled, lifecycleOwner) {
        runCatching {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                withContext(Dispatchers.IO) {
                    Database
                        .lyrics(mediaId)
                        .distinctUntilChanged()
                        .cancellable()
                        .collect { currentLyrics ->
                            val hasSynced = !currentLyrics?.synced.isNullOrBlank()
                            val hasFixed = !currentLyrics?.fixed.isNullOrBlank()
                            val isWordSynced = hasSynced &&
                                SynchronizedLyricsParser.hasWordSync(currentLyrics.synced)
                            val isManuallyPickedSynced =
                                currentLyrics?.synced?.startsWith(MANUAL_SYNC_TAG) == true

                            if (currentLyrics != null) {
                                withContext(Dispatchers.Main) {
                                    lyrics = currentLyrics
                                    currentSource = LyricsRepository.currentSource(mediaId)
                                    error = !hasFixed && (!shouldShowSynchronizedLyrics || !hasSynced)
                                }
                            }

                            val missingLyrics = !hasFixed || !hasSynced
                            val missingWordSync = shouldShowSynchronizedLyrics &&
                                isWordSyncedEnabled &&
                                !isWordSynced &&
                                !isManuallyPickedSynced
                            val isManualSource = currentLyrics != null &&
                                LyricsRepository.hasManualSource(mediaId)
                            val needsFetch = !isManualSource && (
                                (!shouldUpdateLyrics && currentLyrics == null) ||
                                    (shouldUpdateLyrics && (missingLyrics || missingWordSync))
                                )

                            if (!needsFetch) return@collect

                            val updated = fetchLyricsUpdate(
                                mediaId = mediaId,
                                currentLyrics = currentLyrics,
                                isWordSynced = isWordSynced,
                                isManuallyPickedSynced = isManuallyPickedSynced,
                                isWordSyncedEnabled = isWordSyncedEnabled,
                                mediaMetadataProvider = currentMediaMetadataProvider,
                                durationProvider = currentDurationProvider
                            )

                            withContext(Dispatchers.Main) {
                                lyrics = updated
                                currentSource = LyricsRepository.currentSource(mediaId)
                                error = updated.fixed.isNullOrBlank() &&
                                    (!shouldShowSynchronizedLyrics || updated.synced.isNullOrBlank())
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
            }
        }.exceptionOrNull()?.let {
            if (it is CancellationException) throw it
            else it.printStackTrace()
        }
    }

    if (editing) TextFieldDialog(
        hintText = stringResource(R.string.enter_lyrics),
        initialTextInput = (if (shouldShowSynchronizedLyrics) {
            lyrics?.synced?.let { SynchronizedLyricsParser.toLrcString(it).removePrefix(MANUAL_SYNC_TAG).trimStart() }
        } else lyrics?.fixed).orEmpty(),
        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 10),
        isTextInputValid = { true },
        onDismiss = { editing = false },
        onAccept = {
            transaction {
                runCatching {
                    currentEnsureSongInserted()

                    val savedSynced = if (
                        it.isBlank() ||
                        SynchronizedLyricsParser.hasWordSync(it) ||
                        it.startsWith(MANUAL_SYNC_TAG)
                    ) it else "$MANUAL_SYNC_TAG\n$it"

                    Database.upsert(
                        if (shouldShowSynchronizedLyrics) Lyrics(
                            songId = mediaId,
                            fixed = lyrics?.fixed,
                            synced = savedSynced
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

    if (switchingProvider) {
        LyricsProviderDialog(
            currentSource = currentSource,
            states = providerStates.toImmutableMap(),
            onDismiss = { switchingProvider = false },
            onSelect = { source ->
                scope.launch {
                    val metadata = currentMediaMetadataProvider()
                    val durationMs = currentDurationProvider()
                    val title = metadata.title?.toString().orEmpty().let {
                        if (mediaId.startsWith(LOCAL_KEY_PREFIX)) it.substringBeforeLast('.').trim() else it
                    }
                    val result = LyricsRepository.fetchFromSource(
                        mediaId = mediaId,
                        source = source,
                        videoId = mediaId.takeUnless { it.startsWith(LOCAL_KEY_PREFIX) },
                        title = title,
                        artist = metadata.artist?.toString().orEmpty(),
                        album = metadata.albumTitle?.toString(),
                        durationMs = if (durationMs != C.TIME_UNSET) durationMs else 0L
                    ) ?: return@launch

                    currentSource = source
                    val updated = Lyrics(
                        songId = mediaId,
                        fixed = result.fixed ?: lyrics?.fixed.orEmpty(),
                        synced = result.synced ?: lyrics?.synced.orEmpty(),
                        startTime = lyrics?.startTime
                    )
                    lyrics = updated
                    if (source == LyricsSource.YOUTUBE_MUSIC) {
                        setShouldShowSynchronizedLyrics(false)
                    } else if (!result.synced.isNullOrBlank()) {
                        setShouldShowSynchronizedLyrics(true)
                    }
                    transaction {
                        runCatching {
                            currentEnsureSongInserted()
                            Database.upsert(updated)
                        }.let { }
                    }
                }
            }
        )
    }

    if (configuringSources) {
        LyricsSourcesDialog(
            onDismiss = { configuringSources = false },
            onSave = {
                if (lyrics != null) {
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
            }
        )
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
            onSelectSync = { rawSynced ->
                val taggedSynced = if (
                    SynchronizedLyricsParser.hasWordSync(rawSynced) ||
                    rawSynced.startsWith(MANUAL_SYNC_TAG)
                ) rawSynced else "$MANUAL_SYNC_TAG\n$rawSynced"
                savePickedLyrics(synced = taggedSynced, showSynced = true)
            },
            onSelectUnsync = { savePickedLyrics(fixed = it, showSynced = false) }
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

        val lyricsState = rememberSaveable(text) {
            text?.takeIf { it.isNotBlank() }?.let {
                SynchronizedLyricsParser.parse(it)
            } ?: SynchronizedLyricsState(sentences = null, offset = 0L)
        }

        var videoMap by remember(mediaId) { mutableStateOf<LyricsVideoSync.VideoMap?>(null) }

        LaunchedEffect(mediaId, showSynchronizedLyrics, lyricsState, lyrics?.startTime, lifecycleOwner) {
            val rawSynced = lyrics?.synced
            val sentences = lyricsState.sentences
            if (
                !showSynchronizedLyrics ||
                mediaId.startsWith(LOCAL_KEY_PREFIX) ||
                lyrics?.startTime != null ||
                sentences == null ||
                rawSynced.isNullOrBlank() ||
                rawSynced.startsWith(MANUAL_SYNC_TAG)
            ) {
                videoMap = null
                return@LaunchedEffect
            }
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                videoMap = LyricsVideoSync.alignVideoMap(mediaId, sentences, rawSynced.hashCode())
            }
        }

        val activeVideoMap = if (lyrics?.startTime == null) videoMap else null
        val synchronizedLyrics = remember(lyricsState, activeVideoMap) {
            invalidLrc = lyricsState.sentences == null
            lyricsState.sentences?.let { raw ->
                val mapped = activeVideoMap?.remap(raw) ?: raw
                SynchronizedLyrics(mapped.toImmutableList()) {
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
            @OptIn(ExperimentalFoundationApi::class)
            val cacheWindow = remember { LazyLayoutCacheWindow(ahead = 150.dp, behind = 100.dp) }

            val lazyListState = rememberLazyListState()
            if (synchronized) {
                // Bumped whenever a line is tapped, so the scroll loop restarts and re-centers on
                // the line we just seeked to instead of waiting for the next poll
                var seekTrigger by remember { mutableIntStateOf(0) }

                var browsingByDrag by remember(synchronizedLyrics) { mutableStateOf(false) }
                val controlsOnScroll = rememberLyricsControlsOnScroll(
                    onReveal = onShowControls,
                    onHide = onHideControls
                )

                LaunchedEffect(lazyListState, synchronizedLyrics) {
                    lazyListState.interactionSource.interactions.collect { interaction ->
                        if (interaction is DragInteraction.Start) {
                            browsingByDrag = true
                        }
                    }
                }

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

                LaunchedEffect(browsingByDrag, activeOnScreen, lazyListState.isScrollInProgress, isPlaying) {
                    if (isPlaying && browsingByDrag && activeOnScreen && !lazyListState.isScrollInProgress) {
                        delay(SNAP_BACK_NEAR_MS)
                        browsingByDrag = false
                    }
                }

                LaunchedEffect(browsingByDrag, lazyListState.isScrollInProgress, isPlaying) {
                    if (isPlaying && browsingByDrag && !lazyListState.isScrollInProgress) {
                        delay(SNAP_BACK_FAR_MS)
                        browsingByDrag = false
                    }
                }

                val hasWordSync = remember(synchronizedLyrics, isWordSyncedEnabled) {
                    isWordSyncedEnabled && synchronizedLyrics?.sentences?.any { it.isWordSynced } == true
                }
                val wordSyncPositionProvider = rememberWordSyncPositionProvider(
                    key = synchronizedLyrics,
                    positionProvider = { synchronizedLyrics?.positionProvider?.invoke() ?: 0L },
                    isPlaying = isPlaying,
                    playbackSpeed = binder?.player?.playbackParameters?.speed ?: 1f,
                    active = hasWordSync
                )
                LaunchedEffect(synchronizedLyrics, lifecycleOwner) {
                    val currentSynchronizedLyrics = synchronizedLyrics ?: return@LaunchedEffect
                    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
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
                }

                var lastSyncedIndex by remember(synchronizedLyrics) { mutableIntStateOf(-1) }
                var lastSeekTrigger by remember(synchronizedLyrics) { mutableIntStateOf(0) }
                var wasBrowsing by remember(synchronizedLyrics) { mutableStateOf(false) }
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
                    browsingByDrag
                ) {
                    if (browsingByDrag) {
                        wasBrowsing = true
                        return@LaunchedEffect
                    }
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
                        wasBrowsing ||
                            lastSyncedIndex != currentSynchronizedLyrics.index ||
                            lastSeekTrigger != seekTrigger
                        )
                    lastSyncedIndex = currentSynchronizedLyrics.index
                    lastSeekTrigger = seekTrigger
                    wasBrowsing = false

                    val visible = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }

                    when {
                        !shouldAnimate -> lazyListState.scrollToItem(
                            index = targetIndex,
                            scrollOffset = centerOffset
                        )

                        visible != null && fullScreen -> {
                            val distance = visible.offset.toFloat()
                            val sentences = currentSynchronizedLyrics.sentences
                            val current = sentences.getOrNull(currentSynchronizedLyrics.index)
                            val next = sentences.getOrNull(currentSynchronizedLyrics.index + 1)
                            val gap = if (current != null && next != null) {
                                next.startMs - current.endMs
                            } else {
                                SCROLL_LEAD_MIN_MS
                            }
                            val span = gap.coerceIn(SCROLL_LEAD_MIN_MS, SCROLL_LEAD_MAX_MS).toInt()
                            scrollRun = LyricScrollRun(scrollRun.id + 1, distance, span)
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

                    // Keep active line anchored in normal mode when preceding sublyrics resize
                    if (!fullScreen) snapshotFlow {
                        if (lazyListState.isScrollInProgress) null
                        else lazyListState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.index == targetIndex }?.offset
                    }.distinctUntilChanged().collect { offset ->
                        val delta = offset?.plus(centerOffset) ?: 0
                        val canCompensate = (delta < 0 && lazyListState.canScrollBackward) ||
                            (delta > 0 && lazyListState.canScrollForward)
                        if (!browsingByDrag && canCompensate) {
                            lazyListState.scrollBy(delta.toFloat())
                        }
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
                val browsing = fullScreen && browsingByDrag
                val blurEnabled = fullScreen && isAtLeastAndroid12 && PlayerPreferences.lyricsBlur

                if (synchronizedLyrics != null) LazyColumn(
                    state = lazyListState,
                    cacheWindow = cacheWindow,
                    horizontalAlignment = if (fullScreen) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = if (fullScreen) Arrangement.Top else Arrangement.Center,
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

                        val lineAlphaState = if (fullScreen) {
                            animateFloatAsState(
                                targetValue = when {
                                    pressed || isCurrentLine -> 1f
                                    browsing -> BROWSING_ALPHA
                                    else -> LINE_FALLOFF_ALPHA[step]
                                },
                                animationSpec = tween(
                                    durationMillis = LYRIC_SETTLE_MS,
                                    easing = LYRIC_EASING
                                ),
                                label = ""
                            )
                        } else null
                        val split = remember(sentence) { sentence.splitBackgroundVocal() }
                        val leadSentence = split.lead
                        val backingSentence = split.background
                        val useWordSync = leadSentence.isWordSynced &&
                            isWordSyncedEnabled &&
                            (fullScreen || isCurrentLine)

                        val tailAlpha = if (fullScreen && leadSentence.isWordSynced && isWordSyncedEnabled) {
                            animateFloatAsState(
                                targetValue = if (isSung) 1f else UNSUNG_ALPHA,
                                label = ""
                            ).value
                        } else UNSUNG_ALPHA

                        val color = if (!useWordSync || sentence.text.isBlank()) {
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
                            ).value
                        } else Color.White
                        val scaleState = animateFloatAsState(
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
                        val blurRadius = if (blurEnabled) {
                            animateDpAsState(
                                targetValue = if (isCurrentLine || browsing) 0.dp
                                else LINE_FALLOFF_BLUR[step.coerceAtMost(LINE_FALLOFF_BLUR.lastIndex)],
                                animationSpec = tween(
                                    durationMillis = LYRIC_SETTLE_MS,
                                    easing = LYRIC_EASING
                                ),
                                label = ""
                            ).value
                        } else 0.dp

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
                            .graphicsLayer {
                                val currentScale = scaleState.value
                                scaleX = currentScale
                                scaleY = currentScale
                                if (fullScreen) {
                                    alpha = lineAlphaState?.value ?: 1f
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
                            .let {
                                if (blurRadius > 0.dp) it.blur(blurRadius, BlurredEdgeTreatment.Unbounded)
                                else it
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
                                browsingByDrag = false
                                seekTrigger++
                            }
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
                                positionProvider = wordSyncPositionProvider,
                                textStyle = lineStyle,
                                modifier = lineModifier,
                                isActive = isCurrentLine,
                                glow = blurEnabled && isCurrentLine,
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
                                LaunchedEffect(isCurrentLine, isPlaying, backingSentence, lifecycleOwner) {
                                    val openAt = backingSentence.startMs - BACKING_LEAD_MS
                                    val closeAt = backingSentence.endMs
                                    val speed = (binder?.player?.playbackParameters?.speed ?: 1f).coerceAtLeast(0.1f)
                                    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                        val initialNow = synchronizedLyrics.positionProvider()
                                        if (!isCurrentLine && initialNow !in openAt until closeAt) {
                                            backingVisible = false
                                            return@repeatOnLifecycle
                                        }
                                        while (true) {
                                            val now = synchronizedLyrics.positionProvider()
                                            backingVisible = now in openAt until closeAt
                                            if (!isPlaying || now >= closeAt || (!isCurrentLine && now < openAt)) break
                                            val target = if (now < openAt) openAt else closeAt
                                            delay(((target - now) / speed).toLong().coerceIn(16L, 250L))
                                        }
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
                                    positionProvider = wordSyncPositionProvider,
                                    textStyle = lineStyle,
                                    isActive = isCurrentLine,
                                    glow = blurEnabled && isCurrentLine,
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
                                        positionProvider = wordSyncPositionProvider,
                                        textStyle = backingStyle,
                                        isActive = isCurrentLine || backingVisible,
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
                style = if (fullScreen) typography.l.bold.copy(lineHeight = 32.sp).color(Color.White.copy(alpha = 0.9f))
                else typography.xs.center.medium.color(colorPalette.onOverlay),
                modifier = Modifier
                    .let {
                        if (fullScreen) it.lyricsFadingEdges(48.dp)
                        else it.verticalFadingEdge()
                    }
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
                    .let {
                        if (fullScreen) it.padding(
                            top = 56.dp,
                            bottom = maxHeight / 4,
                            start = 28.dp,
                            end = 28.dp
                        ) else it.padding(vertical = maxHeight / 4, horizontal = 28.dp)
                    }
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

        AnimatedVisibility(
            visible = error || (!text.isNullOrBlank() && invalidLrc && showSynchronizedLyrics),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val messageRes = if (!error) R.string.invalid_synchronized_lyrics else R.string.lyrics_not_available
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp)
            ) {
                BasicText(
                    text = stringResource(messageRes),
                    style = typography.xs.center.medium.color(colorPalette.onOverlay.copy(alpha = 0.7f)),
                    maxLines = if (pip) 2 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
                if (showControls && !pip) {
                    val emptyStateHaptic = rememberHapticFeedback()
                    BasicText(
                        text = stringResource(R.string.pick_lyrics),
                        style = typography.xxs.medium.center.color(colorPalette.onOverlay),
                        modifier = Modifier
                            .clip(thumbnailShape)
                            .background(colorPalette.onOverlay.copy(alpha = 0.14f), thumbnailShape)
                            .clickable {
                                emptyStateHaptic.performTickHaptic()
                                picking = true
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (showControls) LyricsOverlayControls(
            mediaId = mediaId,
            lyrics = lyrics,
            text = text,
            error = error,
            fullScreen = fullScreen,
            shouldShowSynchronizedLyrics = shouldShowSynchronizedLyrics,
            setShouldShowSynchronizedLyrics = setShouldShowSynchronizedLyrics,
            isWordSyncedEnabled = isWordSyncedEnabled,
            setIsWordSyncedEnabled = setIsWordSyncedEnabled,
            ensureSongInserted = currentEnsureSongInserted,
            onMenuLaunch = onMenuLaunch,
            onClose = onClose,
            onOpenDialog = onOpenDialog,
            currentSource = currentSource,
            onEdit = { editing = true },
            onPick = { picking = true },
            onSwitchProvider = { switchingProvider = true },
            onConfigureSources = { configuringSources = true },
            onAdjustOffset = { adjustingOffset = true }
        )
    }
}

private suspend fun fetchLyricsUpdate(
    mediaId: String,
    currentLyrics: Lyrics?,
    isWordSynced: Boolean,
    isManuallyPickedSynced: Boolean,
    isWordSyncedEnabled: Boolean,
    mediaMetadataProvider: () -> MediaMetadata,
    durationProvider: () -> Long
): Lyrics {
    val mediaMetadata = mediaMetadataProvider()
    val durationMs = resolveDurationMs(durationProvider)
    val album = mediaMetadata.albumTitle?.toString()
    val artist = mediaMetadata.artist?.toString().orEmpty()
    val title = mediaMetadata.title?.toString().orEmpty().let {
        if (mediaId.startsWith(LOCAL_KEY_PREFIX)) it.substringBeforeLast('.').trim() else it
    }

    val skipWordSyncUpgrade = isWordSynced || isManuallyPickedSynced || !isWordSyncedEnabled
    val existingSynced = if (skipWordSyncUpgrade) currentLyrics?.synced?.takeIf { it.isNotBlank() } else null
    val result = LyricsRepository.fetchBestLyrics(
        mediaId = mediaId,
        videoId = mediaId.takeUnless { it.startsWith(LOCAL_KEY_PREFIX) },
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        existingFixed = currentLyrics?.fixed?.takeIf { it.isNotBlank() },
        existingSynced = existingSynced,
        preferWordSynced = isWordSyncedEnabled && PlayerPreferences.prioritizeWordSyncedLyrics
    )

    return Lyrics(
        songId = mediaId,
        fixed = result.fixed.orEmpty(),
        synced = result.synced.orEmpty()
    )
}

private suspend fun resolveDurationMs(durationProvider: () -> Long): Long {
    var duration = withContext(Dispatchers.Main) { durationProvider() }
    var attempts = 0
    while (duration == C.TIME_UNSET && attempts < 10) {
        delay(100.milliseconds)
        duration = withContext(Dispatchers.Main) { durationProvider() }
        attempts++
    }
    return duration
}

@Composable
private fun BoxScope.LyricsOverlayControls(
    mediaId: String,
    lyrics: Lyrics?,
    text: String?,
    error: Boolean,
    fullScreen: Boolean,
    shouldShowSynchronizedLyrics: Boolean,
    setShouldShowSynchronizedLyrics: (Boolean) -> Unit,
    isWordSyncedEnabled: Boolean,
    setIsWordSyncedEnabled: (Boolean) -> Unit,
    ensureSongInserted: () -> Unit,
    onMenuLaunch: () -> Unit,
    onClose: () -> Unit,
    onOpenDialog: (() -> Unit)?,
    onEdit: () -> Unit,
    onPick: () -> Unit,
    currentSource: LyricsSource?,
    onSwitchProvider: () -> Unit,
    onConfigureSources: () -> Unit,
    onAdjustOffset: () -> Unit
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val menuState = LocalMenuState.current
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
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                val currentMode = when {
                                    !shouldShowSynchronizedLyrics -> LyricsMode.UNSYNC
                                    isWordSyncedEnabled -> LyricsMode.WORD_SYNC
                                    else -> LyricsMode.LINE_SYNC
                                }

                                val pills = listOf(
                                    Triple(LyricsMode.WORD_SYNC, "WordSync", R.drawable.sparkles),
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
                                            .background(
                                                if (isSelected) colorPalette.accent else colorPalette.surface,
                                                thumbnailShape
                                            )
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

                            Spacer(modifier = Modifier.height(12.dp))

                            val runMenuAction: (() -> Unit) -> () -> Unit = { action ->
                                {
                                    menuState.hide()
                                    action()
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(horizontal = 20.dp)
                            ) {
                                MenuActionCard(
                                    icon = R.drawable.musical_notes,
                                    title = stringResource(R.string.lyrics_provider),
                                    subtitle = currentSource?.label,
                                    onClick = runMenuAction(onSwitchProvider),
                                    modifier = Modifier.weight(1f)
                                )
                                MenuActionCard(
                                    icon = R.drawable.download,
                                    title = stringResource(R.string.pick_lyrics),
                                    onClick = runMenuAction(onPick),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val menuRows = buildList {
                                if (shouldShowSynchronizedLyrics) {
                                    add(
                                        MenuGroupedItem(
                                            icon = R.drawable.play_skip_forward,
                                            text = stringResource(R.string.set_lyrics_start_offset),
                                            trailingContent = lyrics?.startTime
                                                ?.takeIf { it != 0L }
                                                ?.let { offset ->
                                                    {
                                                        BasicText(
                                                            text = formatOffsetLabel(-offset),
                                                            style = typography.xxs.medium.secondary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                            onClick = runMenuAction(onAdjustOffset)
                                        )
                                    )
                                }
                                add(
                                    MenuGroupedItem(
                                        icon = R.drawable.sync,
                                        text = stringResource(R.string.refetch_lyrics),
                                        enabled = lyrics != null,
                                        onClick = runMenuAction {
                                            LyricsRepository.clearManualSource(mediaId)
                                            transaction {
                                                runCatching {
                                                    ensureSongInserted()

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
                                )
                                add(
                                    MenuGroupedItem(
                                        icon = R.drawable.settings,
                                        text = stringResource(R.string.lyrics_sources),
                                        onClick = runMenuAction(onConfigureSources)
                                    )
                                )
                                add(
                                    MenuGroupedItem(
                                        icon = R.drawable.pencil,
                                        text = stringResource(R.string.edit_lyrics),
                                        onClick = runMenuAction(onEdit)
                                    )
                                )
                            }

                            MenuGroupedList(
                                items = menuRows.toImmutableList(),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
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
