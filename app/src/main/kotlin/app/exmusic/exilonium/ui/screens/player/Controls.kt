package app.exmusic.exilonium.ui.screens.player

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.media3.common.Player
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.favoritesIcon
import app.exmusic.core.ui.utils.px
import app.exmusic.core.ui.utils.roundedShape
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Info
import app.exmusic.exilonium.models.ui.UiMedia
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.service.PlayerService
import app.exmusic.exilonium.ui.components.FadingRow
import app.exmusic.exilonium.ui.components.SeekBar
import app.exmusic.exilonium.ui.components.themed.BigIconButton
import app.exmusic.exilonium.ui.components.themed.IconButton
import app.exmusic.exilonium.ui.screens.artistRoute
import app.exmusic.exilonium.utils.bold
import app.exmusic.exilonium.utils.forceSeekToNext
import app.exmusic.exilonium.utils.forceSeekToPrevious
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.performToggleHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.exilonium.utils.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DefaultOffset = 24.dp

@Composable
fun Controls(
    media: UiMedia?,
    binder: PlayerService.Binder?,
    likedAt: Long?,
    setLikedAt: (Long?) -> Unit,
    shouldBePlaying: Boolean,
    position: Long,
    modifier: Modifier = Modifier,
    isSeekBarActive: Boolean = shouldBePlaying,
    layout: PlayerPreferences.PlayerLayout = PlayerPreferences.playerLayout,
    isFullScreenLyrics: Boolean = false
) {
    val shouldBePlayingTransition = updateTransition(
        targetState = shouldBePlaying,
        label = "shouldBePlaying"
    )

    val playButtonRadius by shouldBePlayingTransition.animateDp(
        transitionSpec = { tween(durationMillis = 100, easing = LinearEasing) },
        label = "playPauseRoundness",
        targetValueByState = { if (it) 16.dp else 32.dp }
    )

    if (media != null && binder != null) when (layout) {
        PlayerPreferences.PlayerLayout.Classic -> ClassicControls(
            media = media,
            binder = binder,
            shouldBePlaying = shouldBePlaying,
            isSeekBarActive = isSeekBarActive,
            position = position,
            likedAt = likedAt,
            setLikedAt = setLikedAt,
            playButtonRadius = playButtonRadius,
            modifier = modifier,
            isFullScreenLyrics = isFullScreenLyrics
        )

        PlayerPreferences.PlayerLayout.New -> ModernControls(
            media = media,
            binder = binder,
            shouldBePlaying = shouldBePlaying,
            isSeekBarActive = isSeekBarActive,
            position = position,
            likedAt = likedAt,
            setLikedAt = setLikedAt,
            playButtonRadius = playButtonRadius,
            modifier = modifier,
            isFullScreenLyrics = isFullScreenLyrics
        )
    }
}

