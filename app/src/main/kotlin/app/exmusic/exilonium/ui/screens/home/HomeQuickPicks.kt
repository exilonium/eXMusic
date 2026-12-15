package app.exmusic.exilonium.ui.screens.home

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import app.exmusic.providers.innertube.models.bodies.BrowseBody
import app.exmusic.providers.innertube.models.bodies.ContinuationBody
import app.exmusic.providers.innertube.models.bodies.NextBody
import app.exmusic.providers.innertube.requests.artistPage
import app.exmusic.providers.innertube.requests.chartsPage
import app.exmusic.providers.innertube.requests.discoverPage
import app.exmusic.providers.innertube.requests.homePage
import app.exmusic.providers.innertube.requests.playlistPage
import app.exmusic.providers.innertube.requests.relatedPage
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val QUICK_PICKS_SIZE = 24
private const val SPEED_DIAL_SIZE = 20
private const val SPEED_DIAL_PAGE_SIZE = 4
private const val SPEED_DIAL_COLUMNS = 2
private const val DEFAULT_SEED_ID = "J7p4bzqLvCw"
private const val REVEAL_FADE_MS = 420
private val REVEAL_SLIDE_DP = 20.dp
private val RevealEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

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

private val Innertube.FeedPage.Shelf.hasRenderableItems
    get() = items.any {
        it is Innertube.SongItem ||
            it is Innertube.AlbumItem ||
            it is Innertube.ArtistItem ||
            it is Innertube.PlaylistItem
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
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val haptic = rememberHapticFeedback()

    var seed by persist<Song?>("home/quickPicksSeed")
    var picks by persist<List<Song>?>("home/quickPicks")
    var trendingSongs by persist<List<Song>?>("home/speedDialTrending")
    var keepListeningSongs by persist<List<Song>?>("home/keepListening")
    var forgottenSongs by persist<List<Song>?>("home/forgottenFavorites")
    var relatedPage by persist<Innertube.RelatedPage?>("home/relatedPage")
    var personalizedPage by persist<Innertube.FeedPage?>("home/personalizedPage")
    var feedPage by persist<Innertube.FeedPage?>("home/feedPage")
    var chartsPage by persist<Innertube.FeedPage?>("home/chartsPage")
    var discoverPage by persist<Result<Innertube.DiscoverPage>>("home/discovery")
    var failed by persist("home/quickPicksFailed", false)
    var settled by persist("home/quickPicksSettled", false)
    var hasLoadedSession by persist("home/hasLoadedSession", false)
    var hasLoadedBelowFold by persist("home/hasLoadedBelowFold", false)
    var removedSongIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var refreshNonce by rememberSaveable { mutableIntStateOf(0) }
    var handledRefreshNonce by rememberSaveable { mutableIntStateOf(0) }
    val initialSessionSeed = remember { kotlin.random.Random.nextInt(1, Int.MAX_VALUE) }
    var sessionSeed by persist("home/sessionSeed", initialSessionSeed)
    var refreshGeneration by remember { mutableLongStateOf(0L) }
    var refreshing by remember { mutableStateOf(false) }
    var selectedChip by remember { mutableStateOf<Innertube.FeedPage.Chip?>(null) }
    var previousFeedPage by remember { mutableStateOf<Innertube.FeedPage?>(null) }
    var loadingChip by remember { mutableStateOf(false) }

    LaunchedEffect(refreshNonce) {
        val isRefresh = refreshNonce > handledRefreshNonce
        if (isRefresh) {
            handledRefreshNonce = refreshNonce
            refreshing = true
            selectedChip = null
            previousFeedPage = null
            loadingChip = false
            hasLoadedBelowFold = false
        }
        val activeGeneration = ++refreshGeneration

        withContext(Dispatchers.IO) {
            try {
                val cached = DataPreferences.cachedQuickPicks
                if (relatedPage == null && !cached.isEmpty) relatedPage = cached
                if (feedPage == null) {
                    feedPage = HomeFeedCache.load(context, HomeFeedCache.FEED)?.takeIf { it.sections.isNotEmpty() }
                }
                if (personalizedPage == null) {
                    personalizedPage = HomeFeedCache.load(context, HomeFeedCache.PERSONALIZED)
                        ?.takeIf { it.sections.isNotEmpty() }
                }
                if (feedPage != null || personalizedPage != null || relatedPage != null) {
                    settled = true
                }

                val latestEventSong = Database.events().first().firstOrNull()?.song ?: defaultSeed
                val seedSong = if (isRefresh) {
                    (picks.orEmpty() + trendingSongs.orEmpty())
                        .filterNot { it.id == seed?.id }
                        .randomOrNull() ?: latestEventSong
                } else {
                    seed ?: latestEventSong
                }
                val seedChanged = seedSong.id != seed?.id
                seed = seedSong

                val seedItem = seedSong.asMediaItem
                val known = runCatching { Database.relatedSongsCount(seedItem.mediaId) }.getOrDefault(0)
                val shouldFetch = isRefresh || !hasLoadedSession
                val needsRelated = shouldFetch || known == 0 || seedChanged || relatedPage == null ||
                    relatedPage!!.isEmpty
                val needsPersonalized = shouldFetch || personalizedPage == null ||
                    personalizedPage!!.sections.isEmpty()
                val needsFeed = shouldFetch || feedPage == null || feedPage!!.sections.isEmpty()

                var nextRelated: Innertube.RelatedPage? = null
                var nextPersonalized: Innertube.FeedPage? = null
                var nextFeed: Innertube.FeedPage? = null

                coroutineScope {
                    val relatedDeferred = if (needsRelated) async { storeRelatedPage(seedItem)?.getOrNull() } else null
                    val personalizedDeferred = if (needsPersonalized) {
                        async {
                            val songSeeds = (Database.trending(limit = 10).first() +
                                Database.history(size = 10).first())
                                .filter { it.id != seedSong.id && !it.id.startsWith("local:") }
                                .distinctBy { it.id }
                                .let { if (isRefresh) it.shuffled() else it }
                                .take(2)
                            val artistSeeds = Database.topArtists(limit = 6).first()
                                .let { if (isRefresh) it.shuffled() else it }
                                .take(2)
                            if (songSeeds.isEmpty() && artistSeeds.isEmpty()) return@async null
                            val becauseLabel = context.getString(R.string.because_you_like)
                            fun shelf(title: String?, vararg groups: List<Innertube.Item>?): Innertube.FeedPage.Shelf? {
                                val items = groups.flatMap { it.orEmpty() }.distinctBy { it.key }
                                return if (title.isNullOrBlank() || items.isEmpty()) null
                                else Innertube.FeedPage.Shelf(title = title, strapline = becauseLabel, items = items)
                            }
                            val shelves = listOf(
                                songSeeds.map { s ->
                                    async {
                                        Innertube.relatedPage(NextBody(videoId = s.id))?.getOrNull()
                                            ?.let { shelf(s.title, it.songs, it.albums, it.playlists) }
                                    }
                                },
                                artistSeeds.map { a ->
                                    async {
                                        val page = Innertube.artistPage(BrowseBody(browseId = a.id))?.getOrNull()
                                            ?: return@async null
                                        val songs = page.songsEndpoint?.let { ep ->
                                            ep.browseId?.let { id ->
                                                Innertube.playlistPage(
                                                    BrowseBody(browseId = id, params = ep.params)
                                                )?.getOrNull()?.songsPage?.items?.take(QUICK_PICKS_SIZE)
                                            }
                                        }.takeUnless { it.isNullOrEmpty() } ?: page.songs
                                        shelf(a.name, page.albums, page.singles, songs)
                                    }
                                }
                            ).flatten().awaitAll().filterNotNull()
                            if (shelves.isEmpty()) null
                            else Innertube.FeedPage(sections = shelves, continuation = null)
                        }
                    } else null
                    val feedDeferred = if (needsFeed) async { Innertube.homePage()?.getOrNull() } else null

                    nextRelated = relatedDeferred?.await()
                    nextPersonalized = personalizedDeferred?.await()
                    nextFeed = feedDeferred?.await()
                }

                if (activeGeneration == refreshGeneration) {
                    if (needsRelated) {
                        if (nextRelated != null && !nextRelated.isEmpty) {
                            relatedPage = nextRelated
                            DataPreferences.cachedQuickPicks = nextRelated
                            failed = false
                        } else {
                            failed = relatedPage == null
                        }
                    }
                    nextPersonalized?.let { page ->
                        personalizedPage = page
                        HomeFeedCache.save(context, HomeFeedCache.PERSONALIZED, page)
                    }
                    nextFeed?.takeIf { it.sections.isNotEmpty() }?.let { page ->
                        feedPage = page
                        HomeFeedCache.save(context, HomeFeedCache.FEED, page)
                    }
                    sessionSeed = if (isRefresh) kotlin.random.Random.nextInt(1, Int.MAX_VALUE) else sessionSeed
                    hasLoadedSession = true
                }
            } finally {
                if (activeGeneration == refreshGeneration) {
                    settled = true
                    refreshing = false
                }
            }
        }
    }

    // Feed Quick Picks and Speed Dial from the local library (plays, rotation, forgotten favourites)
    LaunchedEffect(Unit) {
        combine(
            Database.quickPicks(),
            Database.forgottenFavorites(limit = QUICK_PICKS_SIZE)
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

    LaunchedEffect(Unit) {
        Database.history(size = QUICK_PICKS_SIZE).collect { keepListeningSongs = it }
    }

    LaunchedEffect(Unit) {
        Database.forgottenFavorites(limit = QUICK_PICKS_SIZE).collect { forgottenSongs = it }
    }

    val listState = rememberLazyListState()
    val revealedKeys = remember { mutableStateMapOf<Any, Boolean>() }
    var loadingMoreHome by remember { mutableStateOf(false) }

    val triggerBufferPx = with(LocalDensity.current) { 80.dp.roundToPx() }
    LaunchedEffect(listState, triggerBufferPx) {
        snapshotFlow {
            val info = listState.layoutInfo
            val triggerBottom = info.viewportEndOffset - info.afterContentPadding - triggerBufferPx
            info.visibleItemsInfo.filter { it.offset < triggerBottom }.map { it.key }
        }
            .distinctUntilChanged()
            .collect { keys -> keys.forEach { revealedKeys[it] = true } }
    }

    LaunchedEffect(listState, hasLoadedBelowFold) {
        if (hasLoadedBelowFold) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            layoutInfo.totalItemsCount > 0 &&
                (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= 2
        }
            .distinctUntilChanged()
            .collect { shouldLoad ->
                if (!shouldLoad || hasLoadedBelowFold) return@collect
                hasLoadedBelowFold = true
                withContext(Dispatchers.IO) {
                    if (chartsPage == null) {
                        HomeFeedCache.load(context, HomeFeedCache.CHARTS)?.takeIf { it.sections.isNotEmpty() }?.let {
                            chartsPage = it
                        }
                    }
                    coroutineScope {
                        val discoverDeferred = async { Innertube.discoverPage() }
                        val chartsDeferred = async { Innertube.chartsPage()?.getOrNull() }
                        discoverPage = discoverDeferred.await()
                        chartsDeferred.await()?.takeIf { it.sections.isNotEmpty() }?.let { page ->
                            chartsPage = page
                            HomeFeedCache.save(context, HomeFeedCache.CHARTS, page)
                        }
                    }
                }
            }
    }

    LaunchedEffect(listState, loadingMoreHome) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            feedPage?.continuation != null &&
                !loadingMoreHome &&
                layoutInfo.totalItemsCount > 0 &&
                lastVisibleIndex >= layoutInfo.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { shouldLoad ->
                if (!shouldLoad) return@collect
                val current = feedPage ?: return@collect
                val token = current.continuation ?: return@collect
                loadingMoreHome = true
                try {
                    val nextPage = withContext(Dispatchers.IO) {
                        Innertube.homePage(ContinuationBody(continuation = token))?.getOrNull()
                    }
                    if (nextPage != null) {
                        val added = nextPage.sections
                            .filter { it.hasRenderableItems }
                            .withoutRepeatsOf(current.sections)
                        feedPage = current.copy(
                            sections = current.sections + added,
                            continuation = nextPage.continuation.takeIf { added.isNotEmpty() }
                        )
                    }
                } finally {
                    loadingMoreHome = false
                }
            }
    }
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
        val itemWidth = maxWidth * widthFactor

        val songs = remember(
            picks,
            relatedPage,
            AppearancePreferences.hideExplicit,
            removedSongIds,
            sessionSeed
        ) {
            val local = picks.orEmpty()
                .filterNot { it.id in removedSongIds }
                .shuffled(kotlin.random.Random(sessionSeed))
            val remote = relatedPage?.songs.orEmpty()
                .map { it.asSong() }
                .filterNot { AppearancePreferences.hideExplicit && it.explicit }
                .filterNot { it.id in removedSongIds }

            if (local.isEmpty()) {
                remote.take(QUICK_PICKS_SIZE)
            } else {
                val localIds = local.map { it.id }.toSet()
                (local + remote.filterNot { it.id in localIds }).take(QUICK_PICKS_SIZE)
            }
        }

        val speedDialSongs = remember(trendingSongs, songs, sessionSeed) {
            (trendingSongs.orEmpty() + songs)
                .filterNot { AppearancePreferences.hideExplicit && it.explicit }
                .filterNot { it.id in removedSongIds }
                .distinctBy { it.id }
                .shuffled(kotlin.random.Random(sessionSeed + 1))
                .take(SPEED_DIAL_SIZE)
                .toImmutableList()
        }

        LaunchedEffect(sessionSeed) {
            if (songs.isNotEmpty()) quickPicksLazyGridState.scrollToItem(0)
        }

        val related = relatedPage
        val discover = discoverPage?.getOrNull()
        val feedChips = remember(feedPage, previousFeedPage) {
            (previousFeedPage?.chips ?: feedPage?.chips).orEmpty()
        }
        val personalizedShelves = remember(personalizedPage, sessionSeed) {
            personalizedPage?.sections.orEmpty()
                .filter { it.hasRenderableItems }
                .withoutRepeatsOf(emptyList())
                .shuffled(kotlin.random.Random(sessionSeed + 2))
        }
        val homeShelves = remember(feedPage, personalizedShelves, songs.isNotEmpty()) {
            feedPage?.sections.orEmpty()
                .filter { it.hasRenderableItems }
                .filterNot { songs.isNotEmpty() && it.isQuickPicksShelf() }
                .filterNot { it.isGenericRegionalShelf() }
                .withoutRepeatsOf(personalizedShelves)
        }
        val shelfTitles = remember(homeShelves, personalizedShelves) {
            (homeShelves + personalizedShelves).mapNotNull { it.title?.lowercase() }.toSet()
        }
        val chartShelves = remember(chartsPage, homeShelves, personalizedShelves) {
            chartsPage?.sections.orEmpty()
                .filter { it.hasRenderableItems }
                .withoutRepeatsOf(personalizedShelves + homeShelves)
        }
        val keepListening = remember(keepListeningSongs, AppearancePreferences.hideExplicit, removedSongIds) {
            keepListeningSongs.orEmpty()
                .filterNot { AppearancePreferences.hideExplicit && it.explicit }
                .filterNot { it.id in removedSongIds }
                .toImmutableList()
        }
        val forgotten = remember(forgottenSongs, AppearancePreferences.hideExplicit, removedSongIds) {
            forgottenSongs.orEmpty()
                .filterNot { AppearancePreferences.hideExplicit && it.explicit }
                .filterNot { it.id in removedSongIds }
                .toImmutableList()
        }
        val hasAnyContent = songs.isNotEmpty() ||
            keepListening.isNotEmpty() ||
            forgotten.isNotEmpty() ||
            personalizedShelves.isNotEmpty() ||
            related != null ||
            homeShelves.isNotEmpty() ||
            chartShelves.isNotEmpty() ||
            discover != null
        val loading = !settled && !hasAnyContent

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

            LazyColumn(
                state = listState,
                contentPadding = windowInsets.only(WindowInsetsSides.Vertical).asPaddingValues(),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = pullFraction * maxPullShiftPx }
            ) {
                item(key = "header", contentType = "header") {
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
                }

                if (loading) {
                    item(key = "placeholder", contentType = "placeholder") {
                        QuickPicksPlaceholder(endPaddingValues = endPaddingValues)
                    }
                } else {
                    if (songs.isNotEmpty()) {
                        item(key = "quick_picks_grid", contentType = "song_grid") {
                            LocalSongsSection(
                                modifier = Modifier.animateItem(),
                                songs = songs.toImmutableList(),
                                keyPrefix = "quick_picks",
                                widthFactor = widthFactor,
                                itemWidth = itemWidth,
                                endPaddingValues = endPaddingValues,
                                currentMediaId = currentMediaId,
                                playing = playing,
                                gridState = quickPicksLazyGridState,
                                onSongClick = { index ->
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(
                                        items = songs.map(Song::asMediaItem),
                                        index = index
                                    )
                                },
                                onSongLongClick = ::showQuickPickSongMenu
                            )
                        }
                    }

                    if (speedDialSongs.isNotEmpty()) {
                        item(key = "speed_dial", contentType = "speed_dial") {
                            SpeedDialSection(
                                revealed = revealedKeys["speed_dial"] == true,
                                modifier = Modifier.animateItem(),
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
                    }

                    if ("listen again" !in shelfTitles &&
                        "keep listening" !in shelfTitles &&
                        keepListening.isNotEmpty()
                    ) {
                        item(key = "keep_listening", contentType = "song_cards") {
                            LocalSongsSection(
                                revealed = revealedKeys["keep_listening"] == true,
                                modifier = Modifier.animateItem(),
                                title = stringResource(R.string.keep_listening),
                                songs = keepListening,
                                keyPrefix = "keep_listening",
                                widthFactor = widthFactor,
                                itemWidth = itemWidth,
                                endPaddingValues = endPaddingValues,
                                currentMediaId = currentMediaId,
                                playing = playing,
                                asCards = true,
                                onPlayAll = {
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayFromBeginning(keepListening.map(Song::asMediaItem))
                                },
                                onSongClick = { index ->
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(
                                        items = keepListening.map(Song::asMediaItem),
                                        index = index
                                    )
                                },
                                onSongLongClick = ::showQuickPickSongMenu
                            )
                        }
                    }

                    feedShelves(
                        keyPrefix = "personalized",
                        shelves = personalizedShelves,
                        revealedKeys = revealedKeys,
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

                    if ("forgotten favorites" !in shelfTitles &&
                        "forgotten favourites" !in shelfTitles &&
                        forgotten.isNotEmpty()
                    ) {
                        item(key = "forgotten_favorites", contentType = "song_cards") {
                            LocalSongsSection(
                                revealed = revealedKeys["forgotten_favorites"] == true,
                                modifier = Modifier.animateItem(),
                                title = stringResource(R.string.forgotten_favorites),
                                songs = forgotten,
                                keyPrefix = "forgotten_favorites",
                                widthFactor = widthFactor,
                                itemWidth = itemWidth,
                                endPaddingValues = endPaddingValues,
                                currentMediaId = currentMediaId,
                                playing = playing,
                                asCards = true,
                                onPlayAll = {
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayFromBeginning(forgotten.map(Song::asMediaItem))
                                },
                                onSongClick = { index ->
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayAtIndex(
                                        items = forgotten.map(Song::asMediaItem),
                                        index = index
                                    )
                                },
                                onSongLongClick = ::showQuickPickSongMenu
                            )
                        }
                    }

                    related?.albums?.takeIf { it.isNotEmpty() }?.let { albums ->
                        item(key = "related_albums", contentType = "albums_row") {
                            Column {
                                BasicText(
                                    text = stringResource(R.string.related_albums),
                                    style = typography.m.semiBold,
                                    modifier = sectionTextModifier
                                )

                                LazyRow(contentPadding = endPaddingValues) {
                                    items(
                                        items = albums.distinctBy(Innertube.AlbumItem::key),
                                        key = Innertube.AlbumItem::key
                                    ) { album ->
                                        AlbumItem(
                                            album = album,
                                            thumbnailSize = Dimensions.thumbnails.album,
                                            alternative = true,
                                            modifier = Modifier.clickable { onAlbumClick(album) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    related?.artists?.takeIf { it.isNotEmpty() }?.let { artists ->
                        item(key = "similar_artists", contentType = "artists_row") {
                            Column {
                                BasicText(
                                    text = stringResource(R.string.similar_artists),
                                    style = typography.m.semiBold,
                                    modifier = sectionTextModifier
                                )

                                LazyRow(contentPadding = endPaddingValues) {
                                    items(
                                        items = artists.distinctBy(Innertube.ArtistItem::key),
                                        key = Innertube.ArtistItem::key
                                    ) { artist ->
                                        ArtistItem(
                                            artist = artist,
                                            thumbnailSize = Dimensions.thumbnails.artist,
                                            alternative = true,
                                            modifier = Modifier.clickable { onArtistClick(artist) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    related?.playlists?.takeIf { it.isNotEmpty() }?.let { playlists ->
                        item(key = "recommended_playlists", contentType = "playlists_row") {
                            Column {
                                BasicText(
                                    text = stringResource(R.string.recommended_playlists),
                                    style = typography.m.semiBold,
                                    modifier = sectionTextModifier
                                )

                                LazyRow(contentPadding = endPaddingValues) {
                                    items(
                                        items = playlists.distinctBy(Innertube.PlaylistItem::key),
                                        key = Innertube.PlaylistItem::key
                                    ) { playlist ->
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
                    }

                    if (feedChips.isNotEmpty() || homeShelves.isNotEmpty()) {
                        item(key = "explore_header", contentType = "section_header") {
                            BasicText(
                                text = stringResource(R.string.explore_youtube),
                                style = typography.m.semiBold,
                                modifier = sectionTextModifier
                            )
                        }
                    }

                    if (feedChips.isNotEmpty()) {
                        item(key = "feed_chips", contentType = "chips") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(endPaddingValues)
                            ) {
                                items(
                                    items = feedChips,
                                    key = { it.title }
                                ) { chip ->
                                    val isSelected = selectedChip?.title == chip.title
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            haptic.performTickHaptic()
                                            if (isSelected) {
                                                selectedChip = null
                                                loadingChip = false
                                                previousFeedPage?.let { feedPage = it }
                                                previousFeedPage = null
                                            } else {
                                                if (selectedChip == null) previousFeedPage = feedPage
                                                selectedChip = chip
                                                loadingChip = true
                                                val chipsToKeep = previousFeedPage?.chips ?: feedChips
                                                scope.launch {
                                                    try {
                                                        val filtered = withContext(Dispatchers.IO) {
                                                            Innertube.homePage(params = chip.params)?.getOrNull()
                                                        }
                                                        if (filtered != null && selectedChip?.title == chip.title) {
                                                            feedPage = filtered.copy(chips = chipsToKeep)
                                                        }
                                                    } finally {
                                                        if (selectedChip?.title == chip.title) loadingChip = false
                                                    }
                                                }
                                            }
                                        },
                                        label = { BasicText(text = chip.title, style = typography.xs) },
                                        shape = thumbnailShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = colorPalette.background1,
                                            labelColor = colorPalette.text,
                                            selectedContainerColor = colorPalette.accent,
                                            selectedLabelColor = colorPalette.onAccent
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = colorPalette.textDisabled.copy(alpha = 0.25f)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (loadingChip) {
                        item(key = "chip_loading", contentType = "loading") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            ) {
                                ContainedLoadingIndicator(
                                    containerColor = colorPalette.background2,
                                    indicatorColor = colorPalette.accent
                                )
                            }
                        }
                    } else {
                        feedShelves(
                            keyPrefix = "shelf",
                            shelves = homeShelves,
                            revealedKeys = revealedKeys,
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
                        item(key = "discover_sections", contentType = "discover") {
                            DiscoverSections(
                                revealed = revealedKeys["discover_sections"] == true,
                                modifier = Modifier.animateItem(),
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
                    }

                    feedShelves(
                        keyPrefix = "chart",
                        shelves = chartShelves,
                        revealedKeys = revealedKeys,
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

                    if (loadingMoreHome) {
                        item(key = "loading_more", contentType = "loading") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                            ) {
                                ContainedLoadingIndicator(
                                    containerColor = colorPalette.background2,
                                    indicatorColor = colorPalette.accent
                                )
                            }
                        }
                    }

                    if (!hasAnyContent) {
                        item(key = "empty_state", contentType = "empty") {
                            Surface(
                                shape = thumbnailShape,
                                color = colorPalette.background1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 24.dp)
                            ) {
                                BasicText(
                                    text = stringResource(
                                        if (failed) R.string.error_message else R.string.quick_picks_nothing_yet
                                    ),
                                    style = typography.s.secondary.center,
                                    modifier = Modifier.padding(all = 24.dp)
                                )
                            }
                        }
                    }
                }
            }

            FloatingActionsContainerWithScrollToTop(
                lazyListState = listState,
                icon = R.drawable.search,
                onClick = onSearchClick
            )
        }
    }
}

@Composable
private fun SpeedDialSection(
    songs: ImmutableList<Song>,
    currentMediaId: String?,
    playing: Boolean,
    endPaddingValues: PaddingValues,
    onPlayAtIndex: (Int) -> Unit,
    onRandomClick: () -> Unit,
    onLongClickSong: (Song) -> Unit,
    modifier: Modifier = Modifier,
    revealed: Boolean = true
) {
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = REVEAL_FADE_MS, easing = RevealEasing),
        label = "reveal_speed_dial"
    )
    val slidePx = with(LocalDensity.current) { REVEAL_SLIDE_DP.toPx() }
    Column(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * slidePx
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    ) {
        val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
        val pages = remember(songs) { songs.chunked(SPEED_DIAL_PAGE_SIZE) }
        val pagerState = rememberPagerState { pages.size }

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
            FilledTonalIconButton(
                onClick = onRandomClick,
                shape = thumbnailShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colorPalette.background1,
                    contentColor = colorPalette.textSecondary
                ),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.dice),
                    contentDescription = stringResource(R.string.shuffle),
                    modifier = Modifier.size(18.dp)
                )
            }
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
                                ElevatedCard(
                                    shape = thumbnailShape,
                                    colors = CardDefaults.elevatedCardColors(
                                        containerColor = colorPalette.background1
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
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
                                        if (isCurrent) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                                    .size(8.dp)
                                                    .clip(thumbnailShape)
                                                    .background(colorPalette.accent)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            BasicText(
                                                text = song.title,
                                                style = typography.xxs.semiBold.color(
                                                    if (isCurrent) colorPalette.accent else Color.White
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            song.artistsText?.takeIf { it.isNotBlank() }?.let { artists ->
                                                BasicText(
                                                    text = artists,
                                                    style = typography.xxs.color(Color.White.copy(alpha = 0.72f)),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pages.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .padding(endPaddingValues)
            ) {
                repeat(pages.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                            .clip(thumbnailShape)
                            .background(
                                if (active) colorPalette.accent else colorPalette.textDisabled.copy(alpha = 0.35f)
                            )
                    )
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
    modifier: Modifier = Modifier,
    revealed: Boolean = true
) {
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = REVEAL_FADE_MS, easing = RevealEasing),
        label = "reveal_shelf"
    )
    val slidePx = with(LocalDensity.current) { REVEAL_SLIDE_DP.toPx() }
    Column(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * slidePx
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    ) {
        val (_, typography) = LocalAppearance.current
        val shelfSongs = remember(shelf.items) {
            shelf.items.filterIsInstance<Innertube.SongItem>().distinctBy(Innertube.SongItem::key)
        }
        val distinctItems = remember(shelf.items) { shelf.items.distinctBy { it.key } }
        val nonSongItems = remember(distinctItems) { distinctItems.filterNot { it is Innertube.SongItem } }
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
                        text = strapline.uppercase(),
                        style = typography.xxs.semiBold.secondary,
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

        if (nonSongItems.isNotEmpty()) {
            LazyRow(contentPadding = endPaddingValues) {
                items(
                    items = nonSongItems,
                    key = { "${shelf.title}_${it.key}" }
                ) { item ->
                    when (item) {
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

                        is Innertube.SongItem,
                        is Innertube.VideoItem,
                        is Innertube.Mood.Item -> Unit
                    }
                }
            }
        }

        if (shelfSongs.isNotEmpty()) {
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
    modifier: Modifier = Modifier,
    revealed: Boolean = true
) {
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = REVEAL_FADE_MS, easing = RevealEasing),
        label = "reveal_discover"
    )
    val slidePx = with(LocalDensity.current) { REVEAL_SLIDE_DP.toPx() }
    Column(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * slidePx
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    ) {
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

            val sortedMoods = remember(page.moods) {
                page.moods.sortedBy { it.title }.distinctBy { it.endpoint.params ?: it.title }
            }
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

            val newReleaseAlbums = remember(page.newReleaseAlbums) {
                page.newReleaseAlbums.distinctBy { it.key }
            }
            LazyRow(contentPadding = endPaddingValues) {
                items(items = newReleaseAlbums, key = { it.key }) { album ->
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
                songs = page.trending.songs.distinctBy(Innertube.SongItem::key).toImmutableList(),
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
}

private fun LazyListScope.feedShelves(
    keyPrefix: String,
    shelves: List<Innertube.FeedPage.Shelf>,
    revealedKeys: Map<Any, Boolean>,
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
    onSongLongClick: (Innertube.SongItem) -> Unit
) = itemsIndexed(
    items = shelves,
    key = { index, shelf -> "${keyPrefix}_${index}_${shelf.title.orEmpty()}_${shelf.strapline.orEmpty()}" },
    contentType = { _, _ -> "feed_shelf" }
) { index, shelf ->
    val itemKey = "${keyPrefix}_${index}_${shelf.title.orEmpty()}_${shelf.strapline.orEmpty()}"
    FeedShelfSection(
        shelf = shelf,
        revealed = revealedKeys[itemKey] == true,
        widthFactor = widthFactor,
        itemWidth = itemWidth,
        currentMediaId = currentMediaId,
        playing = playing,
        endPaddingValues = endPaddingValues,
        onAlbumClick = onAlbumClick,
        onArtistClick = onArtistClick,
        onPlaylistClick = onPlaylistClick,
        onPlaySongs = onPlaySongs,
        onSongClick = onSongClick,
        onSongLongClick = onSongLongClick
    )
}

@Composable
private fun LocalSongsSection(
    songs: ImmutableList<Song>,
    keyPrefix: String,
    widthFactor: Float,
    itemWidth: Dp,
    endPaddingValues: PaddingValues,
    currentMediaId: String?,
    playing: Boolean,
    onSongClick: (Int) -> Unit,
    onSongLongClick: (Song) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    asCards: Boolean = false,
    revealed: Boolean = true,
    onPlayAll: (() -> Unit)? = null
) {
    val progress by animateFloatAsState(
        targetValue = if (revealed || keyPrefix == "quick_picks") 1f else 0f,
        animationSpec = tween(durationMillis = REVEAL_FADE_MS, easing = RevealEasing),
        label = "reveal_$keyPrefix"
    )
    val slidePx = with(LocalDensity.current) { REVEAL_SLIDE_DP.toPx() }
    Column(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * slidePx
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    ) {
        val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current

        if (title != null) {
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
                    text = title,
                    style = typography.m.semiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onPlayAll != null) {
                    SecondaryTextButton(
                        text = stringResource(R.string.play),
                        onClick = onPlayAll
                    )
                }
            }
        }

        if (asCards) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(endPaddingValues)
            ) {
                itemsIndexed(
                    items = songs,
                    key = { _, song -> "${keyPrefix}_${song.id}" }
                ) { index, song ->
                    val isCurrent = playing && currentMediaId == song.id
                    Column(
                        modifier = Modifier
                            .width(128.dp)
                            .hapticCombinedClickable(
                                onLongClick = { onSongLongClick(song) },
                                onClick = { onSongClick(index) }
                            )
                    ) {
                        AsyncImage(
                            model = song.thumbnailUrl?.thumbnail(Dimensions.thumbnails.album.px),
                            error = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(128.dp)
                                .clip(thumbnailShape)
                                .background(colorPalette.background1)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        BasicText(
                            text = song.title,
                            style = typography.xs.semiBold.color(
                                if (isCurrent) colorPalette.accent else colorPalette.text
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        song.artistsText?.takeIf { it.isNotBlank() }?.let { artists ->
                            BasicText(
                                text = artists,
                                style = typography.xxs.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            val snapLayoutInfoProvider = rememberSnapLayoutInfo(
                lazyGridState = gridState,
                positionInLayout = { layoutSize, itemSize -> layoutSize * widthFactor / 2f - itemSize / 2f }
            )
            LazyHorizontalGrid(
                state = gridState,
                rows = GridCells.Fixed(4),
                flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
                contentPadding = endPaddingValues,
                modifier = Modifier
                    .fillMaxWidth()
                    .height((Dimensions.thumbnails.song + Dimensions.items.verticalPadding * 2) * 4)
            ) {
                itemsIndexed(
                    items = songs,
                    key = { _, song -> "${keyPrefix}_${song.id}" }
                ) { index, song ->
                    SongItem(
                        song = song,
                        thumbnailSize = Dimensions.thumbnails.song,
                        enableSwipe = false,
                        showDuration = false,
                        isPlaying = playing && currentMediaId == song.id,
                        modifier = Modifier
                            .hapticCombinedClickable(
                                onLongClick = { onSongLongClick(song) },
                                onClick = { onSongClick(index) }
                            )
                            .width(itemWidth)
                    )
                }
            }
        }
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
        rows = GridCells.Fixed(3),
        flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
        contentPadding = endPaddingValues,
        modifier = modifier
            .fillMaxWidth()
            .height((Dimensions.thumbnails.song + Dimensions.items.verticalPadding * 2) * 3)
    ) {
        items(
            items = songs,
            key = { "${keyPrefix}_${it.key}" }
        ) { song ->
            SongItem(
                song = song,
                thumbnailSize = Dimensions.thumbnails.song,
                enableSwipe = false,
                showDuration = false,
                isPlaying = playing && currentMediaId == song.key,
                modifier = Modifier
                    .width(itemWidth)
                    .hapticCombinedClickable(
                        onClick = { onSongClick(song) },
                        onLongClick = { onSongLongClick(song) }
                    )
            )
        }
    }
}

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
