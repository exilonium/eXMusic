package app.exmusic.exilonium.ui.screens.builtinplaylist

import android.text.format.DateUtils
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import app.exmusic.compose.persist.persistList
import app.exmusic.core.data.enums.BuiltInPlaylist
import app.exmusic.core.data.enums.SongSortBy
import app.exmusic.core.data.enums.SortOrder
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.utils.enumSaver
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerAwareWindowInsets
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Song
import app.exmusic.exilonium.preferences.DataPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.service.isLocal
import app.exmusic.exilonium.ui.components.LocalMenuState
import app.exmusic.exilonium.ui.components.screenBackground
import app.exmusic.exilonium.ui.components.themed.FloatingActionsContainerWithScrollToTop
import app.exmusic.exilonium.ui.components.themed.Header
import app.exmusic.exilonium.ui.components.themed.InHistoryMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.NonQueuedMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.SecondaryTextButton
import app.exmusic.exilonium.ui.components.themed.ValueSelectorDialog
import app.exmusic.exilonium.ui.items.SongItem
import app.exmusic.exilonium.ui.screens.home.HeaderSongSortBy
import app.exmusic.exilonium.utils.PlaylistDownloadIcon
import app.exmusic.exilonium.utils.asMediaItem
import app.exmusic.exilonium.utils.enqueue
import app.exmusic.exilonium.utils.forcePlayAtIndex
import app.exmusic.exilonium.utils.forcePlayFromBeginning
import app.exmusic.exilonium.utils.hapticCombinedClickable
import app.exmusic.exilonium.utils.playingSong
import app.exmusic.exilonium.utils.semiBold
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun BuiltInPlaylistSongs(
    builtInPlaylist: BuiltInPlaylist,
    modifier: Modifier = Modifier
) = with(DataPreferences) {
    val (colorPalette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val removedFromHistoryText = stringResource(R.string.removed_from_history)
    val undoText = stringResource(R.string.undo)

    var songs by persistList<Song>("${builtInPlaylist.name}/songs")
    var historySections by remember { mutableStateOf<Map<String, List<Song>>>(emptyMap()) }

    var sortBy by rememberSaveable(stateSaver = enumSaver()) { mutableStateOf(SongSortBy.DateAdded) }
    var sortOrder by rememberSaveable(stateSaver = enumSaver()) { mutableStateOf(SortOrder.Descending) }

    LaunchedEffect(binder, sortBy, sortOrder) {
        when (builtInPlaylist) {
            BuiltInPlaylist.Favorites -> Database.favorites(
                sortBy = sortBy,
                sortOrder = sortOrder
            )

            BuiltInPlaylist.Offline ->
                Database
                    .songsWithContentLength(
                        sortBy = sortBy,
                        sortOrder = sortOrder
                    )
                    .map { songs ->
                        songs.filter { binder?.isCached(it) ?: false }.map { it.song }
                    }

            BuiltInPlaylist.Top -> combine(
                flow = topListPeriodProperty.stateFlow,
                flow2 = topListLengthProperty.stateFlow
            ) { period, length -> period to length }.flatMapLatest { (period, length) ->
                if (period.duration == null) Database
                    .songsByPlayTimeDesc(limit = length)
                    .distinctUntilChanged()
                    .cancellable()
                else Database
                    .trending(
                        limit = length,
                        period = period.duration.inWholeMilliseconds
                    )
                    .distinctUntilChanged()
                    .cancellable()
            }

            BuiltInPlaylist.History -> Database.events().map { events ->
                val now = System.currentTimeMillis()
                historySections = events
                    .groupBy {
                        DateUtils.getRelativeTimeSpanString(
                            it.event.timestamp,
                            now,
                            DateUtils.DAY_IN_MILLIS
                        ).toString()
                    }
                    .mapValues { (_, bucket) -> bucket.map { it.song }.distinctBy { it.id } }
                events.map { it.song }.distinctBy { it.id }
            }
        }.collect { songs = it.toImmutableList() }
    }

    val lazyListState = rememberLazyListState()

    val (currentMediaId, playing) = playingSong(binder)

    val removeFromCache: (Song) -> Unit = { song ->
        binder?.cache?.removeResource(song.id)
        songs = songs.filterNot { it.id == song.id }.toImmutableList()
    }

    val removeFromHistory: (Song) -> Unit = { song ->
        query {
            val events = Database.eventsFor(song.id)
            Database.clearEventsFor(song.id)
            if (events.isNotEmpty()) {
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = removedFromHistoryText,
                        actionLabel = undoText,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        query { events.forEach(Database::insert) }
                    }
                }
            }
        }
    }

    Box(modifier = modifier) {
        LazyColumn(
            state = lazyListState,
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
                Header(
                    title = when (builtInPlaylist) {
                        BuiltInPlaylist.Favorites -> stringResource(R.string.favorites)

                        BuiltInPlaylist.Offline -> stringResource(R.string.offline)

                        BuiltInPlaylist.Top -> stringResource(
                            R.string.format_my_top_playlist,
                            topListLength
                        )

                        BuiltInPlaylist.History -> stringResource(R.string.history)
                    },
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    SecondaryTextButton(
                        text = stringResource(R.string.enqueue),
                        enabled = songs.isNotEmpty(),
                        onClick = {
                            binder?.player?.enqueue(songs.map(Song::asMediaItem))
                        }
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    if (builtInPlaylist != BuiltInPlaylist.Offline) PlaylistDownloadIcon(
                        songs = songs.map(Song::asMediaItem).toImmutableList()
                    )

                    if (builtInPlaylist.sortable) HeaderSongSortBy(
                        sortBy = sortBy,
                        setSortBy = { sortBy = it },
                        sortOrder = sortOrder,
                        setSortOrder = { sortOrder = it }
                    )

                    if (builtInPlaylist == BuiltInPlaylist.Top) {
                        var dialogShowing by rememberSaveable { mutableStateOf(false) }

                        SecondaryTextButton(
                            text = topListPeriod.displayName(),
                            onClick = { dialogShowing = true }
                        )

                        if (dialogShowing) ValueSelectorDialog(
                            onDismiss = { dialogShowing = false },
                            title = stringResource(
                                R.string.format_view_top_of_header,
                                topListLength
                            ),
                            selectedValue = topListPeriod,
                            values = DataPreferences.TopListPeriod.entries.toImmutableList(),
                            onValueSelect = { topListPeriod = it },
                            valueText = { it.displayName() }
                        )
                    }
                }
            }

            val sections = if (builtInPlaylist == BuiltInPlaylist.History) historySections else mapOf("" to songs)
            sections.forEach { (sectionTitle, sectionSongs) ->
                if (sectionTitle.isNotEmpty()) {
                    item(key = "header_$sectionTitle", contentType = "section_header") {
                        BasicText(
                            text = sectionTitle,
                            style = typography.m.semiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }

                itemsIndexed(
                    items = sectionSongs,
                    key = { _, song -> "${sectionTitle}_${song.id}" },
                    contentType = { _, song -> song }
                ) { index, song ->
                    SongItem(
                        modifier = Modifier
                            .animateItem()
                            .hapticCombinedClickable(
                                onLongClick = {
                                    menuState.display {
                                        when (builtInPlaylist) {
                                            BuiltInPlaylist.Offline -> InHistoryMediaItemMenu(
                                                song = song,
                                                onDismiss = menuState::hide,
                                                onRemoveFromCache = if (!song.isLocal) {
                                                    { removeFromCache(song) }
                                                } else null
                                            )

                                            BuiltInPlaylist.History -> NonQueuedMediaItemMenu(
                                                mediaItem = song.asMediaItem,
                                                onDismiss = menuState::hide,
                                                onRemoveFromHistory = { removeFromHistory(song) }
                                            )

                                            BuiltInPlaylist.Favorites,
                                            BuiltInPlaylist.Top -> NonQueuedMediaItemMenu(
                                                mediaItem = song.asMediaItem,
                                                onDismiss = menuState::hide
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(
                                        items = sectionSongs.map(Song::asMediaItem),
                                        index = index
                                    )
                                }
                            )
                            .animateItem(),
                        song = song,
                        index = if (builtInPlaylist == BuiltInPlaylist.Top) index else null,
                        thumbnailSize = Dimensions.thumbnails.song,
                        isPlaying = playing && currentMediaId == song.id,
                        onSwipeLeftSecondary = when (builtInPlaylist) {
                            BuiltInPlaylist.History -> {
                                { removeFromHistory(song) }
                            }

                            BuiltInPlaylist.Offline -> if (!song.isLocal) {
                                { removeFromCache(song) }
                            } else null

                            else -> null
                        }
                    )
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
            modifier = Modifier.padding(bottom = fabOffset),
            onClick = {
                if (songs.isEmpty()) return@FloatingActionsContainerWithScrollToTop
                binder?.stopRadio()
                binder?.player?.forcePlayFromBeginning(
                    songs.shuffled().map(Song::asMediaItem)
                )
            }
        )
    }
}

@Composable
internal fun BoxScope.ThemedSnackbarHost(hostState: SnackbarHostState) {
    val (colorPalette, _, _, thumbnailShape) = LocalAppearance.current

    SnackbarHost(
        hostState = hostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(
                LocalPlayerAwareWindowInsets.current
                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    .asPaddingValues()
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) { data ->
        Snackbar(
            snackbarData = data,
            shape = thumbnailShape,
            containerColor = colorPalette.background2,
            contentColor = colorPalette.text,
            actionColor = colorPalette.accent
        )
    }
}
