package app.exmusic.exilonium.ui.screens.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.compose.ui.util.lerp
import app.exmusic.compose.persist.persist
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.shimmer
import app.exmusic.core.ui.utils.isLandscape
import app.exmusic.core.ui.utils.px
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerAwareWindowInsets
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Song
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.preferences.DataPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.ui.components.FadingRow
import app.exmusic.exilonium.ui.components.LocalMenuState
import app.exmusic.exilonium.ui.components.ShimmerHost
import app.exmusic.exilonium.ui.components.screenBackground
import app.exmusic.exilonium.ui.components.themed.FloatingActionsContainerWithScrollToTop
import app.exmusic.exilonium.ui.components.themed.Header
import app.exmusic.exilonium.ui.components.themed.HeaderIconButton
import app.exmusic.exilonium.ui.components.themed.NonQueuedMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.SecondaryTextButton
import app.exmusic.exilonium.ui.components.themed.TextPlaceholder
import app.exmusic.exilonium.ui.items.AlbumItem
import app.exmusic.exilonium.ui.items.AlbumItemPlaceholder
import app.exmusic.exilonium.ui.items.ArtistItem
import app.exmusic.exilonium.ui.items.ArtistItemPlaceholder
import app.exmusic.exilonium.ui.items.PlaylistItem
import app.exmusic.exilonium.ui.items.PlaylistItemPlaceholder
import app.exmusic.exilonium.ui.items.SongItem
import app.exmusic.exilonium.ui.items.SongItemPlaceholder
import app.exmusic.exilonium.ui.screens.Route
import app.exmusic.exilonium.utils.asMediaItem
import app.exmusic.exilonium.utils.center
import app.exmusic.exilonium.utils.color
import app.exmusic.exilonium.utils.forcePlay
import app.exmusic.exilonium.utils.forcePlayAtIndex
import app.exmusic.exilonium.utils.forcePlayFromBeginning
import app.exmusic.exilonium.utils.hapticCombinedClickable
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.playingSong
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.rememberSnapLayoutInfo
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.storeRelatedPage
import app.exmusic.exilonium.utils.thumbnail
import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.models.NavigationEndpoint
import app.exmusic.providers.innertube.models.bodies.ContinuationBody
import app.exmusic.providers.innertube.requests.discoverPage
import app.exmusic.providers.innertube.requests.homePage
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private const val QUICK_PICKS_SIZE = 24
private const val SPEED_DIAL_SIZE = 27
private const val SPEED_DIAL_PAGE_SIZE = 9
private const val SPEED_DIAL_COLUMNS = 3
private const val DEFAULT_SEED_ID = "J7p4bzqLvCw"

private val defaultSeed = Song(
    id = DEFAULT_SEED_ID,
    title = "Blinding Lights",
    artistsText = "The Weeknd",
    durationText = null,
    thumbnailUrl = null
)

private val Innertube.RelatedPage.isEmpty
    get() = songs.isNullOrEmpty() &&
        albums.isNullOrEmpty() &&
        artists.isNullOrEmpty() &&
        playlists.isNullOrEmpty()

private fun Innertube.SongItem.asSong(): Song = Song(
    id = key,
    title = info?.name.orEmpty(),
    artistsText = authors?.joinToString("") { it.name.orEmpty() },
    durationText = durationText,
    thumbnailUrl = thumbnail?.url,
    explicit = explicit
)

