package app.exmusic.exilonium.ui.components.themed

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Left
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Right
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import app.exmusic.core.data.enums.PlaylistSortBy
import app.exmusic.core.data.enums.SortOrder
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.favoritesIcon
import app.exmusic.core.ui.utils.px
import app.exmusic.core.ui.utils.roundedShape
import app.exmusic.core.ui.utils.songBundle
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Info
import app.exmusic.exilonium.models.Playlist
import app.exmusic.exilonium.models.Song
import app.exmusic.exilonium.models.SongPlaylistMap
import app.exmusic.exilonium.query
import app.exmusic.exilonium.service.PrecacheService
import app.exmusic.exilonium.service.isLocal
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.ui.items.SongItem
import app.exmusic.exilonium.ui.screens.albumRoute
import app.exmusic.exilonium.ui.screens.artistRoute
import app.exmusic.exilonium.ui.screens.home.HideSongDialog
import app.exmusic.exilonium.utils.addNext
import app.exmusic.exilonium.utils.asMediaItem
import app.exmusic.exilonium.utils.enqueue
import app.exmusic.exilonium.utils.forcePlay
import app.exmusic.exilonium.utils.formatAsDuration
import app.exmusic.exilonium.utils.isCached
import app.exmusic.exilonium.utils.launchYouTubeMusic
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.toast
import app.exmusic.providers.innertube.models.NavigationEndpoint
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InHistoryMediaItemMenu(
    onDismiss: () -> Unit,
    song: Song,
    modifier: Modifier = Modifier,
    onRemoveFromCache: (() -> Unit)? = null
) {
    var isHiding by rememberSaveable { mutableStateOf(false) }

    if (isHiding) HideSongDialog(
        song = song,
        onDismiss = { isHiding = false },
        onConfirm = onDismiss
    )

    InHistoryMediaItemMenu(
        onDismiss = onDismiss,
        song = song,
        onHideFromDatabase = { isHiding = true },
        onRemoveFromCache = onRemoveFromCache,
        modifier = modifier
    )
}

@Composable
fun InHistoryMediaItemMenu(
    onDismiss: () -> Unit,
    song: Song,
    onHideFromDatabase: () -> Unit,
    modifier: Modifier = Modifier,
    onRemoveFromCache: (() -> Unit)? = null
) = NonQueuedMediaItemMenu(
    mediaItem = song.asMediaItem,
    onDismiss = onDismiss,
    onHideFromDatabase = onHideFromDatabase,
    onRemoveFromCache = onRemoveFromCache,
    modifier = modifier
)

@Composable
fun InPlaylistMediaItemMenu(
    onDismiss: () -> Unit,
    playlistId: Long,
    positionInPlaylist: Int,
    song: Song,
    modifier: Modifier = Modifier
) = NonQueuedMediaItemMenu(
    mediaItem = song.asMediaItem,
    onDismiss = onDismiss,
    onRemoveFromPlaylist = {
        transaction {
            Database.move(playlistId, positionInPlaylist, Int.MAX_VALUE)
            Database.delete(SongPlaylistMap(song.id, playlistId, Int.MAX_VALUE))
        }
    },
    modifier = modifier
)

@Composable
fun NonQueuedMediaItemMenu(
    onDismiss: () -> Unit,
    mediaItem: MediaItem,
    modifier: Modifier = Modifier,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onHideFromDatabase: (() -> Unit)? = null,
    onRemoveFromQuickPicks: (() -> Unit)? = null,
    onRemoveFromCache: (() -> Unit)? = null,
    onRemoveFromHistory: (() -> Unit)? = null
) {
    val binder = LocalPlayerServiceBinder.current

    BaseMediaItemMenu(
        mediaItem = mediaItem,
        onDismiss = onDismiss,
        onStartRadio = {
            binder?.stopRadio()
            binder?.player?.forcePlay(mediaItem)
            binder?.setupRadio(
                NavigationEndpoint.Endpoint.Watch(
                    videoId = mediaItem.mediaId,
                    playlistId = mediaItem.mediaMetadata.extras?.getString("playlistId")
                )
            )
        },
        onPlayNext = { binder?.player?.addNext(mediaItem) },
        onEnqueue = { binder?.player?.enqueue(mediaItem) },
        onRemoveFromPlaylist = onRemoveFromPlaylist,
        onHideFromDatabase = onHideFromDatabase,
        onRemoveFromQuickPicks = onRemoveFromQuickPicks,
        onRemoveFromCache = onRemoveFromCache,
        onRemoveFromHistory = onRemoveFromHistory,
        modifier = modifier
    )
}

