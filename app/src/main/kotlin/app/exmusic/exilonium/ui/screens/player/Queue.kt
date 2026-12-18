package app.exmusic.exilonium.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import app.exmusic.compose.persist.persist
import app.exmusic.compose.reordering.animateItemPlacement
import app.exmusic.compose.reordering.draggedItem
import app.exmusic.compose.reordering.rememberReorderingState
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
import app.exmusic.exilonium.ui.components.themed.HorizontalDivider
import app.exmusic.exilonium.ui.components.themed.IconButton
import app.exmusic.exilonium.ui.components.themed.Menu
import app.exmusic.exilonium.ui.components.themed.MenuEntry
import app.exmusic.exilonium.ui.components.themed.QueuedMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.ReorderHandle
import app.exmusic.exilonium.ui.components.themed.SecondaryTextButton
import app.exmusic.exilonium.ui.components.themed.TextFieldDialog
import app.exmusic.exilonium.ui.components.themed.TextToggle
import app.exmusic.exilonium.ui.items.SongItem
import app.exmusic.exilonium.ui.items.SongItemPlaceholder
import app.exmusic.exilonium.ui.modifiers.swipeToClose
import app.exmusic.exilonium.utils.DisposableListener
import app.exmusic.exilonium.utils.addNext
import app.exmusic.exilonium.utils.asMediaItem
import app.exmusic.exilonium.utils.enqueue
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.onFirst
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performThresholdHaptic
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.shouldBePlaying
import app.exmusic.exilonium.utils.shuffleQueue
import app.exmusic.exilonium.utils.smoothScrollToTop
import app.exmusic.exilonium.utils.windows
import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.models.bodies.NextBody
import app.exmusic.providers.innertube.requests.nextPage
import com.valentinilk.shimmer.shimmer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    var previousMediaId by remember(currentPlayer) { mutableStateOf(windows[mediaItemIndex].mediaItem.mediaId) }

    val lazyListState = rememberLazyListState(
        // Start on the playing song. Scrolling there from an effect instead cost a second layout
        // pass on the frame the sheet began expanding, which is the frame that could least afford it
        initialFirstVisibleItemIndex = mediaItemIndex.coerceAtLeast(0)
    )
    val reorderingState = rememberReorderingState(
        lazyListState = lazyListState,
        key = windows,
        onDragEnd = binder.player::moveMediaItem,
        hapticFeedback = LocalHapticFeedback.current.takeIf { AppearancePreferences.hapticFeedback }
    )
    val haptic = rememberHapticFeedback()

    val visibleSuggestions by remember {
        derivedStateOf {
            suggestions
                ?.getOrNull()
                .orEmpty()
                .filter { windows.none { window -> window.mediaItem.mediaId == it.mediaId } }
        }
    }

    val shouldLoadSuggestions by remember {
        derivedStateOf {
            lazyListState.layoutInfo.visibleItemsInfo.any { it.key == "loading" }
        }
    }

    LaunchedEffect(mediaItemIndex, shouldLoadSuggestions) {
        // TODO: I hate all of this
        runCatching {
            val newMediaId = windows[mediaItemIndex].mediaItem.mediaId
            if (previousMediaId == newMediaId && suggestions?.getOrNull()
                    ?.isNotEmpty() == true
            ) return@LaunchedEffect
            previousMediaId = newMediaId

            if (shouldLoadSuggestions) withContext(Dispatchers.IO) {
                suggestions = runCatching {
                    Innertube.nextPage(
                        NextBody(videoId = newMediaId)
                    )?.mapCatching { page ->
                        page.itemsPage?.items?.map { it.asMediaItem }
                    }
                }.also { it.exceptionOrNull()?.printStackTrace() }.getOrNull()
            }
        }.let { }
    }

    LaunchedEffect(mediaItemIndex) {
        suggestions = null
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
            targetState = if (reorderingState.isDragging) -1L else mediaItemIndex,
            label = ""
        )

        // Re-centres on reopen; the list state outlives the collapsed sheet, so it may be parked
        // wherever it was left. A no-op on the first open, where the state already starts there.
        LaunchedEffect(Unit) {
            val target = mediaItemIndex.coerceAtLeast(0)
            if (lazyListState.firstVisibleItemIndex != target) lazyListState.scrollToItem(target)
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
                    contentPadding = windowInsets
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                        .add(WindowInsets(top = 16.dp, bottom = 8.dp))
                        .asPaddingValues(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.nestedScroll(scrollConnection)
                ) {
                    itemsIndexed(
                        items = windows,
                        key = { _, window -> window.uid.hashCode() },
                        contentType = { _, _ -> ContentType.Window }
                    ) { i, window ->
                        val isPlayingThisMediaItem = mediaItemIndex == window.firstPeriodIndex

                        // The playing song is an inset, rounded slab instead of another flush row,
                        // so the list has a shape to read rather than one uniform column of text
                        val rowFill by animateColorAsState(
                            targetValue = if (isPlayingThisMediaItem) colorPalette.playerControl
                            else colorPalette.playerItem,
                            label = ""
                        )

                        SongItem(
                            song = window.mediaItem,
                            thumbnailSize = Dimensions.thumbnails.song,
                            enableSwipe = false,
                            onThumbnailContent = {
                                musicBarsTransition.AnimatedVisibility(
                                    visible = { it == window.firstPeriodIndex },
                                    enter = fadeIn(tween(800)),
                                    exit = fadeOut(tween(800))
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .background(
                                                color = Color.Black.copy(alpha = 0.25f),
                                                shape = thumbnailShape
                                            )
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
                            },
                            trailingContent = {
                                ReorderHandle(
                                    reorderingState = reorderingState,
                                    index = i
                                )
                            },
                            modifier = Modifier
                                .animateItemPlacement(reorderingState)
                                .draggedItem(
                                    reorderingState = reorderingState,
                                    index = i
                                )
                                .padding(horizontal = 8.dp)
                                .clip(thumbnailShape)
                                .background(color = rowFill, shape = thumbnailShape)
                                .combinedClickable(
                                    onLongClick = {
                                        haptic.performConfirmHaptic()
                                        menuState.display {
                                            QueuedMediaItemMenu(
                                                mediaItem = window.mediaItem,
                                                indexInQueue = if (isPlayingThisMediaItem) null
                                                else window.firstPeriodIndex,
                                                onDismiss = menuState::hide
                                            )
                                        }
                                    },
                                    onClick = {
                                        haptic.performTickHaptic()
                                        if (isPlayingThisMediaItem) {
                                            if (shouldBePlaying) binder.player.pause() else binder.player.play()
                                        } else {
                                            binder.player.seekToDefaultPosition(window.firstPeriodIndex)
                                            binder.player.playWhenReady = true
                                        }
                                    }
                                )
                                .let {
                                    if (PlayerPreferences.horizontalSwipeToRemoveItem && !isPlayingThisMediaItem)
                                        it.swipeToClose(
                                            key = window.uid,
                                            delay = 100.milliseconds,
                                            requireUnconsumed = true
                                        ) {
                                            haptic.performThresholdHaptic()
                                            binder.player.removeMediaItem(window.firstPeriodIndex)
                                        }
                                    else it
                                },
                            clip = !reorderingState.isDragging,
                            hideExplicit = !isPlayingThisMediaItem && AppearancePreferences.hideExplicit
                        )
                    }

                    item(
                        key = "divider",
                        contentType = { ContentType.Divider }
                    ) {
                        if (visibleSuggestions.isNotEmpty()) HorizontalDivider(
                            modifier = Modifier.padding(start = 36.dp + Dimensions.thumbnails.song)
                        )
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
                                            onDismiss = { menuState.hide() },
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
                        if (binder.isLoadingRadio || suggestions == null)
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
                    visible = !reorderingState.isDragging,
                    insets = windowInsets.only(WindowInsetsSides.Horizontal),
                    onClick = {
                        reorderingState.coroutineScope.launch {
                            lazyListState.smoothScrollToTop()
                        }.invokeOnCompletion {
                            binder.player.shuffleQueue()
                        }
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

@JvmInline
private value class ContentType private constructor(val value: Int) {
    companion object {
        val Window = ContentType(value = 0)
        val Divider = ContentType(value = 1)
        val Suggestion = ContentType(value = 2)
        val Placeholder = ContentType(value = 3)
    }
}
