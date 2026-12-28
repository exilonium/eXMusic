package app.exmusic.exilonium.ui.screens.player

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SnapshotMutationPolicy
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import app.exmusic.compose.persist.PersistMapCleanup
import app.exmusic.compose.routing.OnGlobalRoute
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.ThumbnailRoundness
import app.exmusic.core.ui.collapsedPlayerProgressBar
import app.exmusic.core.ui.utils.isLandscape
import app.exmusic.core.ui.utils.px
import app.exmusic.core.ui.utils.roundedShape
import app.exmusic.core.ui.utils.songBundle
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.Dependencies
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.ui.toUiMedia
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.service.PlayerService
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.ui.components.AuroraBackground
import app.exmusic.exilonium.ui.components.BottomSheet
import app.exmusic.exilonium.ui.components.BottomSheetState
import app.exmusic.exilonium.ui.components.LocalMenuState
import app.exmusic.exilonium.ui.components.rememberBottomSheetState
import app.exmusic.exilonium.ui.components.themed.BaseMediaItemMenu
import app.exmusic.exilonium.ui.components.themed.IconButton
import app.exmusic.exilonium.ui.components.themed.SecondaryTextButton
import app.exmusic.exilonium.ui.components.themed.SliderDialog
import app.exmusic.exilonium.ui.components.themed.SliderDialogBody
import app.exmusic.exilonium.ui.modifiers.PinchDirection
import app.exmusic.exilonium.ui.modifiers.onSwipe
import app.exmusic.exilonium.ui.modifiers.pinchToToggle
import app.exmusic.exilonium.utils.DisposableListener
import app.exmusic.exilonium.utils.Pip
import app.exmusic.exilonium.utils.bold
import app.exmusic.exilonium.utils.color
import app.exmusic.exilonium.utils.forceSeekToNext
import app.exmusic.exilonium.utils.forceSeekToPrevious
import app.exmusic.exilonium.utils.formatAsDuration
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performDragEndHaptic
import app.exmusic.exilonium.utils.performDragStartHaptic
import app.exmusic.exilonium.utils.performToggleHaptic
import app.exmusic.exilonium.utils.positionAndDurationState
import app.exmusic.exilonium.utils.rememberEqualizerLauncher
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.rememberPipHandler
import app.exmusic.exilonium.utils.seamlessPlay
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.shouldBePlaying
import app.exmusic.exilonium.utils.thumbnail
import app.exmusic.exilonium.utils.toast
import app.exmusic.providers.innertube.models.NavigationEndpoint
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.absoluteValue
import kotlin.math.roundToLong