private suspend fun fetchExpandedHomeFeed(): Innertube.FeedPage? {
    val firstPage = Innertube.homePage()?.getOrNull() ?: return null
    val continuation = firstPage.continuation ?: return firstPage
    val nextPage = Innertube.homePage(ContinuationBody(continuation = continuation))?.getOrNull()
    return if (nextPage == null) {
        firstPage
    } else {
        firstPage.copy(
            sections = (firstPage.sections + nextPage.sections).distinctBy { it.title to it.strapline },
            continuation = nextPage.continuation
        )
    }
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Route
@Composable
fun QuickPicks(
    onAlbumClick: (Innertube.AlbumItem) -> Unit,
    onArtistClick: (Innertube.ArtistItem) -> Unit,
    onPlaylistClick: (Innertube.PlaylistItem) -> Unit,
    onMoodClick: (Innertube.Mood.Item) -> Unit,
    onNewReleaseAlbumClick: (String) -> Unit,
    onMoreMoodsClick: () -> Unit,
    onMoreAlbumsClick: () -> Unit,
    onBrowsePlaylistClick: (String) -> Unit,
    onSearchClick: () -> Unit
) {
    val (colorPalette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val haptic = rememberHapticFeedback()

    var seed by persist<Song?>("home/quickPicksSeed")
    var picks by persist<List<Song>?>("home/quickPicks")
    var trendingSongs by persist<List<Song>?>("home/speedDialTrending")
    var relatedPage by persist<Innertube.RelatedPage?>("home/relatedPage")
    var feedPage by persist<Innertube.FeedPage?>("home/feedPage")
    var discoverPage by persist<Result<Innertube.DiscoverPage>>("home/discovery")
    var failed by persist("home/quickPicksFailed", false)
    var settled by persist("home/quickPicksSettled", false)
    var removedSongIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var refreshNonce by rememberSaveable { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(refreshNonce) {
        val isRefresh = refreshNonce > 0
        if (isRefresh) refreshing = true

        withContext(Dispatchers.IO) {
            try {
                val cached = DataPreferences.cachedQuickPicks
                if (relatedPage == null && !cached.isEmpty) relatedPage = cached

                val latestEventSong = Database.events().first().firstOrNull()?.song ?: defaultSeed
                val seedSong = if (isRefresh) {
                    (picks.orEmpty() + trendingSongs.orEmpty())
                        .filterNot { it.id == seed?.id }
                        .randomOrNull() ?: latestEventSong
                } else {
                    latestEventSong
                }
                val seedChanged = seedSong.id != seed?.id
                seed = seedSong

                val seedItem = seedSong.asMediaItem
                val known = runCatching { Database.relatedSongsCount(seedItem.mediaId) }.getOrDefault(0)
                val needsRelated = isRefresh || known == 0 || seedChanged || relatedPage == null ||
                    relatedPage!!.isEmpty
                val needsFeed = isRefresh || feedPage == null || feedPage!!.sections.isEmpty()
                val needsDiscover = isRefresh || discoverPage?.isSuccess != true

                coroutineScope {
                    val relatedDeferred = if (needsRelated) async { storeRelatedPage(seedItem) } else null
                    val feedDeferred = if (needsFeed) async { fetchExpandedHomeFeed() } else null
                    val discoverDeferred = if (needsDiscover) async { Innertube.discoverPage() } else null

                    relatedDeferred?.await()?.getOrNull()?.let { page ->
                        if (!page.isEmpty) {
                            relatedPage = page
                            DataPreferences.cachedQuickPicks = page
                            failed = false
                        }
                    } ?: run {
                        if (needsRelated) failed = relatedPage == null
                    }

                    feedDeferred?.await()?.let { page ->
                        if (page.sections.isNotEmpty()) feedPage = page
                    }

                    discoverDeferred?.await()?.let { page ->
                        discoverPage = page
                    }
                }
            } finally {
                settled = true
                refreshing = false
            }
        }
    }

    // Feed Quick Picks and Speed Dial from the local library (plays, rotation, forgotten favourites)
    LaunchedEffect(Unit) {
        combine(
            Database.quickPicks(),
            Database.forgottenFavorites()
        ) { related, forgotten -> (related + forgotten).distinctBy { it.id } }.collect { songs ->
            picks = songs
                .filterNot { AppearancePreferences.hideExplicit && it.explicit }
                .take(QUICK_PICKS_SIZE)
        }
    }

    LaunchedEffect(Unit) {
        Database.trending(limit = SPEED_DIAL_SIZE).collect { songs ->
            trendingSongs = songs.filterNot { AppearancePreferences.hideExplicit && it.explicit }
        }
    }

    val scrollState = rememberScrollState()
    val quickPicksLazyGridState = rememberLazyGridState()
    val moodGridState = rememberLazyGridState()
    val endPaddingValues = windowInsets.only(WindowInsetsSides.End).asPaddingValues()

    val sectionTextModifier = Modifier
        .padding(horizontal = 16.dp)
        .padding(top = 24.dp, bottom = 8.dp)
        .padding(endPaddingValues)

    val (currentMediaId, playing) = playingSong(binder)

    BoxWithConstraints {
        val widthFactor = if (isLandscape && maxWidth * 0.475f >= 320.dp) 0.475f else 0.75f
        val snapLayoutInfoProvider = rememberSnapLayoutInfo(
            lazyGridState = quickPicksLazyGridState,
            positionInLayout = { layoutSize, itemSize ->
                layoutSize * widthFactor / 2f - itemSize / 2f
            }
        )
        val itemWidth = maxWidth * widthFactor

        val songs = remember(picks, relatedPage, AppearancePreferences.hideExplicit, removedSongIds, refreshNonce) {
            val local = picks.orEmpty()
                .filterNot { it.id in removedSongIds }
                .let { if (refreshNonce > 0) it.shuffled(kotlin.random.Random(refreshNonce)) else it }
            val remote = relatedPage?.songs.orEmpty()
                .map { it.asSong() }
                .filterNot { AppearancePreferences.hideExplicit && it.explicit }
                .filterNot { it.id in removedSongIds }

            if (local.isEmpty()) {
                remote.take(QUICK_PICKS_SIZE)
            } else if (refreshNonce > 0 && remote.isNotEmpty()) {
                val remoteHead = remote.take(QUICK_PICKS_SIZE / 2)
                val remoteIds = remoteHead.map { it.id }.toSet()
                (remoteHead + local.filterNot { it.id in remoteIds }).take(QUICK_PICKS_SIZE)
            } else {
                val localIds = local.map { it.id }.toSet()
                (local + remote.filterNot { it.id in localIds }).take(QUICK_PICKS_SIZE)
            }
        }

        val speedDialSongs = remember(trendingSongs, songs, refreshNonce) {
            (trendingSongs.orEmpty() + songs)
                .filterNot { AppearancePreferences.hideExplicit && it.explicit }
                .filterNot { it.id in removedSongIds }
                .distinctBy { it.id }
                .let { if (refreshNonce > 0) it.shuffled(kotlin.random.Random(refreshNonce + 1)) else it }
                .take(SPEED_DIAL_SIZE)
                .toImmutableList()
        }

        LaunchedEffect(songs) {
            if (songs.isNotEmpty()) quickPicksLazyGridState.scrollToItem(0)
        }

        val related = relatedPage
        val discover = discoverPage?.getOrNull()
        val homeShelves = feedPage?.sections.orEmpty()
        val loading = !settled && songs.isEmpty() && related == null && homeShelves.isEmpty() && discover == null

        val pullRefreshState = rememberPullToRefreshState()
        val railWidth = if (isLandscape) {
            Dimensions.navigationRail.widthLandscape
        } else {
            Dimensions.navigationRail.width
        }
        val pullDensity = LocalDensity.current
        val maxPullShiftPx = with(pullDensity) { 20.dp.toPx() }
        val topInsetPx = with(pullDensity) {
            windowInsets.asPaddingValues().calculateTopPadding().toPx() + 16.dp.toPx()
        }
        val indicatorHeightPx = with(pullDensity) { 56.dp.toPx() }
        val railHalfPx = with(pullDensity) { (railWidth / 2).roundToPx() }
        val pullFraction by animateFloatAsState(
            targetValue = if (refreshing) 1f else pullRefreshState.distanceFraction.coerceIn(0f, 1f),
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "pull_fraction"
        )

        PullToRefreshBox(
            state = pullRefreshState,
            isRefreshing = refreshing,
            onRefresh = {
                haptic.performTickHaptic()
                refreshNonce++
            },
            indicator = {
                if (pullFraction > 0.001f) {
                    val yOffset = lerp(-indicatorHeightPx, topInsetPx, pullFraction)
                    val indicatorModifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(-railHalfPx, yOffset.toInt()) }
                    if (refreshing) {
                        ContainedLoadingIndicator(
                            containerColor = colorPalette.background2,
                            indicatorColor = colorPalette.accent,
                            modifier = indicatorModifier
                        )
                    } else {
                        ContainedLoadingIndicator(
                            progress = { pullRefreshState.distanceFraction.coerceIn(0f, 1f) },
                            containerColor = colorPalette.background2,
                            indicatorColor = colorPalette.accent,
                            modifier = indicatorModifier
                        )
                    }
                }
            },
            modifier = Modifier
                .background(colorPalette.screenBackground)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = pullFraction * maxPullShiftPx }
                    .verticalScroll(scrollState)
                    .padding(windowInsets.only(WindowInsetsSides.Vertical).asPaddingValues())
            ) {
                Header(
                    title = stringResource(R.string.quick_picks),
                    modifier = Modifier.padding(endPaddingValues)
                ) {
                    if (songs.isNotEmpty()) {
                        SecondaryTextButton(
                            text = stringResource(R.string.play),
                            onClick = {
                                binder?.stopRadio()
                                binder?.player?.forcePlayFromBeginning(songs.map(Song::asMediaItem))
                            }
                        )
                    }
                }

                if (loading) {
                    QuickPicksPlaceholder(endPaddingValues = endPaddingValues)
                } else {
                    fun showQuickPickSongMenu(song: Song) {
                        menuState.display {
                            NonQueuedMediaItemMenu(
                                onDismiss = menuState::hide,
                                mediaItem = song.asMediaItem,
                                onRemoveFromQuickPicks = {
                                    query {
                                        Database.clearEventsFor(song.id)
                                        Database.clearRelatedSongsFor(song.id)
                                    }
                                    picks = picks?.filterNot { it.id == song.id }
                                    trendingSongs = trendingSongs?.filterNot { it.id == song.id }
                                    removedSongIds = removedSongIds + song.id
                                }
                            )
                        }
                    }

                    fun playRemoteSong(song: Innertube.SongItem) {
                        val mediaItem = song.asMediaItem
                        binder?.stopRadio()
                        binder?.player?.forcePlay(mediaItem)
                        binder?.setupRadio(NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId))
                    }

                    fun showRemoteSongMenu(song: Innertube.SongItem) {
                        menuState.display {
                            NonQueuedMediaItemMenu(
                                onDismiss = menuState::hide,
                                mediaItem = song.asMediaItem
                            )
                        }
                    }

                    if (songs.isNotEmpty()) {
                        LazyHorizontalGrid(
                            state = quickPicksLazyGridState,
                            rows = GridCells.Fixed(4),
                            flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
                            contentPadding = endPaddingValues,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((Dimensions.thumbnails.song + Dimensions.items.verticalPadding * 2) * 4)
                        ) {
                            items(
                                items = songs,
                                key = Song::id
                            ) { song ->
                                SongItem(
                                    song = song,
                                    thumbnailSize = Dimensions.thumbnails.song,
                                    enableSwipe = false,
                                    modifier = Modifier
                                        .hapticCombinedClickable(
                                            onLongClick = { showQuickPickSongMenu(song) },
                                            onClick = {
                                                val index = songs.indexOfFirst { it.id == song.id }
                                                binder?.stopRadio()
                                                binder?.player?.forcePlayAtIndex(
                                                    items = songs.map(Song::asMediaItem),
                                                    index = if (index >= 0) index else 0
                                                )
                                            }
                                        )
                                        .width(itemWidth),
                                    showDuration = false,
                                    isPlaying = playing && currentMediaId == song.id
                                )
                            }
                        }
                    }

                    if (speedDialSongs.isNotEmpty()) {
                        SpeedDialSection(
                            songs = speedDialSongs,
                            currentMediaId = currentMediaId,
                            playing = playing,
                            endPaddingValues = endPaddingValues,
                            onPlayAtIndex = { index ->
                                binder?.stopRadio()
                                binder?.player?.forcePlayAtIndex(
                                    items = speedDialSongs.map(Song::asMediaItem),
                                    index = index
                                )
                            },
                            onRandomClick = {
                                val randomIndex = speedDialSongs.indices.random()
                                binder?.stopRadio()
                                binder?.player?.forcePlayAtIndex(
                                    items = speedDialSongs.map(Song::asMediaItem),
                                    index = randomIndex
                                )
                            },
                            onLongClickSong = ::showQuickPickSongMenu
                        )
                    }

                    homeShelves.forEach { shelf ->
                        FeedShelfSection(
                            shelf = shelf,
                            widthFactor = widthFactor,
                            itemWidth = itemWidth,
                            currentMediaId = currentMediaId,
                            playing = playing,
                            endPaddingValues = endPaddingValues,
                            onAlbumClick = onAlbumClick,
                            onArtistClick = onArtistClick,
                            onPlaylistClick = onPlaylistClick,
                            onPlaySongs = { shelfSongs ->
                                binder?.stopRadio()
                                binder?.player?.forcePlayFromBeginning(shelfSongs.map(Innertube.SongItem::asMediaItem))
                            },
                            onSongClick = ::playRemoteSong,
                            onSongLongClick = ::showRemoteSongMenu
                        )
                    }

                    discover?.let { page ->
                        DiscoverSections(
                            page = page,
                            moodGridState = moodGridState,
                            widthFactor = widthFactor,
                            itemWidth = itemWidth,
                            endPaddingValues = endPaddingValues,
                            currentMediaId = currentMediaId,
                            playing = playing,
                            onMoodClick = onMoodClick,
                            onMoreMoodsClick = onMoreMoodsClick,
                            onNewReleaseAlbumClick = onNewReleaseAlbumClick,
                            onMoreAlbumsClick = onMoreAlbumsClick,
                            onBrowsePlaylistClick = onBrowsePlaylistClick,
                            onSongClick = ::playRemoteSong,
                            onSongLongClick = ::showRemoteSongMenu
                        )
                    }

                    if (homeShelves.isEmpty()) {
                        related?.albums?.let { albums ->
                            BasicText(
                                text = stringResource(R.string.related_albums),
                                style = typography.m.semiBold,
                                modifier = sectionTextModifier
                            )

                            LazyRow(contentPadding = endPaddingValues) {
                                items(items = albums, key = Innertube.AlbumItem::key) { album ->
                                    AlbumItem(
                                        album = album,
                                        thumbnailSize = Dimensions.thumbnails.album,
                                        alternative = true,
                                        modifier = Modifier.clickable { onAlbumClick(album) }
                                    )
                                }
                            }
                        }

                        related?.artists?.let { artists ->
                            BasicText(
                                text = stringResource(R.string.similar_artists),
                                style = typography.m.semiBold,
                                modifier = sectionTextModifier
                            )

                            LazyRow(contentPadding = endPaddingValues) {
                                items(items = artists, key = Innertube.ArtistItem::key) { artist ->
                                    ArtistItem(
                                        artist = artist,
                                        thumbnailSize = Dimensions.thumbnails.artist,
                                        alternative = true,
                                        modifier = Modifier.clickable { onArtistClick(artist) }
                                    )
                                }
                            }
                        }

                        related?.playlists?.let { playlists ->
                            BasicText(
                                text = stringResource(R.string.recommended_playlists),
                                style = typography.m.semiBold,
                                modifier = sectionTextModifier
                            )

                            LazyRow(contentPadding = endPaddingValues) {
                                items(items = playlists, key = Innertube.PlaylistItem::key) { playlist ->
                                    PlaylistItem(
                                        playlist = playlist,
                                        thumbnailSize = Dimensions.thumbnails.playlist,
                                        alternative = true,
                                        modifier = Modifier.clickable { onPlaylistClick(playlist) }
                                    )
                                }
                            }
                        }
                    }

                    if (songs.isEmpty() && related == null && homeShelves.isEmpty() && discover == null) {
                        BasicText(
                            text = stringResource(
                                if (failed) R.string.error_message else R.string.quick_picks_nothing_yet
                            ),
                            style = typography.s.secondary.center,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(all = 16.dp)
                        )
                    }
                }
            }

            FloatingActionsContainerWithScrollToTop(
                scrollState = scrollState,
                icon = R.drawable.search,
                onClick = onSearchClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SpeedDialSection(
    songs: ImmutableList<Song>,
    currentMediaId: String?,
    playing: Boolean,
    endPaddingValues: PaddingValues,
    onPlayAtIndex: (Int) -> Unit,
    onRandomClick: () -> Unit,
    onLongClickSong: (Song) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier = modifier) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val pages = remember(songs) { songs.chunked(SPEED_DIAL_PAGE_SIZE) }
    val pagerState = rememberPagerState { pages.size }
    var rollCount by remember { mutableIntStateOf(0) }
    val diceRotation by animateFloatAsState(
        targetValue = rollCount * 360f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "dice_roll"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 24.dp, bottom = 8.dp)
            .padding(endPaddingValues)
    ) {
        BasicText(
            text = stringResource(R.string.speed_dial),
            style = typography.m.semiBold
        )
        HeaderIconButton(
            onClick = {
                rollCount++
                onRandomClick()
            },
            icon = R.drawable.dice,
            color = colorPalette.textSecondary,
            modifier = Modifier.graphicsLayer { rotationZ = diceRotation }
        )
    }

    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        pageSpacing = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) { pageIndex ->
        val pageSongs = pages[pageIndex]
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            for (rowIndex in 0 until SPEED_DIAL_COLUMNS) {
                val start = rowIndex * SPEED_DIAL_COLUMNS
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (colIndex in 0 until SPEED_DIAL_COLUMNS) {
                        val itemOffset = start + colIndex
                        val song = pageSongs.getOrNull(itemOffset)
                        if (song == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        } else {
                            val globalIndex = pageIndex * SPEED_DIAL_PAGE_SIZE + itemOffset
                            val isCurrent = playing && currentMediaId == song.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(thumbnailShape)
                                    .background(colorPalette.background1)
                                    .hapticCombinedClickable(
                                        onClick = { onPlayAtIndex(globalIndex) },
                                        onLongClick = { onLongClickSong(song) }
                                    )
                            ) {
                                AsyncImage(
                                    model = song.thumbnailUrl?.thumbnail(Dimensions.thumbnails.album.px),
                                    error = painterResource(id = R.drawable.ic_launcher_foreground),
                                    contentDescription = song.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    if (isCurrent) {
                                                        Color.Black.copy(alpha = 0.45f)
                                                    } else {
                                                        Color.Transparent
                                                    },
                                                    Color.Black.copy(alpha = if (isCurrent) 0.65f else 0.55f),
                                                    Color.Black.copy(alpha = 0.9f)
                                                )
                                            )
                                        )
                                )
                                BasicText(
                                    text = song.title,
                                    style = typography.xxs.semiBold.color(
                                        if (isCurrent) colorPalette.accent else Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedShelfSection(
    shelf: Innertube.FeedPage.Shelf,
    widthFactor: Float,
    itemWidth: Dp,
    currentMediaId: String?,
    playing: Boolean,
    endPaddingValues: PaddingValues,
    onAlbumClick: (Innertube.AlbumItem) -> Unit,
    onArtistClick: (Innertube.ArtistItem) -> Unit,
    onPlaylistClick: (Innertube.PlaylistItem) -> Unit,
    onPlaySongs: (List<Innertube.SongItem>) -> Unit,
    onSongClick: (Innertube.SongItem) -> Unit,
    onSongLongClick: (Innertube.SongItem) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier = modifier) {
    val (_, typography) = LocalAppearance.current
    val shelfSongs = remember(shelf.items) { shelf.items.filterIsInstance<Innertube.SongItem>() }
    val isSongsOnly = remember(shelf.items) {
        shelf.items.isNotEmpty() && shelf.items.all { it is Innertube.SongItem }
    }
    val headerModifier = Modifier
        .padding(horizontal = 16.dp)
        .padding(top = 24.dp, bottom = 8.dp)
        .padding(endPaddingValues)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = headerModifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            shelf.strapline?.takeIf { it.isNotBlank() }?.let { strapline ->
                BasicText(
                    text = strapline,
                    style = typography.xxs.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            shelf.title?.takeIf { it.isNotBlank() }?.let { title ->
                BasicText(
                    text = title,
                    style = typography.m.semiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (shelfSongs.isNotEmpty()) {
            SecondaryTextButton(
                text = stringResource(R.string.play),
                onClick = { onPlaySongs(shelfSongs) }
            )
        }
    }

    if (isSongsOnly) {
        RemoteSongsGrid(
            songs = shelfSongs.toImmutableList(),
            keyPrefix = shelf.title.orEmpty(),
            widthFactor = widthFactor,
            itemWidth = itemWidth,
            endPaddingValues = endPaddingValues,
            currentMediaId = currentMediaId,
            playing = playing,
            onSongClick = onSongClick,
            onSongLongClick = onSongLongClick
        )
    } else {
        LazyRow(contentPadding = endPaddingValues) {
            items(
                items = shelf.items,
                key = { "${shelf.title}_${it.key}" }
            ) { item ->
                when (item) {
                    is Innertube.SongItem -> RemoteSongItem(
                        song = item,
                        itemWidth = itemWidth,
                        isPlaying = playing && currentMediaId == item.key,
                        onClick = { onSongClick(item) },
                        onLongClick = { onSongLongClick(item) }
                    )

                    is Innertube.AlbumItem -> AlbumItem(
                        album = item,
                        thumbnailSize = Dimensions.thumbnails.album,
                        alternative = true,
                        modifier = Modifier.clickable { onAlbumClick(item) }
                    )

                    is Innertube.ArtistItem -> ArtistItem(
                        artist = item,
                        thumbnailSize = Dimensions.thumbnails.artist,
                        alternative = true,
                        modifier = Modifier.clickable { onArtistClick(item) }
                    )

                    is Innertube.PlaylistItem -> PlaylistItem(
                        playlist = item,
                        thumbnailSize = Dimensions.thumbnails.playlist,
                        alternative = true,
                        modifier = Modifier.clickable { onPlaylistClick(item) }
                    )

                    is Innertube.VideoItem,
                    is Innertube.Mood.Item -> Unit
                }
            }
        }
    }
}

@Composable
private fun DiscoverSections(
    page: Innertube.DiscoverPage,
    moodGridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    widthFactor: Float,
    itemWidth: Dp,
    endPaddingValues: PaddingValues,
    currentMediaId: String?,
    playing: Boolean,
    onMoodClick: (Innertube.Mood.Item) -> Unit,
    onMoreMoodsClick: () -> Unit,
    onNewReleaseAlbumClick: (String) -> Unit,
    onMoreAlbumsClick: () -> Unit,
    onBrowsePlaylistClick: (String) -> Unit,
    onSongClick: (Innertube.SongItem) -> Unit,
    onSongLongClick: (Innertube.SongItem) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier = modifier) {
    val (_, typography) = LocalAppearance.current
    val headerModifier = Modifier
        .padding(horizontal = 16.dp)
        .padding(top = 24.dp, bottom = 8.dp)
        .padding(endPaddingValues)

    if (page.moods.isNotEmpty()) {
        val moodSnapLayoutInfoProvider = rememberSnapLayoutInfo(
            lazyGridState = moodGridState,
            positionInLayout = { layoutSize, itemSize -> layoutSize * widthFactor / 2f - itemSize / 2f }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FadingRow(modifier = Modifier.weight(weight = 1f, fill = false)) {
                BasicText(
                    text = stringResource(R.string.moods_and_genres),
                    style = typography.m.semiBold,
                    modifier = headerModifier
                )
            }
            SecondaryTextButton(
                text = stringResource(R.string.more),
                onClick = onMoreMoodsClick,
                modifier = headerModifier
            )
        }

        val sortedMoods = remember(page.moods) { page.moods.sortedBy { it.title } }
        LazyHorizontalGrid(
            state = moodGridState,
            rows = GridCells.Fixed(4),
            flingBehavior = rememberSnapFlingBehavior(moodSnapLayoutInfoProvider),
            contentPadding = endPaddingValues,
            modifier = Modifier
                .fillMaxWidth()
                .height((4 * (64 + 4)).dp)
        ) {
            items(
                items = sortedMoods,
                key = { it.endpoint.params ?: it.title }
            ) { mood ->
                MoodItem(
                    mood = mood,
                    onClick = { mood.endpoint.browseId?.let { onMoodClick(mood) } },
                    modifier = Modifier
                        .width(itemWidth)
                        .padding(4.dp)
                )
            }
        }
    }

    if (page.newReleaseAlbums.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FadingRow(modifier = Modifier.weight(weight = 1f, fill = false)) {
                BasicText(
                    text = stringResource(R.string.new_released_albums),
                    style = typography.m.semiBold,
                    modifier = headerModifier
                )
            }
            SecondaryTextButton(
                text = stringResource(R.string.more),
                onClick = onMoreAlbumsClick,
                modifier = headerModifier
            )
        }

        LazyRow(contentPadding = endPaddingValues) {
            items(items = page.newReleaseAlbums, key = { it.key }) { album ->
                AlbumItem(
                    album = album,
                    thumbnailSize = Dimensions.thumbnails.album,
                    alternative = true,
                    modifier = Modifier.clickable { onNewReleaseAlbumClick(album.key) }
                )
            }
        }
    }

    if (page.trending.songs.isNotEmpty()) {
        val trendingGridState = rememberLazyGridState()
        val trendingSnapLayoutInfoProvider = rememberSnapLayoutInfo(
            lazyGridState = trendingGridState,
            positionInLayout = { layoutSize, itemSize -> layoutSize * widthFactor / 2f - itemSize / 2f }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FadingRow(modifier = Modifier.weight(weight = 1f, fill = false)) {
                BasicText(
                    text = stringResource(R.string.trending),
                    style = typography.m.semiBold,
                    modifier = headerModifier
                )
            }
            page.trending.endpoint?.browseId?.let { browseId ->
                SecondaryTextButton(
                    text = stringResource(R.string.more),
                    onClick = { onBrowsePlaylistClick(browseId) },
                    modifier = headerModifier
                )
            }
        }

        RemoteSongsGrid(
            songs = page.trending.songs.toImmutableList(),
            keyPrefix = "trending",
            widthFactor = widthFactor,
            itemWidth = itemWidth,
            endPaddingValues = endPaddingValues,
            currentMediaId = currentMediaId,
            playing = playing,
            onSongClick = onSongClick,
            onSongLongClick = onSongLongClick
        )
    }
}

@Composable
private fun RemoteSongsGrid(
    songs: ImmutableList<Innertube.SongItem>,
    keyPrefix: String,
    widthFactor: Float,
    itemWidth: Dp,
    endPaddingValues: PaddingValues,
    currentMediaId: String?,
    playing: Boolean,
    onSongClick: (Innertube.SongItem) -> Unit,
    onSongLongClick: (Innertube.SongItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val snapLayoutInfoProvider = rememberSnapLayoutInfo(
        lazyGridState = gridState,
        positionInLayout = { layoutSize, itemSize -> layoutSize * widthFactor / 2f - itemSize / 2f }
    )
    LazyHorizontalGrid(
        state = gridState,
        rows = GridCells.Fixed(4),
        flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
        contentPadding = endPaddingValues,
        modifier = modifier
            .fillMaxWidth()
            .height((Dimensions.thumbnails.song + Dimensions.items.verticalPadding * 2) * 4)
    ) {
        items(
            items = songs,
            key = { "${keyPrefix}_${it.key}" }
        ) { song ->
            RemoteSongItem(
                song = song,
                itemWidth = itemWidth,
                isPlaying = playing && currentMediaId == song.key,
                onClick = { onSongClick(song) },
                onLongClick = { onSongLongClick(song) }
            )
        }
    }
}

@Composable
private fun RemoteSongItem(
    song: Innertube.SongItem,
    itemWidth: Dp,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) = SongItem(
    song = song,
    thumbnailSize = Dimensions.thumbnails.song,
    enableSwipe = false,
    showDuration = false,
    isPlaying = isPlaying,
    modifier = modifier
        .width(itemWidth)
        .hapticCombinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
)

@Composable
private fun QuickPicksPlaceholder(
    endPaddingValues: PaddingValues,
    modifier: Modifier = Modifier
) = ShimmerHost(modifier = modifier) {
    val headerModifier = Modifier
        .padding(horizontal = 16.dp)
        .padding(top = 24.dp, bottom = 8.dp)
        .padding(endPaddingValues)

    repeat(4) {
        SongItemPlaceholder(thumbnailSize = Dimensions.thumbnails.song)
    }
    TextPlaceholder(modifier = headerModifier)
    Row {
        repeat(2) {
            AlbumItemPlaceholder(thumbnailSize = Dimensions.thumbnails.album, alternative = true)
        }
    }
    TextPlaceholder(modifier = headerModifier)
    Row {
        repeat(2) {
            ArtistItemPlaceholder(thumbnailSize = Dimensions.thumbnails.artist, alternative = true)
        }
    }
    TextPlaceholder(modifier = headerModifier)
    Row {
        repeat(2) {
            PlaylistItemPlaceholder(thumbnailSize = Dimensions.thumbnails.playlist, alternative = true)
        }
    }
}

@Composable
fun MoodItem(
    mood: Innertube.Mood.Item,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val typography = LocalAppearance.current.typography
    val thumbnailShape = LocalAppearance.current.thumbnailShape
    val color by remember { derivedStateOf { Color(mood.stripeColor) } }

    ElevatedCard(
        modifier = modifier.height(Dimensions.items.moodHeight),
        shape = thumbnailShape,
        colors = CardDefaults.elevatedCardColors(containerColor = color)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onClick() },
            contentAlignment = Alignment.CenterStart
        ) {
            BasicText(
                text = mood.title,
                style = typography.xs.semiBold.color(
                    if (color.luminance() >= 0.5f) Color.Black else Color.White
                ),
                modifier = Modifier.padding(start = 24.dp)
            )
        }
    }
}

@Composable
fun MoodItemPlaceholder(
    width: Dp,
    modifier: Modifier = Modifier
) = Spacer(
    modifier = modifier
        .background(
            color = LocalAppearance.current.colorPalette.shimmer,
            shape = LocalAppearance.current.thumbnailShape
        )
        .size(
            width = width,
            height = Dimensions.items.moodHeight
        )
)
