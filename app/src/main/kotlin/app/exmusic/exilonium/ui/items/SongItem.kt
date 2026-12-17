package app.exmusic.exilonium.ui.items

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.shimmer
import app.exmusic.core.ui.utils.px
import app.exmusic.core.ui.utils.songBundle
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Song
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.ui.components.songHighlight
import app.exmusic.exilonium.ui.components.themed.TextPlaceholder
import app.exmusic.exilonium.utils.addNext
import app.exmusic.exilonium.utils.asMediaItem
import app.exmusic.exilonium.utils.enqueue
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performThresholdHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.thumbnail
import app.exmusic.providers.innertube.Innertube
import coil3.compose.AsyncImage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SongItem(
    song: Innertube.SongItem,
    thumbnailSize: Dp,
    modifier: Modifier = Modifier,
    showDuration: Boolean = true,
    clip: Boolean = true,
    isPlaying: Boolean = false,
    hideExplicit: Boolean = AppearancePreferences.hideExplicit,
    enableSwipe: Boolean = true
) = SongItem(
    modifier = modifier,
    thumbnailUrl = song.thumbnail?.size(thumbnailSize.px),
    title = song.info?.name,
    authors = song.authors?.joinToString("") { it.name.orEmpty() },
    duration = song.durationText,
    explicit = song.explicit,
    thumbnailSize = thumbnailSize,
    showDuration = showDuration,
    clip = clip,
    isPlaying = isPlaying,
    hideExplicit = hideExplicit,
    swipeKey = if (enableSwipe) song.key else null,
    swipeMediaItem = if (enableSwipe) {
        { song.asMediaItem }
    } else null
)