@Composable
fun Player(
    layoutState: BottomSheetState,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 12.dp
    ),
    windowInsets: WindowInsets = WindowInsets.systemBars
) = with(PlayerPreferences) {
    val menuState = LocalMenuState.current
    val (colorPalette, typography, thumbnailCornerSize) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current

    val pipHandler = rememberPipHandler()

    PersistMapCleanup(prefix = "queue/suggestions")

    val activePlayer = binder?.player
    var mediaItem by remember(binder, activePlayer) {
        mutableStateOf(
            value = activePlayer?.currentMediaItem,
            policy = neverEqualPolicy()
        )
    }
    var shouldBePlaying by remember(binder, activePlayer) {
        mutableStateOf(activePlayer?.shouldBePlaying == true)
    }

    val activeMediaItem = mediaItem ?: Dependencies.initialQueueItem.takeIf { binder == null }

    var likedAt by remember(activeMediaItem) {
        mutableStateOf(
            value = null,
            policy = object : SnapshotMutationPolicy<Long?> {
                override fun equivalent(a: Long?, b: Long?): Boolean {
                    activeMediaItem?.mediaId?.let {
                        query {
                            Database.like(it, b)
                        }
                    }
                    return a == b
                }
            }
        )
    }

    LaunchedEffect(activeMediaItem) {
        activeMediaItem?.mediaId?.let { mediaId ->
            Database
                .likedAt(mediaId)
                .distinctUntilChanged()
                .collect { likedAt = it }
        }
    }

    binder?.player.DisposableListener {
        object : Player.Listener {
            override fun onMediaItemTransition(newMediaItem: MediaItem?, reason: Int) {
                mediaItem = newMediaItem
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                mediaItem = player.currentMediaItem
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                shouldBePlaying = player.shouldBePlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                shouldBePlaying = player.shouldBePlaying
            }
        }
    }

    val positionAndDuration = binder?.player.positionAndDurationState()
    val metadata = remember(activeMediaItem) { activeMediaItem?.mediaMetadata }
    val extras = remember(metadata) { metadata?.extras?.songBundle }

    val horizontalBottomPaddingValues = windowInsets
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        .asPaddingValues()

    OnGlobalRoute { if (layoutState.expanded) layoutState.collapseSoft() }

    if (activeMediaItem != null) BottomSheet(
        state = layoutState,
        modifier = modifier.fillMaxSize(),
        onDismiss = {
            binder?.let { onDismiss(it) }
            layoutState.dismissSoft()
        },
        backHandlerEnabled = !menuState.isDisplayed,
        preserveContentWhenCollapsed = true,
        collapsedContent = { innerModifier ->
            var scrubbing by remember { mutableStateOf(false) }
            var scrubPosition by remember { mutableLongStateOf(0L) }
            val currentPosition by rememberUpdatedState(positionAndDuration.value.first)
            val currentDuration by rememberUpdatedState(positionAndDuration.value.second)
            val currentBinder by rememberUpdatedState(binder)
            val currentHapticFeedback by rememberUpdatedState(rememberHapticFeedback())

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .let { modifier ->
                        if (horizontalSwipeToClose) modifier.onSwipe(
                            animateOffset = true,
                            onSwipeOut = { animationJob ->
                                binder?.let { onDismiss(it) }
                                animationJob.join()
                                layoutState.dismissSoft()
                            }
                        ) else modifier
                    }
                    .fillMaxSize()
                    .clip(shape)
                    .background(colorPalette.background1)
                    .drawBehind {
                        val (position, duration) = positionAndDuration.value
                        val activePos = if (scrubbing) scrubPosition else position
                        drawRect(
                            color = colorPalette.collapsedPlayerProgressBar,
                            topLeft = Offset.Zero,
                            size = Size(
                                width = runCatching {
                                    size.width * (activePos.toFloat() / duration.absoluteValue)
                                }.getOrElse { 0f },
                                height = size.height
                            )
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                if (currentDuration > 0L) {
                                    scrubPosition = currentPosition.coerceIn(0L, currentDuration)
                                    scrubbing = true
                                    currentHapticFeedback.performDragStartHaptic()
                                }
                            },
                            onDragEnd = {
                                if (scrubbing) {
                                    currentBinder?.player?.seekTo(scrubPosition)
                                    currentHapticFeedback.performDragEndHaptic()
                                    scrubbing = false
                                }
                            },
                            onDragCancel = { scrubbing = false }
                        ) { _, dragAmount ->
                            if (!scrubbing || currentDuration <= 0L) return@detectDragGesturesAfterLongPress
                            val delta = ((dragAmount.x / size.width) * currentDuration).roundToLong()
                            scrubPosition = (scrubPosition + delta).coerceIn(0L, currentDuration)
                        }
                    }
                    .then(innerModifier)
                    .padding(horizontalBottomPaddingValues)
            ) {
                Spacer(modifier = Modifier.width(2.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.height(Dimensions.items.collapsedPlayerHeight)
                ) {
                    AsyncImage(
                        model = metadata?.artworkUri?.thumbnail(Dimensions.thumbnails.song.px),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .clip(thumbnailCornerSize.coerceAtMost(ThumbnailRoundness.Heavy.dp).roundedShape)
                            .background(colorPalette.background0)
                            .size(48.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .height(Dimensions.items.collapsedPlayerHeight)
                        .weight(1f)
                ) {
                    AnimatedContent(
                        targetState = metadata?.title?.toString().orEmpty(),
                        label = "",
                        transitionSpec = { fadeIn() togetherWith fadeOut() }
                    ) { text ->
                        BasicText(
                            text = text,
                            style = typography.xs.semiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedVisibility(visible = scrubbing || metadata?.artist != null) {
                        AnimatedContent(
                            targetState = if (scrubbing) null else metadata?.artist?.toString().orEmpty(),
                            label = "",
                            transitionSpec = { fadeIn() togetherWith fadeOut() }
                        ) { artistText ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                BasicText(
                                    text = artistText
                                        ?: "${formatAsDuration(scrubPosition)} / ${
                                            formatAsDuration(positionAndDuration.value.second)
                                        }",
                                    style = typography.xs.semiBold.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                AnimatedVisibility(visible = artistText != null && extras?.explicit == true) {
                                    Image(
                                        painter = painterResource(R.drawable.explicit),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colorPalette.text),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(2.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(Dimensions.items.collapsedPlayerHeight)
                ) {
                    AnimatedVisibility(visible = isShowingPrevButtonCollapsed) {
                        IconButton(
                            icon = R.drawable.play_skip_back,
                            color = colorPalette.text,
                            onClick = { binder?.player?.forceSeekToPrevious() },
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clickable(
                                onClick = {
                                    currentHapticFeedback.performConfirmHaptic()
                                    if (shouldBePlaying) binder?.player?.pause()
                                    else {
                                        if (binder?.player?.playbackState == Player.STATE_IDLE) binder.player.prepare()
                                        binder?.player?.play()
                                    }
                                },
                                indication = ripple(bounded = false),
                                interactionSource = remember { MutableInteractionSource() }
                            )
                            .clip(CircleShape)
                    ) {
                        AnimatedPlayPauseButton(
                            playing = shouldBePlaying,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .size(23.dp)
                        )
                    }

                    IconButton(
                        icon = R.drawable.play_skip_forward,
                        color = colorPalette.text,
                        onClick = { binder?.player?.forceSeekToNext() },
                        modifier = Modifier
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                            .size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))
            }
        }
    ) {
        var isShowingStatsForNerds by rememberSaveable { mutableStateOf(false) }
        var isShowingLyricsDialog by rememberSaveable { mutableStateOf(false) }
        var hideLyricsControls by rememberSaveable(isShowingLyricsDialog) { mutableStateOf(false) }
        var lockLyricsControls by rememberSaveable { mutableStateOf(false) }
        val playerBottomSheetState = rememberBottomSheetState(
            dismissedBound = 64.dp + horizontalBottomPaddingValues.calculateBottomPadding(),
            expandedBound = layoutState.expandedBound
        )
        LaunchedEffect(
            isShowingLyricsDialog,
            hideLyricsControls,
            lockLyricsControls,
            shouldBePlaying,
            playerBottomSheetState.collapsed
        ) {
            if (
                isShowingLyricsDialog &&
                !hideLyricsControls &&
                !lockLyricsControls &&
                shouldBePlaying &&
                playerBottomSheetState.collapsed
            ) {
                delay(4000L)
                hideLyricsControls = true
            }
        }
        val lyricsProgress by animateFloatAsState(
            targetValue = if (isShowingLyricsDialog) 1f else 0f,
            animationSpec = tween(280, easing = FastOutSlowInEasing),
            label = "lyricsProgress"
        )
        val controlsWeight by animateFloatAsState(
            targetValue = if (
                isShowingLyricsDialog &&
                hideLyricsControls &&
                playerBottomSheetState.collapsed
            ) 0.001f else 1f,
            animationSpec = tween(280, easing = FastOutSlowInEasing),
            label = "controlsWeight"
        )
        val containerBottomPadding = lerp(0.dp, playerBottomSheetState.collapsedBound, controlsWeight)

        if (AppearancePreferences.aurora) AuroraBackground(
            artworkUri = metadata?.artworkUri,
            fallbackColor = colorPalette.background0,
            animate = !layoutState.collapsed && shouldBePlaying,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
        ) else Spacer(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(colorPalette.background0)
        )

        if (lyricsProgress > 0f) Spacer(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.06f * lyricsProgress),
                            Color.Black.copy(alpha = 0.14f * lyricsProgress)
                        )
                    )
                )
        )

        val containerModifier = Modifier
            .clip(shape)
            .padding(
                windowInsets
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    .asPaddingValues()
            )
            .padding(bottom = containerBottomPadding)

        val thumbnailContent: @Composable (modifier: Modifier) -> Unit = { innerModifier ->
            Pip(
                numerator = 1,
                denominator = 1,
                modifier = innerModifier
            ) {
                Thumbnail(
                    isShowingLyrics = isShowingLyrics && !isShowingLyricsDialog && lyricsProgress == 0f,
                    onShowLyrics = { if (!isShowingLyricsDialog) isShowingLyrics = it },
                    isShowingStatsForNerds = isShowingStatsForNerds,
                    onShowStatsForNerds = { isShowingStatsForNerds = it },
                    onOpenDialog = { isShowingLyricsDialog = true },
                    likedAt = likedAt,
                    setLikedAt = { likedAt = it },
                    modifier = Modifier
                        .nestedScroll(layoutState.preUpPostDownNestedScrollConnection)
                        .pinchToToggle(
                            key = isShowingLyricsDialog,
                            direction = PinchDirection.Out,
                            threshold = 1.05f,
                            onPinch = {
                                if (isShowingLyrics) isShowingLyricsDialog = true
                            }
                        )
                        .pinchToToggle(
                            key = isShowingLyricsDialog,
                            direction = PinchDirection.In,
                            threshold = .95f,
                            onPinch = {
                                pipHandler.enterPictureInPictureMode()
                            }
                        )
                )
            }
        }

        val controlsContent: @Composable (modifier: Modifier) -> Unit = { innerModifier ->
            val (position, duration) = positionAndDuration.value
            Controls(
                media = mediaItem?.toUiMedia(duration),
                binder = binder,
                likedAt = likedAt,
                setLikedAt = { likedAt = it },
                shouldBePlaying = shouldBePlaying,
                isSeekBarActive = shouldBePlaying && !layoutState.collapsed,
                position = position,
                modifier = innerModifier,
                isFullScreenLyrics = isShowingLyricsDialog
            )
        }

        val topAreaContent: @Composable () -> Unit = {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val collapsedSize = 48.dp
                val collapsedX = 20.dp
                val collapsedY = 12.dp
                val hPad = if (isLandscape) 32.dp else 64.dp
                val vPad = if (isLandscape) 0.dp else 16.dp
                val expandedSize = minOf(maxWidth - hPad, maxHeight - vPad).coerceAtLeast(collapsedSize)
                val expandedX = (maxWidth - expandedSize) / 2f
                val expandedY = (maxHeight - expandedSize) / 2f

                val artworkSize = lerp(expandedSize, collapsedSize, lyricsProgress)
                val artworkX = lerp(expandedX, collapsedX, lyricsProgress)
                val artworkY = lerp(expandedY, collapsedY, lyricsProgress)

                val lyricsPanelVisible = isShowingLyricsDialog && lyricsProgress >= 0.99f
                val lyricsPanelAlpha by animateFloatAsState(
                    targetValue = if (lyricsPanelVisible) 1f else 0f,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "lyricsPanelAlpha"
                )

                if (isShowingLyricsDialog || lyricsProgress > 0f) Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { if (lyricsPanelVisible) IntOffset.Zero else IntOffset(100_000, 0) }
                        .graphicsLayer { alpha = if (lyricsPanelVisible) lyricsPanelAlpha else 0f }
                ) {
                    LyricsDialog(
                        onDismiss = { isShowingLyricsDialog = false },
                        hideControls = hideLyricsControls,
                        onToggleControls = { hideLyricsControls = !hideLyricsControls },
                        onShowControls = { hideLyricsControls = false },
                        onHideControls = { hideLyricsControls = true }
                    )
                }

                thumbnailContent(
                    Modifier
                        .offset { IntOffset(artworkX.roundToPx(), artworkY.roundToPx()) }
                        .size(artworkSize)
                        .zIndex(1f)
                )

                if (lyricsProgress > 0f && metadata != null) {
                    val headerStart = collapsedX + collapsedSize + 12.dp
                    val titleX = lerp(expandedX, headerStart, lyricsProgress)
                    val titleY = lerp(
                        (expandedY + expandedSize + 12.dp).coerceAtMost(maxHeight - 40.dp),
                        collapsedY + 4.dp,
                        lyricsProgress
                    )
                    val titleAlpha = ((lyricsProgress - 0.3f) / 0.7f).coerceIn(0f, 1f)
                    val titleScale = 1f + 0.12f * (1f - lyricsProgress)

                    Column(
                        modifier = Modifier
                            .offset { IntOffset(titleX.roundToPx(), titleY.roundToPx()) }
                            .width((maxWidth - headerStart - 64.dp).coerceAtLeast(120.dp))
                            .graphicsLayer {
                                alpha = titleAlpha
                                scaleX = titleScale
                                scaleY = titleScale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .zIndex(1f)
                    ) {
                        BasicText(
                            text = metadata.title?.toString().orEmpty(),
                            style = typography.s.bold.color(Color.White),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        metadata.artist?.toString()?.takeIf { it.isNotBlank() }?.let { artist ->
                            BasicText(
                                text = artist,
                                style = typography.xs.medium.color(Color.White.copy(alpha = 0.7f)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        val topPadding by animateDpAsState(
            targetValue = if (isShowingLyricsDialog) 8.dp else 54.dp,
            animationSpec = tween(280, easing = FastOutSlowInEasing),
            label = "topPadding"
        )
        val topWeight by animateFloatAsState(
            targetValue = if (isShowingLyricsDialog) 3.6f else 1.25f,
            animationSpec = tween(280, easing = FastOutSlowInEasing),
            label = "topWeight"
        )

        if (isLandscape) Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = containerModifier.padding(top = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(if (isShowingLyricsDialog) 1.2f else 0.66f)
                    .padding(bottom = 16.dp)
            ) {
                topAreaContent()
            }

            if (controlsWeight > 0.01f) controlsContent(
                Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxHeight()
                    .weight(controlsWeight)
                    .graphicsLayer { alpha = controlsWeight }
            )
        } else Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = containerModifier.padding(top = topPadding)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(topWeight)
            ) {
                topAreaContent()
            }

            if (controlsWeight > 0.01f) controlsContent(
                Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth()
                    .weight(controlsWeight)
                    .graphicsLayer { alpha = controlsWeight }
            )
        }

        var audioDialogOpen by rememberSaveable { mutableStateOf(false) }

        if (audioDialogOpen) SliderDialog(
            onDismiss = { audioDialogOpen = false },
            title = stringResource(R.string.playback_settings)
        ) {
            SliderDialogBody(
                provideState = { remember(speed) { mutableFloatStateOf(speed) } },
                onSlideComplete = { speed = it },
                min = 0f,
                max = 2f,
                toDisplay = {
                    if (it <= 0.01f) stringResource(R.string.minimum_speed_value)
                    else stringResource(R.string.format_multiplier, "%.2f".format(it))
                },
                steps = 39,
                label = stringResource(R.string.playback_speed)
            )
            SliderDialogBody(
                provideState = { remember(pitch) { mutableFloatStateOf(pitch) } },
                onSlideComplete = { pitch = it },
                min = 0f,
                max = 2f,
                toDisplay = {
                    if (it <= 0.01f) stringResource(R.string.minimum_speed_value)
                    else stringResource(R.string.format_multiplier, "%.2f".format(it))
                },
                steps = 39,
                label = stringResource(R.string.playback_pitch)
            )
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val resetHaptic = rememberHapticFeedback()
                SecondaryTextButton(
                    text = stringResource(R.string.reset),
                    onClick = {
                        resetHaptic.performConfirmHaptic()
                        speed = 1f
                        pitch = 1f
                    }
                )
            }
        }

        var boostDialogOpen by rememberSaveable { mutableStateOf(false) }

        if (boostDialogOpen) {
            fun submit(state: Float) = transaction {
                mediaItem?.mediaId?.let { mediaId ->
                    Database.setLoudnessBoost(
                        songId = mediaId,
                        loudnessBoost = state.takeUnless { it == 0f }
                    )
                }
            }

            SliderDialog(
                onDismiss = { boostDialogOpen = false },
                title = stringResource(R.string.volume_boost)
            ) {
                SliderDialogBody(
                    provideState = {
                        val state = remember { mutableFloatStateOf(0f) }

                        LaunchedEffect(mediaItem) {
                            mediaItem?.mediaId?.let { mediaId ->
                                Database
                                    .loudnessBoost(mediaId)
                                    .distinctUntilChanged()
                                    .collect { state.floatValue = it ?: 0f }
                            }
                        }

                        state
                    },
                    onSlideComplete = { submit(it) },
                    min = -20f,
                    max = 20f,
                    toDisplay = { stringResource(R.string.format_db, "%.2f".format(it)) }
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SecondaryTextButton(
                        text = stringResource(R.string.reset),
                        onClick = { submit(0f) }
                    )
                }
            }
        }

        if (binder != null) Queue(
            layoutState = playerBottomSheetState,
            binder = binder,
            beforeContent = {
                val isNewLayout = playerLayout == PlayerPreferences.PlayerLayout.New
                if (isNewLayout) IconButton(
                    onClick = { trackLoopEnabled = !trackLoopEnabled },
                    icon = R.drawable.infinite,
                    enabled = trackLoopEnabled,
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .size(20.dp)
                ) else IconButton(
                    onClick = { isShowingLyricsDialog = !isShowingLyricsDialog },
                    icon = R.drawable.lyrics,
                    color = colorPalette.text,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            colorPalette.text.copy(
                                alpha = if (isShowingLyricsDialog) 0.18f else 0f
                            )
                        )
                        .padding(10.dp)
                        .size(20.dp)
                )

                AnimatedVisibility(
                    visible = isShowingLyricsDialog,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    val context = LocalContext.current
                    val haptic = rememberHapticFeedback()

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (lockLyricsControls) colorPalette.accent
                                else colorPalette.text.copy(alpha = 0.14f)
                            )
                            .clickable {
                                lockLyricsControls = !lockLyricsControls
                                if (lockLyricsControls) hideLyricsControls = false
                                haptic.performToggleHaptic(lockLyricsControls)
                                context.toast(
                                    if (lockLyricsControls) R.string.lyrics_controls_locked
                                    else R.string.lyrics_controls_unlocked
                                )
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.lock),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(
                                if (lockLyricsControls) colorPalette.onAccent else colorPalette.text
                            ),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            },
            afterContent = {
                IconButton(
                    icon = R.drawable.ellipsis_horizontal,
                    color = colorPalette.text,
                    onClick = {
                        mediaItem?.let {
                            menuState.display {
                                PlayerMenu(
                                    onDismiss = menuState::hide,
                                    mediaItem = it,
                                    binder = binder,
                                    onShowSpeedDialog = { audioDialogOpen = true },
                                    onShowNormalizationDialog = {
                                        boostDialogOpen = true
                                    }.takeIf { volumeNormalization }
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .size(20.dp)
                )
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    alpha = controlsWeight
                    translationY = playerBottomSheetState.collapsedBound.toPx() * (1f - controlsWeight)
                },
            shape = shape
        )
    }
}

@Composable
@OptIn(UnstableApi::class)
private fun PlayerMenu(
    binder: PlayerService.Binder,
    mediaItem: MediaItem,
    onDismiss: () -> Unit,
    onShowSpeedDialog: (() -> Unit)? = null,
    onShowNormalizationDialog: (() -> Unit)? = null
) {
    val launchEqualizer by rememberEqualizerLauncher(audioSessionId = { binder.player.audioSessionId })

    BaseMediaItemMenu(
        mediaItem = mediaItem,
        onStartRadio = {
            binder.stopRadio()
            binder.player.seamlessPlay(mediaItem)
            binder.setupRadio(NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId))
        },
        onGoToEqualizer = launchEqualizer,
        onShowSleepTimer = {},
        onDismiss = onDismiss,
        onShowSpeedDialog = onShowSpeedDialog,
        onShowNormalizationDialog = onShowNormalizationDialog
    )
}

private fun onDismiss(binder: PlayerService.Binder) {
    binder.stopRadio()
    binder.player.clearMediaItems()
}