@Composable
fun QueuedMediaItemMenu(
    onDismiss: () -> Unit,
    mediaItem: MediaItem,
    indexInQueue: Int?,
    modifier: Modifier = Modifier
) {
    val binder = LocalPlayerServiceBinder.current

    BaseMediaItemMenu(
        mediaItem = mediaItem,
        onDismiss = onDismiss,
        onRemoveFromQueue = indexInQueue?.let { index -> { binder?.player?.removeMediaItem(index) } },
        modifier = modifier
    )
}

@Composable
fun BaseMediaItemMenu(
    onDismiss: () -> Unit,
    mediaItem: MediaItem,
    modifier: Modifier = Modifier,
    onGoToEqualizer: (() -> Unit)? = null,
    onShowSleepTimer: (() -> Unit)? = null,
    onStartRadio: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onEnqueue: (() -> Unit)? = null,
    onRemoveFromQueue: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onHideFromDatabase: (() -> Unit)? = null,
    onRemoveFromQuickPicks: (() -> Unit)? = null,
    onRemoveFromCache: (() -> Unit)? = null,
    onRemoveFromHistory: (() -> Unit)? = null,
    onShowSpeedDialog: (() -> Unit)? = null,
    onShowNormalizationDialog: (() -> Unit)? = null
) {
    val context = LocalContext.current

    MediaItemMenu(
        mediaItem = mediaItem,
        onDismiss = onDismiss,
        onGoToEqualizer = onGoToEqualizer,
        onShowSleepTimer = onShowSleepTimer,
        onStartRadio = onStartRadio,
        onPlayNext = onPlayNext,
        onEnqueue = onEnqueue,
        onAddToPlaylist = { playlist, position ->
            transaction {
                Database.insert(mediaItem)
                Database.insert(
                    SongPlaylistMap(
                        songId = mediaItem.mediaId,
                        playlistId = Database.insert(playlist).takeIf { it != -1L } ?: playlist.id,
                        position = position
                    )
                )
            }
        },
        onHideFromDatabase = onHideFromDatabase,
        onRemoveFromPlaylist = onRemoveFromPlaylist,
        onRemoveFromQueue = onRemoveFromQueue,
        onGoToAlbum = albumRoute::global,
        onGoToArtist = artistRoute::global,
        onShare = {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "https://music.youtube.com/watch?v=${mediaItem.mediaId}"
                )
            }

            context.startActivity(Intent.createChooser(sendIntent, null))
        },
        onRemoveFromQuickPicks = onRemoveFromQuickPicks,
        onRemoveFromCache = onRemoveFromCache,
        onRemoveFromHistory = onRemoveFromHistory,
        onShowSpeedDialog = onShowSpeedDialog,
        onShowNormalizationDialog = onShowNormalizationDialog,
        modifier = modifier
    )
}

