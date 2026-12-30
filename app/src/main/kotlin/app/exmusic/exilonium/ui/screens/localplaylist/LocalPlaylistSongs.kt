package app.exmusic.exilonium.ui.screens.localplaylist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.utils.isLandscape
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerAwareWindowInsets
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Playlist
import app.exmusic.exilonium.models.Song
import app.exmusic.exilonium.models.SongPlaylistMap
import app.exmusic.exilonium.preferences.DataPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.ui.components.LocalMenuState
import app.exmusic.exilonium.ui.components.screenBackground
import app.exmusic.exilonium.ui.components.themed.CircularProgressIndicator
import app.exmusic.exilonium.ui.components.themed.ConfirmationDialog
import app.exmusic.exilonium.ui.components.themed.FloatingActionsContainerWithScrollToTop
import app.exmusic.exilonium.ui.components.themed.Header
import app.exmusic.exilonium.ui.components.themed.HeaderIconButton
import app.exmusic.exilonium.ui.components.themed.InPlaylistMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.LayoutWithAdaptiveThumbnail
import app.exmusic.exilonium.ui.components.themed.Menu
import app.exmusic.exilonium.ui.components.themed.MenuEntry
import app.exmusic.exilonium.ui.components.themed.SecondaryTextButton
import app.exmusic.exilonium.ui.components.themed.TextFieldDialog
import app.exmusic.exilonium.ui.items.SongItem
import app.exmusic.exilonium.ui.screens.builtinplaylist.ThemedSnackbarHost
import app.exmusic.exilonium.utils.PlaylistDownloadIcon
import app.exmusic.exilonium.utils.asMediaItem
import app.exmusic.exilonium.utils.completed
import app.exmusic.exilonium.utils.enqueue
import app.exmusic.exilonium.utils.forcePlayAtIndex
import app.exmusic.exilonium.utils.forcePlayFromBeginning
import app.exmusic.exilonium.utils.hapticCombinedClickable
import app.exmusic.exilonium.utils.launchYouTubeMusic
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performThresholdHaptic
import app.exmusic.exilonium.utils.playingSong
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.toast
import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.models.bodies.BrowseBody
import app.exmusic.providers.innertube.requests.playlistPage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun LocalPlaylistSongs(
    playlist: Playlist,
    songs: ImmutableList<Song>,
    onDelete: () -> Unit,
    thumbnailContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) = LayoutWithAdaptiveThumbnail(
    thumbnailContent = thumbnailContent,
    modifier = modifier
) {
    val (colorPalette) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val removedFromPlaylistText = stringResource(R.string.removed_from_playlist)
    val undoText = stringResource(R.string.undo)

    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (DataPreferences.autoSyncPlaylists) playlist.browseId?.let { browseId ->
            loading = true
            sync(playlist, browseId)
            loading = false
        }
    }

    val haptic = rememberHapticFeedback()
    // Reorder a local copy during drag and commit once on drop so Room updates can't yank rows.
    var localSongs by remember(playlist.id) { mutableStateOf<List<Song>?>(null) }
    var isDragging by remember(playlist.id) { mutableStateOf(false) }
    val displaySongs = localSongs ?: songs
    val latestSongs by rememberUpdatedState(songs)
    val latestDisplaySongs by rememberUpdatedState(displaySongs)

    LaunchedEffect(songs) {
        if (!isDragging) localSongs = null
    }
    LaunchedEffect(isDragging) {
        if (!isDragging && localSongs != null) {
            delay(COMMIT_WAIT_MS)
            localSongs = null
        }
    }

    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val current = localSongs ?: return@rememberReorderableLazyListState
        val fromIndex = current.indexOfFirst { it.id == from.key }
        val toIndex = current.indexOfFirst { it.id == to.key }
        if (fromIndex < 0 || toIndex < 0) return@rememberReorderableLazyListState
        localSongs = current.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }

    var isRenaming by rememberSaveable { mutableStateOf(false) }

    if (isRenaming) TextFieldDialog(
        hintText = stringResource(R.string.enter_playlist_name_prompt),
        initialTextInput = playlist.name,
        onDismiss = { isRenaming = false },
        onAccept = { text ->
            query {
                Database.update(playlist.copy(name = text))
            }
        }
    )

    var isDeleting by rememberSaveable { mutableStateOf(false) }

    if (isDeleting) ConfirmationDialog(
        text = stringResource(R.string.confirm_delete_playlist),
        onDismiss = { isDeleting = false },
        onConfirm = {
            query {
                Database.delete(playlist)
            }
            onDelete()
        }
    )

    val (currentMediaId, playing) = playingSong(binder)

    Box {
        LookaheadScope {
            LazyColumn(
                state = lazyListState,
                userScrollEnabled = !isDragging,
                contentPadding = LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                    .asPaddingValues(),
                modifier = Modifier
                    .background(colorPalette.screenBackground)
                    .fillMaxSize()
            ) {
                item(
                    key = "header",
                    contentType = 0
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Header(
                            title = playlist.name,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            SecondaryTextButton(
                                text = stringResource(R.string.enqueue),
                                enabled = songs.isNotEmpty(),
                                onClick = {
                                    binder?.player?.enqueue(songs.map { it.asMediaItem })
                                }
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            AnimatedVisibility(loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            }

                            PlaylistDownloadIcon(
                                songs = songs.map { it.asMediaItem }.toImmutableList()
                            )

                            HeaderIconButton(
                                icon = R.drawable.ellipsis_horizontal,
                                color = colorPalette.text,
                                onClick = {
                                    menuState.display {
                                        Menu {
                                            playlist.browseId?.let { browseId ->
                                                MenuEntry(
                                                    icon = R.drawable.sync,
                                                    text = stringResource(R.string.sync),
                                                    enabled = !loading,
                                                    onClick = {
                                                        menuState.hide()
                                                        coroutineScope.launch {
                                                            loading = true
                                                            sync(playlist, browseId)
                                                            loading = false
                                                        }
                                                    }
                                                )

                                                songs.firstOrNull()?.id?.let { firstSongId ->
                                                    MenuEntry(
                                                        icon = R.drawable.play,
                                                        text = stringResource(R.string.watch_playlist_on_youtube),
                                                        onClick = {
                                                            menuState.hide()
                                                            binder?.player?.pause()
                                                            uriHandler.openUri(
                                                                "https://youtube.com/watch?v=$firstSongId&list=${
                                                                    playlist.browseId.drop(2)
                                                                }"
                                                            )
                                                        }
                                                    )

                                                    val errorMessage =
                                                        stringResource(R.string.youtube_music_not_installed)
                                                    MenuEntry(
                                                        icon = R.drawable.musical_notes,
                                                        text = stringResource(R.string.open_in_youtube_music),
                                                        onClick = {
                                                            menuState.hide()
                                                            binder?.player?.pause()
                                                            if (
                                                                !launchYouTubeMusic(
                                                                    context = context,
                                                                    endpoint = "watch?v=$firstSongId&list=${
                                                                        playlist.browseId.drop(2)
                                                                    }"
                                                                )
                                                            ) {
                                                                context.toast(errorMessage)
                                                            }
                                                        }
                                                    )
                                                }
                                            }

                                            MenuEntry(
                                                icon = R.drawable.pencil,
                                                text = stringResource(R.string.rename),
                                                onClick = {
                                                    menuState.hide()
                                                    isRenaming = true
                                                }
                                            )

                                            MenuEntry(
                                                icon = R.drawable.trash,
                                                text = stringResource(R.string.delete),
                                                onClick = {
                                                    menuState.hide()
                                                    isDeleting = true
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        if (!isLandscape) thumbnailContent()
                    }
                }

                itemsIndexed(
                    items = displaySongs,
                    key = { _, song -> song.id },
                    contentType = { _, song -> song }
                ) { index, song ->
                    ReorderableItem(
                        state = reorderState,
                        key = song.id
                    ) { rowDragging ->
                        SongItem(
                            modifier = Modifier
                                .graphicsLayer {
                                    val s = if (rowDragging) 1.02f else 1f
                                    scaleX = s
                                    scaleY = s
                                }
                                .hapticCombinedClickable(
                                    onLongClick = {
                                        if (isDragging) return@hapticCombinedClickable
                                        menuState.display {
                                            InPlaylistMediaItemMenu(
                                                playlistId = playlist.id,
                                                positionInPlaylist = index,
                                                song = song,
                                                onDismiss = menuState::hide
                                            )
                                        }
                                    },
                                    onClick = {
                                        if (isDragging) return@hapticCombinedClickable
                                        binder?.stopRadio()
                                        binder?.player?.forcePlayAtIndex(
                                            items = songs.map { it.asMediaItem },
                                            index = index
                                        )
                                    }
                                )
                                // only the row being dragged needs a slab of its own, to hide the rows
                                // it travels over; the rest stay transparent so the aurora carries
                                // through the list the way it does on every other screen
                                .background(
                                    if (rowDragging) colorPalette.background0
                                    else colorPalette.screenBackground
                                ),
                            song = song,
                            thumbnailSize = Dimensions.thumbnails.song,
                            trailingContent = {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .draggableHandle(
                                            onDragStarted = {
                                                localSongs = latestDisplaySongs
                                                isDragging = true
                                                haptic.performConfirmHaptic()
                                            },
                                            onDragStopped = {
                                                isDragging = false
                                                haptic.performThresholdHaptic()
                                                val local = localSongs
                                                val live = latestSongs
                                                val fromIdx = live.indexOfFirst { it.id == song.id }
                                                val toIdx = local?.indexOfFirst { it.id == song.id } ?: -1
                                                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                                    transaction {
                                                        Database.move(playlist.id, fromIdx, toIdx)
                                                    }
                                                } else {
                                                    localSongs = null
                                                }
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
                            },
                            clip = true,
                            isPlaying = playing && currentMediaId == song.id,
                            onSwipeLeftSecondary = {
                                if (isDragging) return@SongItem
                                transaction {
                                    Database.move(playlist.id, index, Int.MAX_VALUE)
                                    Database.delete(SongPlaylistMap(song.id, playlist.id, Int.MAX_VALUE))
                                }
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = removedFromPlaylistText,
                                        actionLabel = undoText,
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        transaction {
                                            Database.insert(SongPlaylistMap(song.id, playlist.id, Int.MAX_VALUE))
                                            Database.move(playlist.id, Int.MAX_VALUE, index)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        val fabOffset by animateDpAsState(
            targetValue = if (snackbarHostState.currentSnackbarData != null) 88.dp else 0.dp,
            label = ""
        )

        ThemedSnackbarHost(hostState = snackbarHostState)

        FloatingActionsContainerWithScrollToTop(
            lazyListState = lazyListState,
            icon = R.drawable.shuffle,
            visible = !isDragging,
            modifier = Modifier.padding(bottom = fabOffset),
            onClick = {
                if (songs.isEmpty()) return@FloatingActionsContainerWithScrollToTop

                binder?.stopRadio()
                binder?.player?.forcePlayFromBeginning(
                    songs.shuffled().map { it.asMediaItem }
                )
            }
        )
    }
}

private const val COMMIT_WAIT_MS = 1_000L

private suspend fun sync(
    playlist: Playlist,
    browseId: String
) = runCatching {
    Innertube.playlistPage(
        BrowseBody(browseId = browseId)
    )?.completed()?.getOrNull()?.let { remotePlaylist ->
        transaction {
            Database.clearPlaylist(playlist.id)

            remotePlaylist.songsPage
                ?.items
                ?.map { it.asMediaItem }
                ?.onEach { Database.insert(it) }
                ?.mapIndexed { position, mediaItem ->
                    SongPlaylistMap(
                        songId = mediaItem.mediaId,
                        playlistId = playlist.id,
                        position = position
                    )
                }
                ?.let(Database::insertSongPlaylistMaps)
        }
    }
}.onFailure {
    if (it is CancellationException) throw it
    it.printStackTrace()
}
