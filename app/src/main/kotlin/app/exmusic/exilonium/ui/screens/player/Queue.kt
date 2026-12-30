package app.exmusic.exilonium.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import app.exmusic.compose.persist.persist
import app.exmusic.core.data.enums.PlaylistSortBy
import app.exmusic.core.data.enums.SortOrder
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.onOverlay
import app.exmusic.core.ui.utils.roundedShape
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Playlist
import app.exmusic.exilonium.models.SongPlaylistMap
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.service.PlayerService
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.ui.components.BottomSheet
import app.exmusic.exilonium.ui.components.BottomSheetState
import app.exmusic.exilonium.ui.components.LocalMenuState
import app.exmusic.exilonium.ui.components.MusicBars
import app.exmusic.exilonium.ui.components.themed.BaseMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.FloatingActionsContainerWithScrollToTop
import app.exmusic.exilonium.ui.components.themed.IconButton
import app.exmusic.exilonium.ui.components.themed.Menu
import app.exmusic.exilonium.ui.components.themed.MenuEntry
import app.exmusic.exilonium.ui.components.themed.QueuedMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.SecondaryTextButton
import app.exmusic.exilonium.ui.components.themed.TextFieldDialog
import app.exmusic.exilonium.ui.components.themed.TextToggle
import app.exmusic.exilonium.ui.items.SongItem
import app.exmusic.exilonium.ui.items.SongItemPlaceholder
import app.exmusic.exilonium.ui.modifiers.swipeToClose
import app.exmusic.exilonium.utils.DisposableListener
import app.exmusic.exilonium.utils.addNext
import app.exmusic.exilonium.utils.asMediaItem
import app.exmusic.exilonium.utils.bold
import app.exmusic.exilonium.utils.enqueue
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.onFirst
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performThresholdHaptic
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.shouldBePlaying
import app.exmusic.exilonium.utils.shuffleQueue
import app.exmusic.exilonium.utils.windows
import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.models.bodies.NextBody
import app.exmusic.providers.innertube.requests.nextPage
import com.valentinilk.shimmer.shimmer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.IdentityHashMap
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun Queue(
    layoutState: BottomSheetState,
    binder: PlayerService.Binder,
    beforeContent: @Composable RowScope.() -> Unit,
    afterContent: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 12.dp
    ),
    scrollConnection: NestedScrollConnection = remember(layoutState::preUpPostDownNestedScrollConnection),
    windowInsets: WindowInsets = WindowInsets.systemBars
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val menuState = LocalMenuState.current

    val horizontalBottomPaddingValues = windowInsets
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        .asPaddingValues()

    var suggestions by persist<Result<List<MediaItem>?>?>(tag = "queue/suggestions")

    val currentPlayer = binder.player
    var mediaItemIndex by remember(currentPlayer) {
        mutableIntStateOf(if (currentPlayer.mediaItemCount == 0) -1 else currentPlayer.currentMediaItemIndex)
    }

    var windows by remember(currentPlayer) { mutableStateOf(currentPlayer.currentTimeline.windows) }
    var shouldBePlaying by remember(currentPlayer) { mutableStateOf(currentPlayer.shouldBePlaying) }
    var isLoadingSuggestions by remember { mutableStateOf(false) }
    var loadedSuggestionsFor by remember { mutableStateOf<String?>(null) }

    val uidKeys = remember(currentPlayer) { IdentityHashMap<Any, Int>() }
    val nextUidKey = remember(currentPlayer) { mutableIntStateOf(0) }
    fun keyFor(window: Timeline.Window): Int = uidKeys.getOrPut(window.uid) { nextUidKey.intValue++ }

    val safeIndex = if (mediaItemIndex in windows.indices) mediaItemIndex else -1
    val historyCount = safeIndex.coerceAtLeast(0)
    val currentWindow = windows.getOrNull(safeIndex)
    val currentMediaId = currentWindow?.mediaItem?.mediaId

    val playerRows = remember(windows, safeIndex) { buildQueueRows(windows, safeIndex, ::keyFor) }

    // Reorder a local copy during drag and commit once on drop so player updates can't yank rows.
    var localRows by remember(currentPlayer) { mutableStateOf<List<QueueRow>?>(null) }
    var isDragging by remember(currentPlayer) { mutableStateOf(false) }
    var awaitingCommit by remember(currentPlayer) { mutableStateOf(false) }
    val rows = localRows ?: playerRows
    val latestWindows by rememberUpdatedState(windows)
    val latestSafeIndex by rememberUpdatedState(safeIndex)
    val latestPlayerRows by rememberUpdatedState(playerRows)
    val latestRows by rememberUpdatedState(rows)

    LaunchedEffect(windows, localRows) {
        if (localRows != null) return@LaunchedEffect
        val active = windows.mapTo(HashSet(windows.size)) { it.uid }
        uidKeys.keys.retainAll { it in active }
    }
    LaunchedEffect(playerRows) {
        if (!isDragging) {
            localRows = null
            awaitingCommit = false
        }
    }
    LaunchedEffect(awaitingCommit) {
        if (awaitingCommit) {
            delay(COMMIT_WAIT_MS)
            localRows = null
            awaitingCommit = false
        }
    }

    val initialNowPlayingIndex = remember(currentPlayer) {
        rows.indexOfFirst { it is QueueRow.Header && it.section != QueueSection.HISTORY }.coerceAtLeast(0)
    }
    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = initialNowPlayingIndex)
    val haptic = rememberHapticFeedback()
    val reorderState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        scrollThresholdPadding = PaddingValues(top = 16.dp, bottom = 8.dp)
    ) { from, to ->
        val current = localRows ?: return@rememberReorderableLazyListState
        val fromIndex = current.indexOfFirst { it.key == from.key }
        val toIndex = current.indexOfFirst { it.key == to.key }
        if (fromIndex < 0 || toIndex < 0) return@rememberReorderableLazyListState
        val fromRow = current[fromIndex] as? QueueRow.Song ?: return@rememberReorderableLazyListState
        val toRow = current[toIndex] as? QueueRow.Song ?: return@rememberReorderableLazyListState
        if (!fromRow.section.reorderable || !toRow.section.reorderable) return@rememberReorderableLazyListState
        localRows = current.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }

    fun commitDrag(key: Any) {
        isDragging = false
        val local = localRows ?: return
        val live = latestWindows
        val liveSafe = latestSafeIndex
        val livePlayerRows = latestPlayerRows
        val index = local.indexOfFirst { it.key == key }
        val moved = local.getOrNull(index) as? QueueRow.Song
        val liveCurrent = live.getOrNull(liveSafe)
        val playerIndex = moved?.let { song -> livePlayerRows.indexOfFirst { it.key == song.key } } ?: -1
        val newAfter = moved?.let { precedingWindow(local, index, liveCurrent) }
        val oldAfter = precedingWindow(livePlayerRows, playerIndex, liveCurrent)
        if (moved == null || playerIndex < 0 || newAfter == null || newAfter.uid == oldAfter?.uid) {
            localRows = null
            return
        }
        val fromIdx = live.indexOfFirst { it.uid == moved.window.uid }
        val afterIdx = live.indexOfFirst { it.uid == newAfter.uid }
        if (fromIdx > liveSafe && afterIdx >= liveSafe) {
            val toIdx = if (fromIdx < afterIdx) afterIdx else afterIdx + 1
            if (toIdx != fromIdx && toIdx in live.indices) {
                binder.player.moveMediaItem(fromIdx, toIdx)
                awaitingCommit = true
                return
            }
        }
        localRows = null
    }
    DisposableEffect(currentPlayer) {
        onDispose {
            isDragging = false
            localRows = null
            awaitingCommit = false
        }
    }

    val visibleSuggestions by remember {
        derivedStateOf {
            suggestions?.getOrNull().orEmpty()
                .filter { s -> windows.none { it.mediaItem.mediaId == s.mediaId } }
        }
    }

    LaunchedEffect(currentMediaId) {
        val videoId = currentMediaId ?: return@LaunchedEffect
        if (loadedSuggestionsFor == videoId && suggestions != null) return@LaunchedEffect
        isLoadingSuggestions = true
        suggestions = withContext(Dispatchers.IO) {
            runCatching {
                Innertube.nextPage(NextBody(videoId = videoId))
                    ?.mapCatching { page -> page.itemsPage?.items?.map { it.asMediaItem } }
            }.also { it.exceptionOrNull()?.printStackTrace() }.getOrNull()
        }
        loadedSuggestionsFor = videoId
        isLoadingSuggestions = false
    }

    binder.player.DisposableListener {
        object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItemIndex =
                    if (binder.player.mediaItemCount == 0) -1 else binder.player.currentMediaItemIndex
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                windows = timeline.windows
                mediaItemIndex =
                    if (binder.player.mediaItemCount == 0) -1 else binder.player.currentMediaItemIndex
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                shouldBePlaying = binder.player.shouldBePlaying
            }
        }
    }

    BottomSheet(
        state = layoutState,
        modifier = modifier.fillMaxSize(),
        collapsedContent = { innerModifier ->
            Box(
                modifier = Modifier
                    .clip(shape)
                    .playerGlass(
                        colorPalette = colorPalette,
                        fill = colorPalette.playerBar,
                        shape = shape
                    )
                    .fillMaxSize()
                    .then(innerModifier)
                    .padding(horizontalBottomPaddingValues)
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    beforeContent()
                }

                Image(
                    painter = painterResource(R.drawable.playlist),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.text),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(18.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    afterContent()
                }
            }
        }
    ) {
        val musicBarsTransition = updateTransition(
            targetState = if (isDragging) -1 else safeIndex,
            label = ""
        )

        LaunchedEffect(Unit) {
            val target = rows.indexOfFirst { it is QueueRow.Header && it.section != QueueSection.HISTORY }
                .coerceAtLeast(0)
            if (lazyListState.firstVisibleItemIndex != target) {
                lazyListState.scrollToItem(target)
            }
        }

        Column {
            Box(
                modifier = Modifier
                    .clip(shape)
                    .playerGlass(
                        colorPalette = colorPalette,
                        fill = colorPalette.playerPanel,
                        shape = shape
                    )
                    .weight(1f)
            ) {
                LazyColumn(
                    state = lazyListState,
                    // Block LazyColumn's own drag gesture while reordering so it can't hijack the pointer mid-drag.
                    userScrollEnabled = !isDragging,
                    contentPadding = windowInsets
                        .only(WindowInsetsSides.Horizontal)
                        .add(WindowInsets(top = 16.dp, bottom = 8.dp))
                        .asPaddingValues(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top))
                        .nestedScroll(scrollConnection)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val fadePx = 20.dp.toPx()
                            val topStop = (fadePx / size.height).coerceIn(0f, 0.25f)
                            val bottomStop = 1f - topStop
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    topStop to Color.Black,
                                    bottomStop to Color.Black,
                                    1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    itemsIndexed(
                        items = rows,
                        key = { _, row -> row.key },
                        contentType = { _, row -> row.contentType }
                    ) { _, row ->
                        when (row) {
                            is QueueRow.Header -> {
                                val title = when (row.section) {
                                    QueueSection.HISTORY -> stringResource(R.string.history)
                                    QueueSection.NOW_PLAYING -> stringResource(R.string.now_playing)
                                    QueueSection.UP_NEXT -> stringResource(R.string.up_next)
                                }
                                QueueHeader(
                                    title = title,
                                    actionLabel = if (row.section == QueueSection.HISTORY) {
                                        stringResource(R.string.clear)
                                    } else null,
                                    onAction = if (row.section == QueueSection.HISTORY) {
                                        {
                                            haptic.performTickHaptic()
                                            binder.player.removeMediaItems(0, historyCount)
                                        }
                                    } else null,
                                    modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                                )
                            }

                            is QueueRow.Song -> ReorderableItem(
                                state = reorderState,
                                key = row.key,
                                enabled = row.section.reorderable
                            ) { rowDragging ->
                                val isCurrent = row.section == QueueSection.NOW_PLAYING
                                val dimmed = row.section == QueueSection.HISTORY
                                val reorderable = row.section.reorderable
                                val liveIdx = windows.indexOfFirst { it.uid == row.window.uid }
                                SongItem(
                                    song = row.window.mediaItem,
                                    thumbnailSize = Dimensions.thumbnails.song,
                                    enableSwipe = false,
                                    onThumbnailContent = if (!isCurrent) null else ({
                                        musicBarsTransition.AnimatedVisibility(
                                            visible = { it == safeIndex },
                                            enter = fadeIn(tween(400)),
                                            exit = fadeOut(tween(400))
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .background(Color.Black.copy(alpha = 0.25f), thumbnailShape)
                                                    .size(Dimensions.thumbnails.song)
                                            ) {
                                                if (shouldBePlaying) MusicBars(
                                                    color = colorPalette.onOverlay,
                                                    modifier = Modifier.height(24.dp)
                                                ) else Image(
                                                    painter = painterResource(R.drawable.play),
                                                    contentDescription = null,
                                                    colorFilter = ColorFilter.tint(colorPalette.onOverlay),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }),
                                    trailingContent = if (!reorderable) null else ({
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .draggableHandle(
                                                    onDragStarted = {
                                                        localRows = latestRows
                                                        isDragging = true
                                                        haptic.performConfirmHaptic()
                                                    },
                                                    onDragStopped = {
                                                        haptic.performThresholdHaptic()
                                                        commitDrag(row.key)
                                                    }
                                                )
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.reorder),
                                                contentDescription = null,
                                                colorFilter = ColorFilter.tint(
                                                    colorPalette.text.copy(alpha = if (rowDragging) 0.9f else 0.45f)
                                                ),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }),
                                    modifier = Modifier
                                        .graphicsLayer {
                                            val s = if (rowDragging) 1.02f else 1f
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .padding(horizontal = 8.dp)
                                        .clip(thumbnailShape)
                                        .background(
                                            color = when {
                                                rowDragging -> colorPalette.background1.copy(alpha = 0.94f)
                                                isCurrent -> colorPalette.playerControl
                                                else -> colorPalette.playerItem
                                            },
                                            shape = thumbnailShape
                                        )
                                        .let { if (dimmed) it.graphicsLayer { alpha = 0.6f } else it }
                                        .combinedClickable(
                                            enabled = !rowDragging,
                                            onLongClick = {
                                                if (liveIdx < 0) return@combinedClickable
                                                haptic.performConfirmHaptic()
                                                menuState.display {
                                                    QueuedMediaItemMenu(
                                                        mediaItem = row.window.mediaItem,
                                                        indexInQueue = if (isCurrent) null else liveIdx,
                                                        onDismiss = menuState::hide
                                                    )
                                                }
                                            },
                                            onClick = {
                                                haptic.performTickHaptic()
                                                if (isCurrent) {
                                                    if (shouldBePlaying) binder.player.pause() else binder.player.play()
                                                } else if (liveIdx >= 0) {
                                                    binder.player.seekToDefaultPosition(liveIdx)
                                                    binder.player.playWhenReady = true
                                                }
                                            }
                                        )
                                        .let {
                                            if (PlayerPreferences.horizontalSwipeToRemoveItem && !isCurrent) {
                                                it.swipeToClose(
                                                    key = row.window.uid,
                                                    delay = 0.milliseconds,
                                                    requireUnconsumed = true
                                                ) {
                                                    if (isDragging || liveIdx < 0) return@swipeToClose
                                                    haptic.performThresholdHaptic()
                                                    binder.player.removeMediaItem(liveIdx)
                                                }
                                            } else it
                                        },
                                    clip = true,
                                    hideExplicit = !isCurrent && AppearancePreferences.hideExplicit
                                )
                            }
                        }
                    }

                    if (visibleSuggestions.isNotEmpty() || isLoadingSuggestions || binder.isLoadingRadio) {
                        item(key = "header_suggested", contentType = { ContentType.Header }) {
                            QueueHeader(stringResource(R.string.suggested_songs))
                        }
                    }

                    items(
                        items = visibleSuggestions,
                        key = { "suggestion_${it.mediaId}" },
                        contentType = { ContentType.Suggestion }
                    ) {
                        SongItem(
                            song = it,
                            thumbnailSize = Dimensions.thumbnails.song,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .clip(thumbnailShape)
                                .clickable {
                                    haptic.performTickHaptic()
                                    menuState.display {
                                        BaseMediaItemMenu(
                                            onDismiss = menuState::hide,
                                            mediaItem = it,
                                            onEnqueue = { binder.player.enqueue(it) },
                                            onPlayNext = { binder.player.addNext(it) }
                                        )
                                    }
                                },
                            trailingContent = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(
                                        space = 12.dp,
                                        alignment = Alignment.End
                                    )
                                ) {
                                    IconButton(
                                        icon = R.drawable.play_skip_forward,
                                        color = colorPalette.text,
                                        onClick = {
                                            binder.player.addNext(it)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    IconButton(
                                        icon = R.drawable.enqueue,
                                        color = colorPalette.text,
                                        onClick = {
                                            binder.player.enqueue(it)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )
                    }

                    item(
                        key = "loading",
                        contentType = { ContentType.Placeholder }
                    ) {
                        if (binder.isLoadingRadio || isLoadingSuggestions)
                            Column(modifier = Modifier.shimmer()) {
                                repeat(3) { index ->
                                    SongItemPlaceholder(
                                        thumbnailSize = Dimensions.thumbnails.song,
                                        modifier = Modifier
                                            .alpha(1f - index * 0.125f)
                                            .fillMaxWidth()
                                    )
                                }
                            }
                    }
                }

                // The queue is dragged shut as often as it is tapped shut, so say so
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top))
                        .padding(top = 6.dp)
                        .background(
                            color = colorPalette.text.copy(alpha = 0.2f),
                            shape = 2.dp.roundedShape
                        )
                        .size(width = 32.dp, height = 4.dp)
                )

                FloatingActionsContainerWithScrollToTop(
                    lazyListState = lazyListState,
                    icon = R.drawable.shuffle,
                    visible = !isDragging,
                    insets = windowInsets.only(WindowInsetsSides.Horizontal),
                    onClick = {
                        haptic.performTickHaptic()
                        binder.player.shuffleQueue()
                    }
                )
            }

            Box(
                modifier = Modifier
                    .clickable {
                        haptic.performTickHaptic()
                        layoutState.collapseSoft()
                    }
                    .playerGlass(colorPalette = colorPalette, fill = colorPalette.playerQueueBar)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(horizontalBottomPaddingValues)
                    .height(64.dp)
            ) {
                TextToggle(
                    state = PlayerPreferences.queueLoopEnabled,
                    toggleState = {
                        PlayerPreferences.queueLoopEnabled = !PlayerPreferences.queueLoopEnabled
                    },
                    name = stringResource(R.string.queue_loop),
                    backgroundColor = colorPalette.playerControl,
                    borderColor = colorPalette.playerEdge,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                Image(
                    painter = painterResource(R.drawable.chevron_down),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colorPalette.text),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(18.dp)
                )

                BasicText(
                    text = pluralStringResource(
                        id = R.plurals.song_count_plural,
                        count = windows.size,
                        windows.size
                    ),
                    style = typography.xxs.medium,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(16.dp.roundedShape)
                        .clickable {
                            haptic.performTickHaptic()
                            fun addToPlaylist(playlist: Playlist, index: Int) = transaction {
                                val playlistId = Database
                                    .insert(playlist)
                                    .takeIf { it != -1L } ?: playlist.id

                                windows.forEachIndexed { i, window ->
                                    val mediaItem = window.mediaItem

                                    Database.insert(mediaItem)
                                    Database.insert(
                                        SongPlaylistMap(
                                            songId = mediaItem.mediaId,
                                            playlistId = playlistId,
                                            position = index + i
                                        )
                                    )
                                }
                            }

                            menuState.display {
                                var isCreatingNewPlaylist by rememberSaveable { mutableStateOf(false) }

                                val playlistPreviews by remember {
                                    Database
                                        .playlistPreviews(
                                            sortBy = PlaylistSortBy.DateAdded,
                                            sortOrder = SortOrder.Descending
                                        )
                                        .onFirst { isCreatingNewPlaylist = it.isEmpty() }
                                }.collectAsState(initial = null, context = Dispatchers.IO)

                                if (isCreatingNewPlaylist) TextFieldDialog(
                                    hintText = stringResource(R.string.enter_playlist_name_prompt),
                                    onDismiss = { isCreatingNewPlaylist = false },
                                    onAccept = { text ->
                                        menuState.hide()
                                        addToPlaylist(Playlist(name = text), 0)
                                    }
                                )

                                Menu {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .padding(horizontal = 24.dp, vertical = 8.dp)
                                            .fillMaxWidth()
                                    ) {
                                        BasicText(
                                            text = stringResource(R.string.add_queue_to_playlist),
                                            style = typography.m.semiBold,
                                            overflow = TextOverflow.Ellipsis,
                                            maxLines = 2,
                                            modifier = Modifier.weight(weight = 2f, fill = false)
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        SecondaryTextButton(
                                            text = stringResource(R.string.new_playlist),
                                            onClick = { isCreatingNewPlaylist = true },
                                            alternative = true,
                                            modifier = Modifier.weight(weight = 1f, fill = false)
                                        )
                                    }

                                    if (playlistPreviews?.isEmpty() == true)
                                        Spacer(modifier = Modifier.height(160.dp))

                                    playlistPreviews?.forEach { playlistPreview ->
                                        MenuEntry(
                                            icon = R.drawable.playlist,
                                            text = playlistPreview.playlist.name,
                                            secondaryText = pluralStringResource(
                                                id = R.plurals.song_count_plural,
                                                count = playlistPreview.songCount,
                                                playlistPreview.songCount
                                            ),
                                            onClick = {
                                                menuState.hide()
                                                addToPlaylist(
                                                    playlistPreview.playlist,
                                                    playlistPreview.songCount
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        .playerGlass(
                            colorPalette = colorPalette,
                            fill = colorPalette.playerControl,
                            shape = 16.dp.roundedShape
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun QueueHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val (colorPalette, typography) = LocalAppearance.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    ) {
        BasicText(text = title, style = typography.xs.bold.secondary, modifier = Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            BasicText(
                text = actionLabel,
                style = typography.xxs.semiBold,
                modifier = Modifier
                    .clip(12.dp.roundedShape)
                    .background(colorPalette.playerControl)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@JvmInline
private value class ContentType private constructor(val value: Int) {
    companion object {
        val Window = ContentType(value = 0)
        val Header = ContentType(value = 1)
        val Suggestion = ContentType(value = 2)
        val Placeholder = ContentType(value = 3)
    }
}

private const val COMMIT_WAIT_MS = 1_000L

private enum class QueueSection(val reorderable: Boolean) {
    HISTORY(false),
    NOW_PLAYING(false),
    UP_NEXT(true)
}

private sealed interface QueueRow {
    val key: Any
    val contentType: ContentType

    data class Header(val section: QueueSection) : QueueRow {
        override val key: Any get() = "queue_header_${section.name}"
        override val contentType get() = ContentType.Header
    }

    data class Song(val window: Timeline.Window, val section: QueueSection, override val key: Int) : QueueRow {
        override val contentType get() = ContentType.Window
    }
}

private fun buildQueueRows(
    windows: List<Timeline.Window>,
    safeIndex: Int,
    keyFor: (Timeline.Window) -> Int
): List<QueueRow> {
    val rows = ArrayList<QueueRow>(windows.size + 3)
    if (safeIndex > 0) {
        rows += QueueRow.Header(QueueSection.HISTORY)
        for (i in 0 until safeIndex) rows += QueueRow.Song(windows[i], QueueSection.HISTORY, keyFor(windows[i]))
    }
    if (safeIndex in windows.indices) {
        rows += QueueRow.Header(QueueSection.NOW_PLAYING)
        rows += QueueRow.Song(windows[safeIndex], QueueSection.NOW_PLAYING, keyFor(windows[safeIndex]))
    }
    val upcomingStart = if (safeIndex >= 0) (safeIndex + 1).coerceAtMost(windows.size) else windows.size
    if (upcomingStart < windows.size) {
        rows += QueueRow.Header(QueueSection.UP_NEXT)
        for (i in upcomingStart until windows.size) {
            rows += QueueRow.Song(windows[i], QueueSection.UP_NEXT, keyFor(windows[i]))
        }
    }
    return rows
}

private fun precedingWindow(
    rows: List<QueueRow>,
    index: Int,
    currentWindow: Timeline.Window?
): Timeline.Window? {
    if (index < 0) return null
    for (i in index - 1 downTo 0) {
        val song = rows[i] as? QueueRow.Song ?: continue
        return if (song.section == QueueSection.HISTORY) currentWindow else song.window
    }
    return currentWindow
}