@Composable
private fun ClassicControls(
    media: UiMedia,
    binder: PlayerService.Binder,
    shouldBePlaying: Boolean,
    isSeekBarActive: Boolean,
    position: Long,
    likedAt: Long?,
    setLikedAt: (Long?) -> Unit,
    playButtonRadius: Dp,
    modifier: Modifier = Modifier,
    isFullScreenLyrics: Boolean = false
) = with(PlayerPreferences) {
    val (colorPalette) = LocalAppearance.current
    val sideWeight by animateFloatAsState(
        targetValue = if (isFullScreenLyrics) 0.001f else 1f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "sideWeight"
    )
    val playButtonSize by animateDpAsState(
        targetValue = if (isFullScreenLyrics) 52.dp else 64.dp,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "playButtonSize"
    )
    val playIconSize by animateDpAsState(
        targetValue = if (isFullScreenLyrics) 26.dp else 32.dp,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "playIconSize"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        AnimatedVisibility(
            visible = !isFullScreenLyrics,
            enter = fadeIn(tween(140, delayMillis = 120)) + expandVertically(tween(240)),
            exit = fadeOut(tween(60)) + shrinkVertically(tween(240))
        ) {
            MediaInfo(media)
        }
        Spacer(modifier = Modifier.weight(1f))
        SeekBar(
            binder = binder,
            position = position,
            media = media,
            isActive = isSeekBarActive,
            backgroundColor = colorPalette.playerControl,
            alwaysShowDuration = true
        )
        Spacer(modifier = Modifier.weight(1f))

        val haptic = rememberHapticFeedback()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (sideWeight > 0.01f) IconButton(
                icon = if (likedAt == null) R.drawable.heart_outline else R.drawable.heart,
                color = colorPalette.favoritesIcon,
                onClick = {
                    val liked = likedAt == null
                    haptic.performToggleHaptic(liked)
                    setLikedAt(if (liked) System.currentTimeMillis() else null)
                },
                modifier = Modifier
                    .weight(sideWeight)
                    .size(24.dp)
                    .graphicsLayer { alpha = sideWeight }
            )

            IconButton(
                icon = R.drawable.play_skip_back,
                color = colorPalette.text,
                onClick = binder.player::forceSeekToPrevious,
                modifier = Modifier
                    .weight(1f)
                    .size(24.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(playButtonRadius.roundedShape)
                    .clickable {
                        haptic.performConfirmHaptic()
                        if (shouldBePlaying) binder.player.pause()
                        else {
                            if (binder.player.playbackState == Player.STATE_IDLE) binder.player.prepare()
                            binder.player.play()
                        }
                    }
                    .playerGlass(
                        colorPalette = colorPalette,
                        fill = colorPalette.playerControl,
                        shape = playButtonRadius.roundedShape
                    )
                    .size(playButtonSize)
            ) {
                AnimatedPlayPauseButton(
                    playing = shouldBePlaying,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(playIconSize)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                icon = R.drawable.play_skip_forward,
                color = colorPalette.text,
                onClick = binder.player::forceSeekToNext,
                modifier = Modifier
                    .weight(1f)
                    .size(24.dp)
            )

            if (sideWeight > 0.01f) IconButton(
                icon = R.drawable.infinite,
                enabled = trackLoopEnabled,
                onClick = {
                    haptic.performToggleHaptic(!trackLoopEnabled)
                    trackLoopEnabled = !trackLoopEnabled
                },
                modifier = Modifier
                    .weight(sideWeight)
                    .size(24.dp)
                    .graphicsLayer { alpha = sideWeight }
            )
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ModernControls(
    media: UiMedia,
    binder: PlayerService.Binder,
    shouldBePlaying: Boolean,
    isSeekBarActive: Boolean,
    position: Long,
    likedAt: Long?,
    setLikedAt: (Long?) -> Unit,
    playButtonRadius: Dp,
    modifier: Modifier = Modifier,
    isFullScreenLyrics: Boolean = false,
    controlHeight: Dp = 64.dp
) {
    val (colorPalette) = LocalAppearance.current
    val sideWeight by animateFloatAsState(
        targetValue = if (isFullScreenLyrics) 0.001f else 1f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "sideWeight"
    )
    val animatedControlHeight by animateDpAsState(
        targetValue = if (isFullScreenLyrics) 52.dp else controlHeight,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "animatedControlHeight"
    )

    val previousButtonContent: @Composable RowScope.() -> Unit = {
        SkipButton(
            iconId = R.drawable.play_skip_back,
            onClick = binder.player::forceSeekToPrevious,
            modifier = Modifier.weight(1f),
            offsetOnPress = -DefaultOffset
        )
    }

    val likeButtonContent: @Composable RowScope.() -> Unit = {
        BigIconButton(
            iconId = if (likedAt == null) R.drawable.heart_outline else R.drawable.heart,
            onClick = {
                setLikedAt(if (likedAt == null) System.currentTimeMillis() else null)
            },
            backgroundColor = colorPalette.playerControl,
            borderColor = colorPalette.playerEdge,
            modifier = Modifier.weight(1f)
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        AnimatedVisibility(
            visible = !isFullScreenLyrics,
            enter = fadeIn(tween(140, delayMillis = 120)) + expandVertically(tween(240)),
            exit = fadeOut(tween(60)) + shrinkVertically(tween(240))
        ) {
            MediaInfo(media)
        }
        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (PlayerPreferences.showLike) 4.dp else 8.dp)
        ) {
            if (PlayerPreferences.showLike) previousButtonContent()
            PlayButton(
                radius = playButtonRadius,
                shouldBePlaying = shouldBePlaying,
                modifier = Modifier
                    .height(animatedControlHeight)
                    .weight(if (PlayerPreferences.showLike) 3f else 4f)
            )
            SkipButton(
                iconId = R.drawable.play_skip_forward,
                onClick = binder.player::forceSeekToNext,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (sideWeight > 0.01f) Row(
                modifier = Modifier
                    .weight(sideWeight)
                    .graphicsLayer { alpha = sideWeight }
            ) {
                if (PlayerPreferences.showLike) likeButtonContent() else previousButtonContent()
            }

            Column(modifier = Modifier.weight(4f)) {
                SeekBar(
                    binder = binder,
                    position = position,
                    media = media,
                    isActive = isSeekBarActive,
                    backgroundColor = colorPalette.playerControl
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SkipButton(
    @DrawableRes iconId: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    offsetOnPress: Dp = DefaultOffset
) {
    val (colorPalette) = LocalAppearance.current
    val haptic = rememberHapticFeedback()

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val offset by animateDpAsState(
        targetValue = if (pressed) offsetOnPress else 0.dp,
        label = ""
    )

    BigIconButton(
        iconId = iconId,
        backgroundColor = colorPalette.playerControl,
        borderColor = colorPalette.playerEdge,
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performTickHaptic()
                    onClick()
                }
            )
            .offset {
                IntOffset(x = offset.roundToPx(), y = 0)
            }
    )
}

@Composable
private fun PlayButton(
    radius: Dp,
    shouldBePlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val (colorPalette) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val haptic = rememberHapticFeedback()

    Box(
        modifier = modifier
            .clip(radius.roundedShape)
            .clickable {
                haptic.performConfirmHaptic()
                if (shouldBePlaying) binder?.player?.pause() else {
                    if (binder?.player?.playbackState == Player.STATE_IDLE) binder.player.prepare()
                    binder?.player?.play()
                }
            }
            .background(colorPalette.accent)
    ) {
        AnimatedPlayPauseButton(
            playing = shouldBePlaying,
            modifier = Modifier
                .align(Alignment.Center)
                .size(32.dp)
        )
    }
}

@Composable
private fun MediaInfo(media: UiMedia) {
    val (colorPalette, typography) = LocalAppearance.current
    val clipboardManager = LocalClipboard.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.copied_to_clipboard)

    var artistInfo: List<Info>? by remember { mutableStateOf(null) }
    var maxHeight by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(media) {
        withContext(Dispatchers.IO) {
            artistInfo = Database
                .songArtistInfo(media.id)
                .takeIf { it.isNotEmpty() }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = media.title,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = ""
        ) { title ->
            FadingRow(modifier = Modifier.fillMaxWidth(0.75f)) {
                BasicText(
                    text = title,
                    style = typography.l.bold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(6.dp.roundedShape)
                        .combinedClickable(
                            hapticFeedbackEnabled = AppearancePreferences.hapticFeedback,
                            onClick = {},
                            onLongClick = {
                                coroutineScope.launch {
                                    clipboardManager.setText(title)
                                    context.toast(copiedMessage)
                                }
                            }
                        )
                )
            }
        }

        AnimatedContent(
            targetState = media to artistInfo,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = ""
        ) { (media, state) ->
            state?.let { artists ->
                FadingRow(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .heightIn(maxHeight.px.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    artists.fastForEachIndexed { i, artist ->
                        if (i == artists.lastIndex && artists.size > 1) BasicText(
                            text = " & ",
                            style = typography.s.semiBold.secondary
                        )
                        BasicText(
                            text = artist.name.orEmpty(),
                            style = typography.s.bold.secondary,
                            modifier = Modifier.clickable { artistRoute.global(artist.id) }
                        )
                        if (i != artists.lastIndex && i + 1 != artists.lastIndex) BasicText(
                            text = ", ",
                            style = typography.s.semiBold.secondary
                        )
                    }
                    if (media.explicit) {
                        Spacer(Modifier.width(4.dp))

                        Image(
                            painter = painterResource(R.drawable.explicit),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorPalette.text),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            } ?: FadingRow(
                modifier = Modifier.fillMaxWidth(0.75f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = media.artist,
                    style = typography.s.semiBold.secondary,
                    maxLines = 1,
                    modifier = Modifier.onGloballyPositioned { maxHeight = it.size.height }
                )
                if (media.explicit) {
                    Spacer(Modifier.width(4.dp))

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