@Composable
fun MediaItemMenu(
    mediaItem: MediaItem,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    onGoToEqualizer: (() -> Unit)? = null,
    onShowSleepTimer: (() -> Unit)? = null,
    onStartRadio: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onEnqueue: (() -> Unit)? = null,
    onHideFromDatabase: (() -> Unit)? = null,
    onRemoveFromQueue: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onAddToPlaylist: ((Playlist, Int) -> Unit)? = null,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
    onRemoveFromQuickPicks: (() -> Unit)? = null,
    onRemoveFromCache: (() -> Unit)? = null,
    onRemoveFromHistory: (() -> Unit)? = null,
    onShowSpeedDialog: (() -> Unit)? = null,
    onShowNormalizationDialog: (() -> Unit)? = null
) {
    val (colorPalette, typography) = LocalAppearance.current
    val density = LocalDensity.current
    val uriHandler = LocalUriHandler.current
    val binder = LocalPlayerServiceBinder.current
    val context = LocalContext.current

    val isLocal by remember { derivedStateOf { mediaItem.isLocal } }

    var isViewingPlaylists by remember { mutableStateOf(false) }
    var height by remember { mutableStateOf(0.dp) }
    var likedAt by remember { mutableStateOf<Long?>(null) }
    var isBlacklisted by remember { mutableStateOf(false) }

    val extras = remember(mediaItem) { mediaItem.mediaMetadata.extras?.songBundle }

    var albumInfo by remember {
        mutableStateOf(
            extras?.albumId?.let {
                Info(id = it, name = null)
            }
        )
    }

    var artistsInfo by remember {
        mutableStateOf(
            extras?.artistNames?.let { names ->
                extras.artistIds?.let { ids ->
                    names.zip(ids) { name, id -> Info(id, name) }
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            if (albumInfo == null) albumInfo = Database.songAlbumInfo(mediaItem.mediaId)
            if (artistsInfo == null) artistsInfo = Database.songArtistInfo(mediaItem.mediaId)

            launch {
                Database
                    .likedAt(mediaItem.mediaId)
                    .collect { likedAt = it }
            }
            launch {
                Database
                    .blacklisted(mediaItem.mediaId)
                    .collect { isBlacklisted = it }
            }
        }
    }

    AnimatedContent(
        targetState = isViewingPlaylists,
        transitionSpec = {
            val animationSpec = tween<IntOffset>(400)
            val slideDirection = if (targetState) Left else Right

            slideIntoContainer(slideDirection, animationSpec) togetherWith
                slideOutOfContainer(slideDirection, animationSpec)
        },
        label = ""
    ) { currentIsViewingPlaylists ->
        if (currentIsViewingPlaylists) {
            val playlistPreviews by remember {
                Database.playlistPreviews(
                    sortBy = PlaylistSortBy.DateAdded,
                    sortOrder = SortOrder.Descending
                )
            }.collectAsState(initial = emptyList(), context = Dispatchers.IO)

            var isCreatingNewPlaylist by rememberSaveable { mutableStateOf(false) }

            if (isCreatingNewPlaylist && onAddToPlaylist != null) TextFieldDialog(
                hintText = stringResource(R.string.enter_playlist_name_prompt),
                onDismiss = { isCreatingNewPlaylist = false },
                onAccept = { text ->
                    onDismiss()
                    onAddToPlaylist(Playlist(name = text), 0)
                }
            )

            BackHandler { isViewingPlaylists = false }

            Menu(modifier = modifier.requiredHeight(height)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { isViewingPlaylists = false },
                        icon = R.drawable.chevron_back,
                        color = colorPalette.textSecondary,
                        modifier = Modifier
                            .padding(all = 4.dp)
                            .size(20.dp)
                    )

                    if (onAddToPlaylist != null) SecondaryTextButton(
                        text = stringResource(R.string.new_playlist),
                        onClick = { isCreatingNewPlaylist = true },
                        alternative = true
                    )
                }

                onAddToPlaylist?.let { onAddToPlaylist ->
                    MenuGroupedList(
                        items = playlistPreviews.map { playlistPreview ->
                            MenuGroupedItem(
                                icon = R.drawable.playlist,
                                text = playlistPreview.playlist.name,
                                secondaryText = pluralStringResource(
                                    id = R.plurals.song_count_plural,
                                    count = playlistPreview.songCount,
                                    playlistPreview.songCount
                                ),
                                onClick = {
                                    onDismiss()
                                    onAddToPlaylist(playlistPreview.playlist, playlistPreview.songCount)
                                }
                            )
                        }.toImmutableList(),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        } else Menu(
            modifier = modifier.onPlaced {
                height = it.size.height.px.dp(density)
            }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 12.dp)
            ) {
                SongItem(
                    song = mediaItem,
                    thumbnailSize = Dimensions.thumbnails.song,
                    modifier = Modifier.weight(1f),
                    showDuration = false,
                    enableSwipe = false
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        icon = if (likedAt == null) R.drawable.heart_outline else R.drawable.heart,
                        color = colorPalette.favoritesIcon,
                        onClick = {
                            query {
                                if (
                                    Database.like(
                                        songId = mediaItem.mediaId,
                                        likedAt = if (likedAt == null) System.currentTimeMillis() else null
                                    ) != 0
                                ) return@query

                                Database.insert(mediaItem, Song::toggleLike)
                            }
                        },
                        modifier = Modifier
                            .padding(all = 4.dp)
                            .size(18.dp)
                    )

                    if (!isLocal) IconButton(
                        icon = R.drawable.share_social,
                        color = colorPalette.text,
                        onClick = {
                            onDismiss()
                            onShare()
                        },
                        modifier = Modifier
                            .padding(all = 4.dp)
                            .size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            var isShowingSleepTimerDialog by remember { mutableStateOf(false) }
            var sleepTimerMillisLeft by remember { mutableLongStateOf(0L) }
            val stopAfterSong: () -> Unit = {
                runCatching {
                    binder?.startSleepTimer(
                        binder.player.duration - binder.player.contentPosition
                    )
                }.let { }
                isShowingSleepTimerDialog = false
            }

            if (onShowSleepTimer != null) {
                LaunchedEffect(binder, binder?.sleepTimerMillisLeft) {
                    binder?.sleepTimerMillisLeft?.collectLatest {
                        sleepTimerMillisLeft = it ?: 0L
                    } ?: run { sleepTimerMillisLeft = 0L }
                }

                if (isShowingSleepTimerDialog) {
                    if (sleepTimerMillisLeft == 0L) DefaultDialog(
                        onDismiss = { isShowingSleepTimerDialog = false }
                    ) {
                        var amount by remember { mutableIntStateOf(1) }

                        BasicText(
                            text = stringResource(R.string.set_sleep_timer),
                            style = typography.s.semiBold,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 24.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(
                                space = 16.dp,
                                alignment = Alignment.CenterHorizontally
                            ),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .alpha(if (amount <= 1) 0.5f else 1f)
                                    .clip(CircleShape)
                                    .clickable(enabled = amount > 1) { amount-- }
                                    .size(48.dp)
                                    .background(colorPalette.background0)
                            ) {
                                BasicText(
                                    text = "-",
                                    style = typography.xs.semiBold
                                )
                            }

                            Box(contentAlignment = Alignment.Center) {
                                BasicText(
                                    text = "88h 88m", // invisible placeholder, no need to localize
                                    style = typography.s.semiBold,
                                    modifier = Modifier.alpha(0f)
                                )
                                BasicText(
                                    text = "${stringResource(R.string.format_hours, amount / 6)} ${
                                        stringResource(
                                            R.string.format_minutes,
                                            (amount % 6) * 10
                                        )
                                    }",
                                    style = typography.s.semiBold
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .alpha(if (amount >= 60) 0.5f else 1f)
                                    .clip(CircleShape)
                                    .clickable(enabled = amount < 60) { amount++ }
                                    .size(48.dp)
                                    .background(colorPalette.background0)
                            ) {
                                BasicText(
                                    text = "+",
                                    style = typography.xs.semiBold
                                )
                            }
                        }

                        SecondaryTextButton(
                            text = stringResource(R.string.sleep_timer_until_song_end),
                            onClick = stopAfterSong,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DialogTextButton(
                                text = stringResource(R.string.cancel),
                                onClick = { isShowingSleepTimerDialog = false }
                            )

                            DialogTextButton(
                                text = stringResource(R.string.set),
                                enabled = amount > 0,
                                primary = true,
                                onClick = {
                                    binder?.startSleepTimer(amount * 10 * 60 * 1000L)
                                    isShowingSleepTimerDialog = false
                                }
                            )
                        }
                    } else ConfirmationDialog(
                        text = stringResource(R.string.stop_sleep_timer_prompt),
                        cancelText = stringResource(R.string.no),
                        confirmText = stringResource(R.string.stop),
                        onDismiss = { isShowingSleepTimerDialog = false },
                        onConfirm = { binder?.cancelSleepTimer() }
                    )
                }
            }

            val queueActions = buildList {
                onPlayNext?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.play_skip_forward,
                            text = stringResource(R.string.play_next),
                            onClick = {
                                onDismiss()
                                onPlayNext()
                            }
                        )
                    )
                }
                onEnqueue?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.enqueue,
                            text = stringResource(R.string.enqueue),
                            onClick = {
                                onDismiss()
                                onEnqueue()
                            }
                        )
                    )
                }
                if (!isLocal) onStartRadio?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.radio,
                            text = stringResource(R.string.start_radio),
                            onClick = {
                                onDismiss()
                                onStartRadio()
                            }
                        )
                    )
                }
                onAddToPlaylist?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.playlist,
                            text = stringResource(R.string.add_to_playlist),
                            onClick = { isViewingPlaylists = true },
                            trailingContent = {
                                Image(
                                    painter = painterResource(R.drawable.chevron_forward),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    )
                }
            }

            val heroActions = if (queueActions.size >= 2) queueActions.take(2) else emptyList()
            val remainingQueueActions = if (heroActions.isNotEmpty()) queueActions.drop(2) else queueActions

            if (heroActions.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 20.dp)
                ) {
                    heroActions.forEach { action ->
                        MenuActionCard(
                            icon = action.icon,
                            title = action.text,
                            onClick = action.onClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            val playbackGroup = buildList {
                addAll(remainingQueueActions)
                onGoToEqualizer?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.equalizer,
                            text = stringResource(R.string.equalizer),
                            onClick = {
                                onDismiss()
                                onGoToEqualizer()
                            }
                        )
                    )
                }
                onShowSpeedDialog?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.speed,
                            text = stringResource(R.string.playback_settings),
                            onClick = {
                                onDismiss()
                                onShowSpeedDialog()
                            }
                        )
                    )
                }
                onShowNormalizationDialog?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.volume_up,
                            text = stringResource(R.string.volume_boost),
                            onClick = {
                                onDismiss()
                                onShowNormalizationDialog()
                            }
                        )
                    )
                }
                onShowSleepTimer?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.alarm,
                            text = stringResource(R.string.sleep_timer),
                            onClick = { isShowingSleepTimerDialog = true },
                            onLongClick = stopAfterSong,
                            trailingContent = {
                                AnimatedVisibility(
                                    visible = sleepTimerMillisLeft != 0L,
                                    label = "",
                                    enter = fadeIn() + expandIn(),
                                    exit = fadeOut() + shrinkOut()
                                ) {
                                    BasicText(
                                        text = stringResource(
                                            R.string.format_time_left,
                                            formatAsDuration(sleepTimerMillisLeft)
                                        ),
                                        style = typography.xxs.medium,
                                        modifier = Modifier
                                            .background(
                                                color = colorPalette.background0,
                                                shape = 16.dp.roundedShape
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .animateContentSize()
                                    )
                                }
                            }
                        )
                    )
                }
            }

            val errorMsg = stringResource(R.string.youtube_music_not_installed)
            val navigationGroup = if (isLocal) emptyList() else buildList {
                onGoToAlbum?.let {
                    albumInfo?.let { (id) ->
                        add(
                            MenuGroupedItem(
                                icon = R.drawable.disc,
                                text = stringResource(R.string.go_to_album),
                                onClick = {
                                    onDismiss()
                                    onGoToAlbum(id)
                                }
                            )
                        )
                    }
                }
                onGoToArtist?.let {
                    artistsInfo?.forEach { (id, name) ->
                        name?.let {
                            add(
                                MenuGroupedItem(
                                    icon = R.drawable.person,
                                    text = stringResource(R.string.format_go_to_artist, name),
                                    onClick = {
                                        onDismiss()
                                        onGoToArtist(id)
                                    }
                                )
                            )
                        }
                    }
                }
                add(
                    MenuGroupedItem(
                        icon = R.drawable.play,
                        text = stringResource(R.string.watch_on_youtube),
                        onClick = {
                            onDismiss()
                            binder?.player?.pause()
                            uriHandler.openUri("https://youtube.com/watch?v=${mediaItem.mediaId}")
                        }
                    )
                )
                add(
                    MenuGroupedItem(
                        icon = R.drawable.musical_notes,
                        text = stringResource(R.string.open_in_youtube_music),
                        onClick = {
                            onDismiss()
                            binder?.player?.pause()
                            if (!launchYouTubeMusic(context, "watch?v=${mediaItem.mediaId}")) {
                                context.toast(errorMsg)
                            }
                        }
                    )
                )
            }

            val libraryGroup = buildList {
                if (!isLocal && !isCached(mediaItem.mediaId)) {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.download,
                            text = stringResource(R.string.pre_cache),
                            onClick = {
                                onDismiss()
                                runCatching {
                                    PrecacheService.scheduleCache(
                                        context = context.applicationContext,
                                        mediaItem = mediaItem
                                    )
                                }.exceptionOrNull()?.printStackTrace()
                            }
                        )
                    )
                }
                if (!mediaItem.isLocal) {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.remove_circle_outline,
                            text = if (isBlacklisted) stringResource(R.string.remove_from_blacklist)
                            else stringResource(R.string.add_to_blacklist),
                            onClick = {
                                transaction {
                                    Database.insert(mediaItem)
                                    Database.toggleBlacklist(mediaItem.mediaId)
                                }
                            }
                        )
                    )
                }
                onRemoveFromQueue?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.trash,
                            text = stringResource(R.string.remove_from_queue),
                            onClick = {
                                onDismiss()
                                onRemoveFromQueue()
                            }
                        )
                    )
                }
                onRemoveFromPlaylist?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.trash,
                            text = stringResource(R.string.remove_from_playlist),
                            onClick = {
                                onDismiss()
                                onRemoveFromPlaylist()
                            }
                        )
                    )
                }
                if (!isLocal) onHideFromDatabase?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.trash,
                            text = stringResource(R.string.hide),
                            onClick = onHideFromDatabase
                        )
                    )
                }
                if (!isLocal) onRemoveFromQuickPicks?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.trash,
                            text = stringResource(R.string.hide_from_quick_picks),
                            onClick = {
                                onDismiss()
                                onRemoveFromQuickPicks()
                            }
                        )
                    )
                }
                onRemoveFromCache?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.trash,
                            text = stringResource(R.string.remove_from_cache),
                            onClick = {
                                onDismiss()
                                onRemoveFromCache()
                            }
                        )
                    )
                }
                onRemoveFromHistory?.let {
                    add(
                        MenuGroupedItem(
                            icon = R.drawable.trash,
                            text = stringResource(R.string.remove_from_history),
                            onClick = {
                                onDismiss()
                                onRemoveFromHistory()
                            }
                        )
                    )
                }
            }

            listOf(playbackGroup, navigationGroup, libraryGroup)
                .filter { it.isNotEmpty() }
                .forEachIndexed { index, group ->
                    if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                    MenuGroupedList(items = group.toImmutableList())
                }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
