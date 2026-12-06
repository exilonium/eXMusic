package app.exmusic.exilonium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.ContentMetadata
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.utils.roundedShape
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.models.ui.UiMedia
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.service.LOCAL_KEY_PREFIX
import app.exmusic.exilonium.service.PlayerService
import app.exmusic.exilonium.utils.formatAsDuration
import app.exmusic.exilonium.utils.semiBold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.PI
import kotlin.math.sin

// TODO: de-couple from binder

private fun Long.coerceInOrStart(range: ClosedRange<Long>): Long =
    if (range.endInclusive < range.start) range.start else coerceIn(range)

private fun ClosedRange<Long>.fractionOf(value: Long): Float =
    if (endInclusive <= start) 0f
    else ((value - start).toFloat() / (endInclusive - start)).coerceIn(0f, 1f)

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun SeekBar(
    binder: PlayerService.Binder,
    position: Long,
    media: UiMedia,
    modifier: Modifier = Modifier,
    color: Color = LocalAppearance.current.colorPalette.text,
    backgroundColor: Color = LocalAppearance.current.colorPalette.background2,
    shape: Shape = 8.dp.roundedShape,
    isActive: Boolean = binder.player.isPlaying,
    alwaysShowDuration: Boolean = false,
    scrubberRadius: Dp = 6.dp,
    style: PlayerPreferences.SeekBarStyle = PlayerPreferences.seekBarStyle,
    range: ClosedRange<Long> = 0L..media.duration
) {
    var scrubbingPosition by remember(media) { mutableStateOf<Long?>(null) }
    var pendingSeekTarget by remember(media) { mutableStateOf<Long?>(null) }

    LaunchedEffect(position, pendingSeekTarget) {
        val target = pendingSeekTarget ?: return@LaunchedEffect
        if (kotlin.math.abs(position - target) < 1000L) {
            pendingSeekTarget = null
        } else {
            delay(1500L)
            pendingSeekTarget = null
        }
    }

    val effectiveTarget = (scrubbingPosition ?: pendingSeekTarget ?: position).coerceInOrStart(range)
    val animatedPosition by animateFloatAsState(
        targetValue = effectiveTarget.toFloat(),
        label = ""
    )

    var formatContentLength by remember(media.id) { mutableStateOf<Long?>(null) }
    LaunchedEffect(media.id) {
        if (!media.id.startsWith(LOCAL_KEY_PREFIX)) {
            Database
                .format(media.id)
                .map { it?.contentLength }
                .distinctUntilChanged()
                .collect { formatContentLength = it }
        }
    }

    val bufferedFraction = range.fractionOf(binder.player.bufferedPosition)
    val diskCachedFraction = remember(media.id, formatContentLength, position / 2000L) {
        if (media.id.startsWith(LOCAL_KEY_PREFIX)) return@remember 1f

        val contentLength = formatContentLength
            ?.takeIf { it > 0L }
            ?: ContentMetadata.getContentLength(binder.cache.getContentMetadata(media.id))
        if (contentLength > 0L) {
            (binder.cache.getCachedBytes(media.id, 0L, contentLength).toFloat() / contentLength)
                .coerceIn(0f, 1f)
        } else 0f
    }
    val cachedFraction = maxOf(bufferedFraction, diskCachedFraction)

    var isDragging by remember { mutableStateOf(false) }

    val onSeekStart: (Long) -> Unit = { scrubbingPosition = it.coerceInOrStart(range) }
    val onSeek: (Long) -> Unit = { delta ->
        scrubbingPosition = if (media.duration == C.TIME_UNSET) null
        else scrubbingPosition?.let { (it + delta).coerceInOrStart(range) }
    }
    val onSeekEnd = {
        scrubbingPosition?.let {
            pendingSeekTarget = it
            binder.player.seekTo(it)
        }
        scrubbingPosition = null
    }

    val innerModifier = modifier
        .pointerInput(range) {
            if (range.endInclusive <= range.start) return@pointerInput

            detectDrags(
                setIsDragging = { isDragging = it },
                range = range,
                onSeekStart = onSeekStart,
                onSeek = onSeek,
                onSeekEnd = onSeekEnd
            )
        }
        .pointerInput(range) {
            detectTaps(
                range = range,
                onSeekStart = onSeekStart,
                onSeekEnd = onSeekEnd
            )
        }

    val displayPosition = scrubbingPosition ?: animatedPosition.toLong()
    when (style) {
        PlayerPreferences.SeekBarStyle.Static -> {
            ClassicSeekBarBody(
                position = displayPosition,
                duration = media.duration,
                cachedFraction = cachedFraction,
                poiTimestamp = binder.poiTimestamp,
                isDragging = isDragging,
                color = color,
                backgroundColor = backgroundColor,
                showDuration = alwaysShowDuration || scrubbingPosition != null,
                modifier = innerModifier,
                scrubberRadius = scrubberRadius,
                shape = shape
            )
        }

        PlayerPreferences.SeekBarStyle.Wavy -> {
            WavySeekBarBody(
                position = displayPosition,
                duration = media.duration,
                cachedFraction = cachedFraction,
                poiTimestamp = binder.poiTimestamp,
                isDragging = isDragging,
                color = color,
                backgroundColor = backgroundColor,
                modifier = innerModifier,
                scrubberRadius = scrubberRadius,
                shape = shape,
                showDuration = alwaysShowDuration || scrubbingPosition != null,
                isActive = isActive
            )
        }
    }
}