@Composable
fun SongItem(
    song: MediaItem,
    thumbnailSize: Dp,
    modifier: Modifier = Modifier,
    onThumbnailContent: (@Composable BoxScope.() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    showDuration: Boolean = true,
    clip: Boolean = true,
    isPlaying: Boolean = false,
    hideExplicit: Boolean = AppearancePreferences.hideExplicit,
    enableSwipe: Boolean = true
) {
    val extras = remember(song) { song.mediaMetadata.extras?.songBundle }

    SongItem(
        modifier = modifier,
        thumbnailUrl = song.mediaMetadata.artworkUri?.thumbnail(thumbnailSize.px)?.toString(),
        title = song.mediaMetadata.title?.toString(),
        authors = song.mediaMetadata.artist?.toString(),
        duration = extras?.durationText,
        explicit = extras?.explicit == true,
        thumbnailSize = thumbnailSize,
        onThumbnailContent = onThumbnailContent,
        trailingContent = trailingContent,
        showDuration = showDuration,
        clip = clip,
        isPlaying = isPlaying,
        hideExplicit = hideExplicit,
        swipeKey = if (enableSwipe) song.mediaId else null,
        swipeMediaItem = if (enableSwipe) {
            { song }
        } else null
    )
}

@Composable
fun SongItem(
    song: Song,
    thumbnailSize: Dp,
    modifier: Modifier = Modifier,
    index: Int? = null,
    onThumbnailContent: @Composable (BoxScope.() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    showDuration: Boolean = true,
    clip: Boolean = true,
    isPlaying: Boolean = false,
    hideExplicit: Boolean = AppearancePreferences.hideExplicit,
    enableSwipe: Boolean = true,
    onSwipeLeftSecondary: (() -> Unit)? = null
) = SongItem(
    modifier = modifier,
    index = index,
    thumbnailUrl = song.thumbnailUrl?.thumbnail(thumbnailSize.px),
    title = song.title,
    authors = song.artistsText,
    duration = song.durationText,
    explicit = song.explicit,
    thumbnailSize = thumbnailSize,
    onThumbnailContent = onThumbnailContent,
    trailingContent = trailingContent,
    showDuration = showDuration,
    clip = clip,
    isPlaying = isPlaying,
    hideExplicit = hideExplicit,
    swipeKey = if (enableSwipe) song.id else null,
    swipeMediaItem = if (enableSwipe) {
        { song.asMediaItem }
    } else null,
    onSwipeLeftSecondary = onSwipeLeftSecondary
)

@Composable
fun SongItem(
    thumbnailUrl: String?,
    title: String?,
    authors: String?,
    duration: String?,
    explicit: Boolean,
    thumbnailSize: Dp,
    modifier: Modifier = Modifier,
    index: Int? = null,
    onThumbnailContent: @Composable (BoxScope.() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    showDuration: Boolean = true,
    clip: Boolean = true,
    isPlaying: Boolean = false,
    hideExplicit: Boolean = AppearancePreferences.hideExplicit,
    swipeKey: String? = null,
    swipeMediaItem: (() -> MediaItem)? = null,
    onSwipeLeftSecondary: (() -> Unit)? = null
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current

    SongItem(
        title = title,
        authors = authors,
        duration = duration,
        explicit = explicit,
        thumbnailSize = thumbnailSize,
        thumbnailContent = {
            Box(
                modifier = Modifier
                    .clip(thumbnailShape)
                    .background(colorPalette.background1)
                    .fillMaxSize()
            ) {
                AsyncImage(
                    model = thumbnailUrl,
                    error = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (index != null) {
                    Box(
                        modifier = Modifier
                            .background(color = Color.Black.copy(alpha = 0.75f))
                            .fillMaxSize()
                    )
                    BasicText(
                        text = "${index + 1}",
                        style = typography.xs.semiBold.copy(color = Color.White),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            onThumbnailContent?.invoke(this)
        },
        modifier = modifier,
        trailingContent = trailingContent,
        showDuration = showDuration,
        clip = clip,
        isPlaying = isPlaying,
        hideExplicit = hideExplicit,
        swipeKey = swipeKey,
        swipeMediaItem = swipeMediaItem,
        onSwipeLeftSecondary = onSwipeLeftSecondary
    )
}

@Composable
private fun SwipeableSongBox(
    swipeKey: String?,
    mediaItem: (() -> MediaItem)?,
    onSwipeLeftSecondary: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit
) {
    val slot = remember { movableContentOf(content) }
    if (!AppearancePreferences.swipeActions || (mediaItem == null && onSwipeLeftSecondary == null)) {
        slot(modifier)
        return
    }

    val binder = LocalPlayerServiceBinder.current
    val (colorPalette, _, _, _) = LocalAppearance.current
    val haptic = rememberHapticFeedback()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var boxWidth by remember { mutableFloatStateOf(0f) }
    var offset by remember(swipeKey) { mutableFloatStateOf(0f) }
    var heightFraction by remember(swipeKey) { mutableFloatStateOf(1f) }
    var stage by remember(swipeKey) { mutableIntStateOf(0) }
    var collapsing by remember(swipeKey) { mutableStateOf(false) }
    var lockedDir by remember(swipeKey) { mutableIntStateOf(0) }
    var releaseId by remember(swipeKey) { mutableIntStateOf(0) }
    var releaseJob by remember(swipeKey) { mutableStateOf<Job?>(null) }
    val currentMediaItem by rememberUpdatedState(mediaItem)
    val currentLeftSecondary by rememberUpdatedState(onSwipeLeftSecondary)

    val revealWidthPx = with(density) { 88.dp.toPx() }
    val armAt = revealWidthPx * 0.62f
    val secondaryArmAt = with(density) { minOf(boxWidth * 0.45f, 160.dp.toPx()) }
    val secondaryMaxLeft = with(density) { minOf(boxWidth * 0.54f, 196.dp.toPx()) }

    DisposableEffect(swipeKey) {
        onDispose { releaseJob?.cancel() }
    }

    fun release(cancelled: Boolean) {
        val secondary = currentLeftSecondary
        val isSecondaryTriggered = !cancelled && offset < 0f && secondary != null &&
            boxWidth > 0f && abs(offset) >= secondaryArmAt
        val itemProvider = currentMediaItem
        val action: (() -> Unit)? = when {
            cancelled || boxWidth <= 0f || abs(offset) < armAt -> null
            isSecondaryTriggered -> secondary
            offset < 0f -> itemProvider?.let { provider -> { binder?.player?.enqueue(provider()) } }
            else -> itemProvider?.let { provider -> { binder?.player?.addNext(provider()) } }
        }
        stage = 0
        lockedDir = 0
        val id = ++releaseId
        releaseJob?.cancel()
        releaseJob = scope.launch {
            val motion = Animatable(offset)
            try {
                if (action != null) {
                    haptic.performConfirmHaptic()
                    action()
                    if (isSecondaryTriggered) {
                        collapsing = true
                        motion.animateTo(
                            targetValue = -boxWidth,
                            animationSpec = tween(160, easing = FastOutSlowInEasing)
                        ) { offset = value }
                        val collapse = Animatable(1f)
                        collapse.animateTo(0f, tween(150, easing = FastOutSlowInEasing)) {
                            heightFraction = value
                        }
                        delay(2_000)
                        heightFraction = 1f
                        collapsing = false
                    }
                }
                motion.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(180, easing = FastOutSlowInEasing)
                ) { offset = value }
            } finally {
                if (releaseId == id) {
                    offset = 0f
                    heightFraction = 1f
                    collapsing = false
                }
            }
        }
    }

    val enqueueLabel = stringResource(R.string.enqueue)
    val playNextLabel = stringResource(R.string.play_next)
    val removeLabel = stringResource(R.string.remove_from_playlist)

    Box(
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val fraction = if (collapsing) heightFraction else 1f
                val targetHeight = (placeable.height * fraction).roundToInt()
                    .coerceAtLeast(if (collapsing) 1 else 0)
                layout(placeable.width, targetHeight) {
                    placeable.place(0, 0)
                }
            }
            .onSizeChanged { boxWidth = it.width.toFloat() }
            .semantics {
                customActions = buildList {
                    currentMediaItem?.let { provider ->
                        add(
                            CustomAccessibilityAction(enqueueLabel) {
                                binder?.player?.enqueue(provider())
                                true
                            }
                        )
                        add(
                            CustomAccessibilityAction(playNextLabel) {
                                binder?.player?.addNext(provider())
                                true
                            }
                        )
                    }
                    currentLeftSecondary?.let { remove ->
                        add(
                            CustomAccessibilityAction(removeLabel) {
                                remove()
                                true
                            }
                        )
                    }
                }
            }
            .pointerInput(swipeKey, mediaItem != null, onSwipeLeftSecondary != null) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        ++releaseId
                        releaseJob?.cancel()
                        collapsing = false
                        heightFraction = 1f
                        stage = 0
                        lockedDir = 0
                    },
                    onDragEnd = { release(cancelled = false) },
                    onDragCancel = { release(cancelled = true) },
                    onHorizontalDrag = { _, amount ->
                        if (lockedDir == 0 && amount != 0f) {
                            lockedDir = if (amount < 0f) -1 else 1
                        }
                        val canLeft = currentMediaItem != null || currentLeftSecondary != null
                        val maxLeft = if (currentLeftSecondary != null) secondaryMaxLeft else revealWidthPx
                        val minOffset = if (lockedDir <= 0 && canLeft) -maxLeft else 0f
                        val maxOffset = if (lockedDir >= 0 && currentMediaItem != null) revealWidthPx else 0f
                        offset = (offset + amount).coerceIn(minOffset, maxOffset)
                        val travelled = abs(offset)
                        val canSecondary = offset < 0f && currentLeftSecondary != null && boxWidth > 0f
                        val nextStage = when {
                            canSecondary && travelled >= secondaryArmAt -> 2
                            stage == 2 && canSecondary && travelled >= secondaryArmAt * 0.85f -> 2
                            travelled >= armAt -> 1
                            stage > 0 && travelled >= armAt * 0.8f -> 1
                            else -> 0
                        }
                        if (nextStage != stage) {
                            if (nextStage > 0) haptic.performThresholdHaptic()
                            stage = nextStage
                        }
                    }
                )
            }
    ) {
        val showSwipeReveal by remember(swipeKey) { derivedStateOf { offset != 0f && !collapsing } }
        val isEndToStart by remember(swipeKey) { derivedStateOf { offset < 0f } }
        if (showSwipeReveal) {
            val pillAlpha by animateFloatAsState(if (stage > 0) 0.24f else 0.14f, label = "")
            val armedScale by animateFloatAsState(
                targetValue = when (stage) {
                    2 -> 1.18f
                    1 -> 1.1f
                    else -> 1f
                },
                label = ""
            )
            val isSecondaryArmed = isEndToStart && onSwipeLeftSecondary != null && stage == 2
            val icon = when {
                isSecondaryArmed -> R.drawable.trash
                isEndToStart -> R.drawable.enqueue
                else -> R.drawable.play_skip_forward
            }
            val tint by animateColorAsState(
                targetValue = if (isSecondaryArmed) colorPalette.red else colorPalette.accent,
                label = ""
            )

            Box(
                contentAlignment = if (isEndToStart) Alignment.CenterEnd else Alignment.CenterStart,
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = Dimensions.items.horizontalPadding)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            val progress = (abs(offset) / armAt).coerceIn(0f, 1f)
                            val revealScale = progress * armedScale
                            alpha = progress
                            scaleX = revealScale
                            scaleY = revealScale
                        }
                        .background(
                            color = tint.copy(alpha = pillAlpha),
                            shape = CircleShape
                        )
                ) {
                    Image(
                        painter = painterResource(icon),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(tint),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Box(modifier = Modifier.graphicsLayer { translationX = offset }) {
            slot(Modifier)
        }
    }
}

@Composable
fun SongItem(
    title: String?,
    authors: String?,
    duration: String?,
    explicit: Boolean,
    thumbnailSize: Dp,
    thumbnailContent: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null,
    showDuration: Boolean = true,
    clip: Boolean = true,
    isPlaying: Boolean = false,
    hideExplicit: Boolean = AppearancePreferences.hideExplicit,
    swipeKey: String? = null,
    swipeMediaItem: (() -> MediaItem)? = null,
    onSwipeLeftSecondary: (() -> Unit)? = null
) {
    if (hideExplicit && explicit) return

    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current

    val backgroundColorState = animateColorAsState(
        targetValue = if (isPlaying) colorPalette.songHighlight else Color.Transparent,
        label = ""
    )

    SwipeableSongBox(
        swipeKey = swipeKey,
        mediaItem = swipeMediaItem,
        onSwipeLeftSecondary = onSwipeLeftSecondary,
        modifier = modifier
    ) { itemModifier ->
        ItemContainer(
            alternative = false,
            thumbnailSize = thumbnailSize,
            modifier = itemModifier
                // shaped on its own, because rows the screen padded inwards sit inside the clip below,
                // where its rounding cannot reach - the highlight stayed a bare rectangle there
                .drawBehind {
                    val color = backgroundColorState.value
                    if (color.alpha > 0f) {
                        drawOutline(
                            outline = thumbnailShape.createOutline(size, layoutDirection, this),
                            color = color
                        )
                    }
                }
                .let {
                    if (clip) Modifier.clip(thumbnailShape) then it
                    else it
                }
        ) {
            Box(
                modifier = Modifier.size(thumbnailSize),
                content = thumbnailContent
            )

            ItemInfoContainer {
                trailingContent?.let {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BasicText(
                            text = title.orEmpty(),
                            style = typography.xs.semiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        it()
                    }
                } ?: BasicText(
                    text = title.orEmpty(),
                    style = typography.xs.semiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        authors?.let {
                            BasicText(
                                text = authors,
                                style = typography.xs.semiBold.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(
                                    weight = 1f,
                                    fill = false
                                )
                            )
                        }

                        if (explicit) Image(
                            painter = painterResource(R.drawable.explicit),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorPalette.text),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    if (showDuration) duration?.let {
                        BasicText(
                            text = duration,
                            style = typography.xxs.secondary.medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SongItemPlaceholder(
    thumbnailSize: Dp,
    modifier: Modifier = Modifier
) = ItemContainer(
    alternative = false,
    thumbnailSize = thumbnailSize,
    modifier = modifier
) {
    val (colorPalette, _, _, thumbnailShape) = LocalAppearance.current

    Spacer(
        modifier = Modifier
            .background(color = colorPalette.shimmer, shape = thumbnailShape)
            .size(thumbnailSize)
    )

    ItemInfoContainer {
        TextPlaceholder()
        TextPlaceholder()
    }
}
