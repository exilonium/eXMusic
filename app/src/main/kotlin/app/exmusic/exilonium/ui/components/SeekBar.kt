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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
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

    val currentAmplitude by transition.animateDp(label = "") { if (it || !isActive) 0.dp else 2.5.dp }
    val currentScrubberHeight by transition.animateDp(label = "") { if (it) 20.dp else 15.dp }

    val fraction = range.fractionOf(position)

    // Only tick while visible, playing, and not dragging; flat tracks need zero animation frames
    val progress by if (isActive && !isDragging) rememberInfiniteTransition(label = "").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = ""
    ) else remember { mutableFloatStateOf(0f) }

    val path = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = scrubberRadius)
            .height(20.dp)
    ) {
        val strokePx = 4.dp.toPx()
        val trackStrokePx = 4.dp.toPx()
        val gapPx = 6.5.dp.toPx() + strokePx / 2f
        val waveLength = 24.dp.toPx()
        val amplitudePx = currentAmplitude.toPx()
        val scrubberX = fraction * size.width
        val trackStart = (scrubberX + gapPx).coerceAtMost(size.width)

        if (trackStart < size.width) {
            drawLine(
                color = backgroundColor,
                start = Offset(x = trackStart, y = center.y),
                end = Offset(x = size.width, y = center.y),
                strokeWidth = trackStrokePx,
                cap = StrokeCap.Round
            )

            val cachedEnd = (cachedFraction * size.width).coerceIn(trackStart, size.width)
            if (cachedEnd > trackStart) drawLine(
                color = color.copy(alpha = 0.28f),
                start = Offset(x = trackStart, y = center.y),
                end = Offset(x = cachedEnd, y = center.y),
                strokeWidth = trackStrokePx,
                cap = StrokeCap.Round
            )
        }

        val activeEnd = (scrubberX - gapPx).coerceAtLeast(0f)
        if (activeEnd > 0f) {
            if (amplitudePx <= 0.5f) {
                drawLine(
                    color = color,
                    start = Offset(x = 0f, y = center.y),
                    end = Offset(x = activeEnd, y = center.y),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            } else {
                buildWavePath(
                    path = path,
                    width = activeEnd,
                    centerY = center.y,
                    waveLength = waveLength,
                    amplitude = amplitudePx,
                    progress = progress,
                    step = 2.dp.toPx()
                )
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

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

private fun DrawScope.drawScrubber(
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

private fun DrawScope.drawPoi(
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

private fun buildWavePath(
    path: Path,
    width: Float,
    centerY: Float,
    waveLength: Float,
    amplitude: Float,
    progress: Float,
    step: Float
) = path.apply {
    rewind()
    val tau = 2f * PI.toFloat()
    fun yAt(x: Float) = centerY - amplitude * sin(tau * (x / waveLength + progress))

    moveTo(0f, yAt(0f))
    var x = step
    while (x < width) {
        lineTo(x, yAt(x))
        x += step
    }
    lineTo(width, yAt(width))
}
