package app.exmusic.exilonium.ui.screens.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.exmusic.core.ui.Dimensions
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.utils.px
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.LocalPlayerServiceBinder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.ui.components.themed.IconButton
import app.exmusic.exilonium.ui.modifiers.PinchDirection
import app.exmusic.exilonium.ui.modifiers.onSwipe
import app.exmusic.exilonium.ui.modifiers.pinchToToggle
import app.exmusic.exilonium.utils.FullScreenState
import app.exmusic.exilonium.utils.bold
import app.exmusic.exilonium.utils.color
import app.exmusic.exilonium.utils.forceSeekToNext
import app.exmusic.exilonium.utils.forceSeekToPrevious
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.thumbnail
import app.exmusic.exilonium.utils.windowState
import coil3.compose.AsyncImage

@Composable
fun LyricsDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hideControls: Boolean = false,
    onToggleControls: () -> Unit = {},
    onShowControls: () -> Unit = {}
) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentOnShowControls by rememberUpdatedState(onShowControls)

    BackHandler { currentOnDismiss() }
    FullScreenState(shown = PlayerPreferences.lyricsShowSystemBars)

    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val player = LocalPlayerServiceBinder.current?.player ?: return
    val (window, error) = windowState()

    LaunchedEffect(window, error) {
        if (window == null || error != null) currentOnDismiss()
    }

    window ?: return

    AnimatedContent(
        targetState = window,
        transitionSpec = {
            if (initialState.mediaItem.mediaId == targetState.mediaItem.mediaId) {
                return@AnimatedContent ContentTransform(
                    targetContentEnter = EnterTransition.None,
                    initialContentExit = ExitTransition.None
                )
            }

            val direction = if (targetState.firstPeriodIndex > initialState.firstPeriodIndex) {
                AnimatedContentTransitionScope.SlideDirection.Left
            } else AnimatedContentTransitionScope.SlideDirection.Right

            ContentTransform(
                targetContentEnter = slideIntoContainer(
                    towards = direction,
                    animationSpec = tween(500)
                ),
                initialContentExit = slideOutOfContainer(
                    towards = direction,
                    animationSpec = tween(500)
                ),
                sizeTransform = null
            )
        },
        modifier = modifier.fillMaxSize(),
        label = ""
    ) { currentWindow ->
        val mediaItem = currentWindow.mediaItem
        val metadata = mediaItem.mediaMetadata

        Column(
            modifier = Modifier
                .fillMaxSize()
                .pinchToToggle(
                    direction = PinchDirection.In,
                    threshold = 0.9f,
                    onPinch = { currentOnDismiss() }
                )
                .onSwipe(
                    onSwipeLeft = { player.forceSeekToNext() },
                    onSwipeRight = {
                        player.seekToDefaultPosition()
                        player.forceSeekToPrevious()
                    }
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = hideControls
                    ) { currentOnToggleControls() }
                    .onSwipe(
                        orientation = Orientation.Vertical,
                        onSwipeRight = { currentOnDismiss() }
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                AsyncImage(
                    model = metadata.artworkUri?.thumbnail(Dimensions.thumbnails.song.px),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(thumbnailShape)
                        .background(colorPalette.background1)
                )

                Column(modifier = Modifier.weight(1f)) {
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

                IconButton(
                    onClick = currentOnDismiss,
                    icon = R.drawable.chevron_down,
                    color = Color.White,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(22.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                Lyrics(
                    mediaId = mediaItem.mediaId,
                    isDisplayed = true,
                    onDismiss = { },
                    onClose = currentOnDismiss,
                    mediaMetadataProvider = mediaItem::mediaMetadata,
                    durationProvider = player::getDuration,
                    ensureSongInserted = { Database.insert(mediaItem) },
                    shouldKeepScreenAwake = true,
                    shouldUpdateLyrics = false,
                    fullScreen = true,
                    onToggleControls = currentOnToggleControls,
                    onShowControls = currentOnShowControls,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