@Composable
private fun ClassicSeekBarBody(
    position: Long,
    duration: Long,
    cachedFraction: Float,
    poiTimestamp: Long?,
    isDragging: Boolean,
    color: Color,
    backgroundColor: Color,
    scrubberRadius: Dp,
    shape: Shape,
    showDuration: Boolean,
    modifier: Modifier = Modifier,
    range: ClosedRange<Long> = 0L..duration,
    barHeight: Dp = 3.dp,
    scrubberColor: Color = color,
    drawSteps: Boolean = false
) = Column {
    val transition = updateTransition(
        targetState = isDragging,
        label = null
    )

    val currentBarHeight by transition.animateDp(label = "") { if (it) scrubberRadius else barHeight }
    val currentScrubberRadius by transition.animateDp(label = "") { if (it) 0.dp else scrubberRadius }
    val fraction = range.fractionOf(position)

    Box(
        modifier = modifier
            .padding(horizontal = scrubberRadius)
            .drawWithContent {
                drawContent()

                val scrubberPosition = fraction * size.width

                drawCircle(
                    color = scrubberColor,
                    radius = currentScrubberRadius.toPx(),
                    center = center.copy(x = scrubberPosition)
                )

                if (poiTimestamp != null && position < poiTimestamp) drawPoi(
                    range = range,
                    position = poiTimestamp,
                    color = color
                )

                if (drawSteps) for (i in position + 1..range.endInclusive) {
                    val stepPosition = range.fractionOf(i) * size.width

                    drawCircle(
                        color = scrubberColor,
                        radius = scrubberRadius.toPx() / 2,
                        center = center.copy(x = stepPosition)
                    )
                }
            }
            .height(scrubberRadius)
    ) {
        Spacer(
            modifier = Modifier
                .height(currentBarHeight)
                .fillMaxWidth()
                .background(color = backgroundColor, shape = shape)
                .align(Alignment.Center)
        )

        if (cachedFraction > fraction) Spacer(
            modifier = Modifier
                .height(currentBarHeight)
                .fillMaxWidth(cachedFraction)
                .background(color = color.copy(alpha = 0.28f), shape = shape)
                .align(Alignment.CenterStart)
        )

        Spacer(
            modifier = Modifier
                .height(currentBarHeight)
                .fillMaxWidth(fraction)
                .background(color = color, shape = shape)
                .align(Alignment.CenterStart)
        )
    }

    Duration(
        position = position,
        duration = duration,
        show = showDuration
    )
}

@Composable
private fun WavySeekBarBody(
    position: Long,
    duration: Long,
    cachedFraction: Float,
    poiTimestamp: Long?,
    isDragging: Boolean,
    color: Color,
    backgroundColor: Color,
    shape: Shape,
    showDuration: Boolean,
    modifier: Modifier = Modifier,
    range: ClosedRange<Long> = 0L..duration,
    isActive: Boolean = true,
    scrubberRadius: Dp = 6.dp
) = Column {
    val transition = updateTransition(
        targetState = isDragging,
        label = null
    )

    val currentAmplitude by transition.animateDp(label = "") { if (it || !isActive) 0.dp else 2.dp }
    val currentScrubberHeight by transition.animateDp(label = "") { if (it) 20.dp else 15.dp }

    val fraction = range.fractionOf(position)

    // The infinite transition keeps producing frames as long as it is composed, so only run it
    // while the wave is actually animating; when paused the amplitude is 0 and the wave is flat
    val progress by if (isActive) rememberInfiniteTransition(label = "").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = ""
    ) else remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .padding(horizontal = scrubberRadius)
            .drawWithContent {
                drawContent()

                if (poiTimestamp != null && position <= poiTimestamp) drawPoi(
                    range = range,
                    position = poiTimestamp,
                    color = color
                )

                drawScrubber(
                    range = range,
                    position = position,
                    color = color,
                    height = currentScrubberHeight
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(1f - fraction)
                    .background(
                        color = backgroundColor,
                        shape = shape
                    )
                    .align(Alignment.CenterEnd)
            )

            if (cachedFraction > fraction) Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            ) {
                val startX = fraction * size.width
                val endX = cachedFraction * size.width
                drawRoundRect(
                    color = color.copy(alpha = 0.28f),
                    topLeft = Offset(x = startX, y = 0f),
                    size = Size(width = (endX - startX).coerceAtLeast(0f), height = size.height),
                    cornerRadius = CornerRadius(size.height / 2f)
                )
            }

            // Reused across frames; allocating a fresh Path 60 times a second churns the GC
            val path = remember { Path() }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(currentAmplitude)
                    .align(Alignment.CenterStart)
            ) {
                drawPath(
                    path = wavePath(
                        path = path,
                        size = size,
                        progress = progress
                    ),
                    color = color,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )
            }
        }
    }

    Duration(
        position = position,
        duration = duration,
        show = showDuration
    )
}

