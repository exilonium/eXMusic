package app.exmusic.exilonium.ui.screens.home

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.shimmer
import app.exmusic.core.ui.utils.px
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Song
import app.exmusic.exilonium.ui.components.FadingRow
import app.exmusic.exilonium.ui.components.ShimmerHost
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
import app.exmusic.exilonium.utils.color
import app.exmusic.exilonium.utils.hapticCombinedClickable
import app.exmusic.exilonium.utils.rememberSnapLayoutInfo
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.thumbnail
import app.exmusic.providers.innertube.Innertube
import coil3.compose.AsyncImage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private val SPEED_DIAL_THREE_COL_MIN_WIDTH = 420.dp
private const val SPEED_DIAL_DEFAULT_COLUMNS = 2
private const val SPEED_DIAL_TABLET_COLUMNS = 3
private const val REVEAL_FADE_MS = 420
private val REVEAL_SLIDE_DP = 20.dp
private val RevealEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
private fun Modifier.revealOnAppear(revealed: Boolean, label: String): Modifier {
    val progress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = REVEAL_FADE_MS, easing = RevealEasing),
        label = label
    )
    val slidePx = with(LocalDensity.current) { REVEAL_SLIDE_DP.toPx() }
    return graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * slidePx
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}

@Composable
internal fun SpeedDialSection(
    songs: ImmutableList<Song>,
    currentMediaId: String?,
    playing: Boolean,
    endPaddingValues: PaddingValues,
    onPlayAtIndex: (Int) -> Unit,
    onRandomClick: () -> Unit,
    onLongClickSong: (Song) -> Unit,
    modifier: Modifier = Modifier,
    revealed: Boolean = true
) = BoxWithConstraints(modifier = modifier.revealOnAppear(revealed, "reveal_speed_dial")) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val gridSize = if (maxWidth >= SPEED_DIAL_THREE_COL_MIN_WIDTH) {
        SPEED_DIAL_TABLET_COLUMNS
    } else {
        SPEED_DIAL_DEFAULT_COLUMNS
    }
    val pageSize = gridSize * gridSize
    val pages = remember(songs, pageSize) { songs.chunked(pageSize) }
    val pagerState = rememberPagerState { pages.size }

    Column {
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
                for (row in 0 until gridSize) {
                    val rowStart = row * gridSize
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (col in 0 until gridSize) {
                            val itemOffset = rowStart + col
                            val song = pageSongs.getOrNull(itemOffset)
                            if (song == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val globalIndex = pageIndex * pageSize + itemOffset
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
internal fun FeedShelfSection(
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
    Column(modifier = modifier.revealOnAppear(revealed, "reveal_shelf")) {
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
                    key = { "${shelf.title}_${it.key}" },
                    contentType = { it::class }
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
internal fun DiscoverSections(
    page: Innertube.DiscoverPage,
    moodGridState: LazyGridState,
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
    Column(modifier = modifier.revealOnAppear(revealed, "reveal_discover")) {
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

internal fun LazyListScope.feedShelves(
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
internal fun LocalSongsSection(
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
    Column(
        modifier = modifier.revealOnAppear(
            revealed = revealed || keyPrefix == "quick_picks",
            label = "reveal_$keyPrefix"
        )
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
internal fun QuickPicksPlaceholder(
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