private suspend fun PointerInputScope.detectDrags(
    setIsDragging: (Boolean) -> Unit,
    range: ClosedRange<Long>,
    onSeekStart: (updated: Long) -> Unit,
    onSeek: (delta: Long) -> Unit,
    onSeekEnd: () -> Unit
) {
    var acc = 0f

    detectHorizontalDragGestures(
        onDragStart = { offset ->
            if (size.width <= 0) return@detectHorizontalDragGestures
            setIsDragging(true)
            val target = (offset.x / size.width * (range.endInclusive - range.start).toFloat() + range.start).toLong()
            onSeekStart(target.coerceInOrStart(range))
        },
        onHorizontalDrag = { _, delta ->
            acc += delta / size.width * (range.endInclusive - range.start).toFloat()

            if (acc !in -1f..1f) {
                onSeek(acc.toLong())
                acc -= acc.toLong()
            }
        },
        onDragEnd = {
            setIsDragging(false)
            acc = 0f
            onSeekEnd()
        },
        onDragCancel = {
            setIsDragging(false)
            acc = 0f

            onSeekEnd()
        }
    )
}

private suspend fun PointerInputScope.detectTaps(
    range: ClosedRange<Long>,
    onSeekStart: (updated: Long) -> Unit,
    onSeekEnd: () -> Unit
) {
    if (range.endInclusive <= range.start) return

    detectTapGestures(
        onTap = { offset ->
            if (size.width <= 0) return@detectTapGestures
            val target = (offset.x / size.width * (range.endInclusive - range.start).toFloat() + range.start).toLong()
            onSeekStart(target.coerceInOrStart(range))
            onSeekEnd()
        }
    )
}

private fun ContentDrawScope.drawScrubber(
    range: ClosedRange<Long>,
    position: Long,
    color: Color,
    height: Dp
) {
    val scrubberPosition = range.fractionOf(position) * size.width

    val widthPx = 5.dp.toPx()
    val heightPx = height.toPx()

    drawRoundRect(
        color = color,
        topLeft = Offset(
            x = scrubberPosition - widthPx / 2,
            y = (size.height - heightPx) / 2f
        ),
        size = Size(
            width = widthPx,
            height = heightPx
        ),
        cornerRadius = CornerRadius(widthPx / 2)
    )
}

private fun ContentDrawScope.drawPoi(
    range: ClosedRange<Long>,
    position: Long,
    color: Color,
    width: Dp = 4.dp
) {
    val poiPosition = range.fractionOf(position) * size.width

    val widthPx = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(x = poiPosition - widthPx / 2, y = 0f),
        size = Size(width = widthPx, height = size.height),
        cornerRadius = CornerRadius((width / 2).toPx())
    )
}

@Composable
private fun Duration(
    position: Long,
    duration: Long,
    show: Boolean
) = AnimatedVisibility(
    visible = show,
    enter = fadeIn() + expandVertically { -it },
    exit = fadeOut() + shrinkVertically { -it }
) {
    val typography = LocalAppearance.current.typography

    Column {
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BasicText(
                text = if (PlayerPreferences.showRemaining) "-${formatAsDuration(duration - position)}"
                else formatAsDuration(position),
                style = typography.xxs.semiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable {
                    PlayerPreferences.showRemaining = !PlayerPreferences.showRemaining
                }
            )

            if (duration != C.TIME_UNSET) BasicText(
                text = formatAsDuration(duration),
                style = typography.xxs.semiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun Density.wavePath(
    path: Path,
    size: Size,
    progress: Float,
    quality: Float = PlayerPreferences.wavySeekBarQuality.quality
) = path.apply {
    rewind()

    val (width, height) = size
    val progressTau = progress * 2 * PI.toFloat()
    val scale = 7.dp.toPx()

    fun f(x: Float) = (sin(x / scale + progressTau) + 0.5f) * height

    moveTo(0f, f(0f))

    var x = 0f
    while (x < width) {
        lineTo(x, f(x))
        x += quality
    }
    lineTo(width, f(width))
}
