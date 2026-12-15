package app.exmusic.exilonium.ui.screens.player

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.exmusic.compose.reordering.animateItemPlacement
import app.exmusic.compose.reordering.draggedItem
import app.exmusic.compose.reordering.rememberReorderingState
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.exilonium.R
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.ui.components.themed.CircularProgressIndicator
import app.exmusic.exilonium.ui.components.themed.DefaultDialog
import app.exmusic.exilonium.ui.components.themed.DialogTextButton
import app.exmusic.exilonium.ui.components.themed.ReorderHandle
import app.exmusic.exilonium.ui.components.themed.Switch
import app.exmusic.exilonium.ui.components.themed.TextField
import app.exmusic.exilonium.utils.LyricsPlus
import app.exmusic.exilonium.utils.LyricsProviderState
import app.exmusic.exilonium.utils.LyricsRepository
import app.exmusic.exilonium.utils.LyricsSource
import app.exmusic.exilonium.utils.SynchronizedLyricsParser
import app.exmusic.exilonium.utils.center
import app.exmusic.exilonium.utils.color
import app.exmusic.exilonium.utils.medium
import app.exmusic.exilonium.utils.performConfirmHaptic
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback
import app.exmusic.exilonium.utils.secondary
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.providers.lrclib.LrcLib
import app.exmusic.providers.lrclib.models.Track
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal const val MAX_LYRICS_OFFSET_MS = 20_000L
private const val OFFSET_STEP_MS = 100L

internal fun formatOffsetLabel(offsetMs: Long): String =
    if (offsetMs == 0L) "0.0 s"
    else String.format(Locale.ROOT, "%+.1f s", offsetMs / 1000f)

@Composable
private fun OffsetRimDial(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onTick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (colorPalette, _, _, thumbnailShape) = LocalAppearance.current
    var rawOffset by remember { mutableFloatStateOf(offsetMs.toFloat()) }
    var lastSnapped by remember { mutableLongStateOf(offsetMs) }
    val currentOnChange by rememberUpdatedState(onOffsetChange)

    SideEffect {
        if (kotlin.math.abs(rawOffset - offsetMs) >= OFFSET_STEP_MS) {
            rawOffset = offsetMs.toFloat()
            lastSnapped = offsetMs
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(thumbnailShape)
            .background(colorPalette.background0)
            .border(1.dp, colorPalette.background2, thumbnailShape)
            .pointerInput(Unit) {
                val stepPx = 10.dp.toPx()
                val max = MAX_LYRICS_OFFSET_MS.toFloat()
                detectHorizontalDragGestures(
                    onDragEnd = { rawOffset = lastSnapped.toFloat() }
                ) { _, dragAmount ->
                    rawOffset = (rawOffset - (dragAmount / stepPx) * OFFSET_STEP_MS).coerceIn(-max, max)
                    val snapped = (rawOffset / OFFSET_STEP_MS).roundToLong() * OFFSET_STEP_MS
                    if (snapped != lastSnapped) {
                        lastSnapped = snapped
                        onTick()
                        currentOnChange(snapped)
                    }
                }
            }
    ) {
        val stepPx = 10.dp.toPx()
        val centerX = size.width / 2f
        val centerTick = rawOffset / OFFSET_STEP_MS
        val halfVisible = (centerX / stepPx).toInt() + 2
        val maxTick = (MAX_LYRICS_OFFSET_MS / OFFSET_STEP_MS).toInt()

        val startTick = (centerTick.roundToInt() - halfVisible).coerceAtLeast(-maxTick)
        val endTick = (centerTick.roundToInt() + halfVisible).coerceAtMost(maxTick)

        for (tick in startTick..endTick) {
            val x = centerX + (tick - centerTick) * stepPx
            val dist = (kotlin.math.abs(x - centerX) / centerX).coerceIn(0f, 1f)
            val (height, stroke, color) = when {
                tick % 10 == 0 -> Triple(26.dp.toPx(), 2.dp.toPx(), colorPalette.text)
                tick % 5 == 0 -> Triple(18.dp.toPx(), 1.5.dp.toPx(), colorPalette.textSecondary)
                else -> Triple(10.dp.toPx(), 1.dp.toPx(), colorPalette.textDisabled)
            }
            val topY = (size.height - height) / 2f
            drawLine(
                color = color.copy(alpha = (1f - dist * dist).coerceIn(0f, 1f)),
                start = Offset(x, topY),
                end = Offset(x, topY + height),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        val needleHeight = 38.dp.toPx()
        val needleTop = (size.height - needleHeight) / 2f
        drawLine(
            color = colorPalette.accent,
            start = Offset(centerX, needleTop),
            end = Offset(centerX, needleTop + needleHeight),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun LyricsOffsetDialog(
    initialOffsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    modifier: Modifier = Modifier
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 20.dp,
    modifier = modifier
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val context = LocalContext.current
    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    val onTick = remember(vibrator) {
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
        } else null
        {
            if (AppearancePreferences.hapticFeedback && vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && effect != null) vibrator.vibrate(effect)
                else @Suppress("DEPRECATION") vibrator.vibrate(12L)
            }
        }
    }
    var offsetMs by remember { mutableLongStateOf(initialOffsetMs) }

    @Composable
    fun NudgeButton(label: String, deltaMs: Long) = BasicText(
        text = label,
        style = typography.xs.semiBold,
        modifier = Modifier
            .clip(thumbnailShape)
            .background(colorPalette.background2)
            .clickable {
                val next = (offsetMs + deltaMs).coerceIn(-MAX_LYRICS_OFFSET_MS, MAX_LYRICS_OFFSET_MS)
                if (next != offsetMs) {
                    offsetMs = next
                    onTick()
                    onOffsetChange(next)
                }
            }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )

    BasicText(
        text = stringResource(R.string.set_lyrics_start_offset),
        style = typography.m.semiBold
    )
    Spacer(modifier = Modifier.height(12.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NudgeButton("-0.1s", -OFFSET_STEP_MS)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(
                text = formatOffsetLabel(offsetMs),
                style = typography.l.semiBold.copy(fontFeatureSettings = "tnum")
            )
            BasicText(
                text = when {
                    offsetMs > 0L -> "Earlier"
                    offsetMs < 0L -> "Later"
                    else -> "Default"
                },
                style = typography.xxs.medium.color(colorPalette.textSecondary)
            )
        }
        NudgeButton("+0.1s", OFFSET_STEP_MS)
    }

    Spacer(modifier = Modifier.height(16.dp))

    OffsetRimDial(
        offsetMs = offsetMs,
        onOffsetChange = {
            offsetMs = it
            onOffsetChange(it)
        },
        onTick = onTick
    )

    Spacer(modifier = Modifier.height(16.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        modifier = Modifier.fillMaxWidth()
    ) {
        DialogTextButton(
            text = stringResource(R.string.reset),
            onClick = {
                offsetMs = 0L
                onOffsetChange(0L)
                onSave(0L)
            }
        )
        DialogTextButton(
            text = stringResource(R.string.done),
            primary = true,
            onClick = { onSave(offsetMs) }
        )
    }
}

internal const val MANUAL_SYNC_TAG = "[re:exmusic-picked]"

@Composable
fun PickLyricsDialog(
    query: String,
    setQuery: (String) -> Unit,
    defaultQuery: String,
    artist: String,
    durationSeconds: Long,
    videoId: String?,
    initialTab: LyricsMode,
    onDismiss: () -> Unit,
    onSelectWordSync: (String) -> Unit,
    onSelectSync: (Track) -> Unit,
    onSelectUnsync: (Track) -> Unit,
    modifier: Modifier = Modifier
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 0.dp,
    modifier = modifier
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val haptic = rememberHapticFeedback()

    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var wordSyncedMatches by remember { mutableStateOf<List<LyricsPlus.WordSyncMatch>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var clearNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, selectedTab) {
        if (query.isBlank()) {
            tracks = emptyList()
            wordSyncedMatches = emptyList()
            loading = false
            error = false
            return@LaunchedEffect
        }

        loading = true
        error = false
        tracks = emptyList()
        wordSyncedMatches = emptyList()

        delay(if (query == defaultQuery) 150.milliseconds else 450.milliseconds)

        when (selectedTab) {
            LyricsMode.WORD_SYNC -> {
                val useMetadata = query.trim().equals(defaultQuery.trim(), ignoreCase = true)
                val matches = LyricsRepository.fetchAllWordSyncMatches(
                    title = query.trim(),
                    artist = if (useMetadata) artist else "",
                    durationSeconds = if (useMetadata) durationSeconds else 0L,
                    videoId = if (useMetadata) videoId else null
                )
                wordSyncedMatches = matches
                loading = false
                error = matches.isEmpty()
            }

            LyricsMode.LINE_SYNC,
            LyricsMode.UNSYNC -> {
                val isSyncedTab = selectedTab == LyricsMode.LINE_SYNC
                LrcLib.lyrics(
                    query = query.trim(),
                    synced = isSyncedTab
                )?.onSuccess { newTracks ->
                    tracks = newTracks.filter {
                        if (isSyncedTab) !it.syncedLyrics.isNullOrBlank()
                        else !it.plainLyrics.isNullOrBlank()
                    }
                    loading = false
                    error = false
                }?.onFailure {
                    loading = false
                    error = true
                    it.printStackTrace()
                } ?: run { loading = false }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            key(clearNonce) {
                TextField(
                    initialText = query,
                    onValueChange = setQuery,
                    hintText = "Search song or artist",
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine
                )
            }
        }
        if (query.isNotEmpty()) Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(20.dp)
                .clip(thumbnailShape)
                .clickable {
                    haptic.performTickHaptic()
                    setQuery("")
                    clearNonce++
                }
        ) {
            Image(
                painter = painterResource(R.drawable.close),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                modifier = Modifier.size(13.dp)
            )
        }
    }
    Spacer(modifier = Modifier.height(12.dp))

    val tabs = listOf(
        LyricsMode.WORD_SYNC to "Word-sync",
        LyricsMode.LINE_SYNC to "Sync",
        LyricsMode.UNSYNC to "Unsync"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        tabs.forEach { (tab, label) ->
            val selected = selectedTab == tab
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(thumbnailShape)
                    .background(
                        if (selected) colorPalette.accent else colorPalette.background0,
                        thumbnailShape
                    )
                    .clickable {
                        haptic.performTickHaptic()
                        selectedTab = tab
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp)
            ) {
                BasicText(
                    text = label,
                    style = typography.xxs.medium.center.copy(
                        color = if (selected) colorPalette.onAccent else colorPalette.textSecondary
                    ),
                    maxLines = 1
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp, max = 300.dp)
    ) {
        val isEmpty = if (selectedTab == LyricsMode.WORD_SYNC) wordSyncedMatches.isEmpty() else tracks.isEmpty()
        when {
            loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center)
            )

            error || isEmpty -> BasicText(
                text = stringResource(R.string.no_lyrics_found),
                style = typography.xs.semiBold.center.secondary,
                modifier = Modifier
                    .padding(all = 24.dp)
                    .align(Alignment.Center)
            )

            selectedTab == LyricsMode.WORD_SYNC -> LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(wordSyncedMatches) { match ->
                    val preview = remember(match.lyrics) {
                        SynchronizedLyricsParser.extractPlainText(match.lyrics)
                            ?.lineSequence()
                            ?.firstOrNull { it.isNotBlank() }
                            .orEmpty()
                    }
                    val sourceLabel = if (match.isWordSynced) "${match.source} • Word-sync" else match.source
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performConfirmHaptic()
                                onSelectWordSync(match.lyrics)
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        BasicText(
                            text = preview.ifBlank { sourceLabel },
                            style = typography.xs.medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (preview.isNotBlank()) BasicText(
                            text = sourceLabel,
                            style = typography.xxs.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                items(tracks) { track ->
                    val durationLabel = track.duration.seconds.toComponents { minutes, seconds, _ ->
                        "$minutes:${seconds.toString().padStart(2, '0')}"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performConfirmHaptic()
                                if (selectedTab == LyricsMode.LINE_SYNC) {
                                    onSelectSync(track)
                                } else {
                                    onSelectUnsync(track)
                                }
                                onDismiss()
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        BasicText(
                            text = track.trackName,
                            style = typography.xs.medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            text = "${LyricsSource.LRCLIB.label} • ${track.artistName} • $durationLabel",
                            style = typography.xxs.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        DialogTextButton(
            text = stringResource(R.string.cancel),
            onClick = {
                haptic.performTickHaptic()
                onDismiss()
            }
        )
    }
}

@Composable
fun LyricsSourcesDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSave: (() -> Unit)? = null
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 0.dp,
    modifier = modifier
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val haptic = rememberHapticFeedback()

    val initialOrder = remember { LyricsSource.currentOrder() }
    val initialDisabled = remember { LyricsSource.parseDisabled(PlayerPreferences.disabledLyricsSources) }
    var order by remember { mutableStateOf(initialOrder) }
    var disabled by remember { mutableStateOf(initialDisabled) }
    var preferWordSynced by remember { mutableStateOf(PlayerPreferences.prioritizeWordSyncedLyrics) }

    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reorderingState = rememberReorderingState(
        lazyListState = lazyListState,
        key = order,
        onDragEnd = { from, to ->
            order = order.toMutableList().apply { add(to, removeAt(from)) }
        },
        hapticFeedback = LocalHapticFeedback.current.takeIf { AppearancePreferences.hapticFeedback }
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        BasicText(
            text = stringResource(R.string.lyrics_sources),
            style = typography.m.semiBold
        )
        DialogTextButton(
            text = stringResource(R.string.reset),
            onClick = {
                haptic.performTickHaptic()
                order = LyricsSource.entries
                disabled = emptySet()
                scope.launch { lazyListState.animateScrollToItem(0) }
            }
        )
    }
    BasicText(
        text = stringResource(R.string.lyrics_sources_description),
        style = typography.xs.secondary,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
    Spacer(modifier = Modifier.height(12.dp))

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp)
    ) {
        itemsIndexed(
            items = order,
            key = { _, source -> source.name }
        ) { index, source ->
            val enabled = source !in disabled
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .animateItemPlacement(reorderingState)
                    .draggedItem(reorderingState = reorderingState, index = index)
                    .fillMaxWidth()
                    .clickable {
                        haptic.performTickHaptic()
                        disabled = if (enabled) disabled + source else disabled - source
                    }
                    .background(
                        if (reorderingState.isDragging(index)) colorPalette.background0
                        else colorPalette.background1
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                ReorderHandle(
                    reorderingState = reorderingState,
                    index = index
                )
                Column(modifier = Modifier.weight(1f)) {
                    SourceLabelRow(
                        source = source,
                        highlighted = false,
                        muted = !enabled,
                        badgeActive = enabled
                    )
                    BasicText(
                        text = source.detail,
                        style = typography.xxs.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(isChecked = enabled)
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performTickHaptic()
                preferWordSynced = !preferWordSynced
            }
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        BasicText(
            text = stringResource(R.string.prioritize_word_synced_lyrics),
            style = typography.xs.medium,
            modifier = Modifier.weight(1f)
        )
        Switch(isChecked = preferWordSynced)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        DialogTextButton(
            text = stringResource(R.string.cancel),
            onClick = {
                haptic.performTickHaptic()
                onDismiss()
            }
        )
        DialogTextButton(
            text = stringResource(R.string.confirm),
            primary = true,
            onClick = {
                haptic.performConfirmHaptic()
                val changed = order != initialOrder ||
                    disabled != initialDisabled ||
                    preferWordSynced != PlayerPreferences.prioritizeWordSyncedLyrics
                PlayerPreferences.lyricsSourceOrder = LyricsSource.serialize(order)
                PlayerPreferences.disabledLyricsSources = LyricsSource.serialize(disabled)
                PlayerPreferences.prioritizeWordSyncedLyrics = preferWordSynced
                if (changed) onSave?.invoke()
                onDismiss()
            }
        )
    }
}

@Composable
fun LyricsProviderDialog(
    currentSource: LyricsSource?,
    states: ImmutableMap<LyricsSource, LyricsProviderState>,
    onSelect: (LyricsSource) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) = DefaultDialog(
    onDismiss = onDismiss,
    horizontalPadding = 0.dp,
    modifier = modifier
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    val haptic = rememberHapticFeedback()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val sources = remember {
        val enabled = LyricsSource.currentEnabled()
        LyricsSource.currentOrder().filter { it in enabled }
    }
    var requestedSource by remember { mutableStateOf<LyricsSource?>(null) }

    LaunchedEffect(currentSource, requestedSource) {
        if (requestedSource != null && currentSource == requestedSource) currentOnDismiss()
    }

    BasicText(
        text = stringResource(R.string.lyrics_provider),
        style = typography.m.semiBold,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
    Spacer(modifier = Modifier.height(12.dp))

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
    ) {
        items(
            items = sources,
            key = { it.name }
        ) { source ->
            val state = states[source] ?: LyricsProviderState.NOT_FETCHED
            val isCurrent = source == currentSource
            val enabled = !isCurrent && state != LyricsProviderState.NOT_FOUND
            val status = when {
                isCurrent -> stringResource(R.string.lyrics_provider_current)
                state == LyricsProviderState.FOUND -> stringResource(R.string.lyrics_provider_found)
                state == LyricsProviderState.NOT_FOUND -> stringResource(R.string.lyrics_provider_not_found)
                state == LyricsProviderState.FETCHING -> stringResource(R.string.lyrics_provider_fetching)
                else -> stringResource(R.string.lyrics_provider_not_fetched)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled) {
                        haptic.performTickHaptic()
                        requestedSource = source
                        onSelect(source)
                        if (state == LyricsProviderState.FOUND) onDismiss()
                    }
                    .background(if (isCurrent) colorPalette.background2 else colorPalette.background1)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) colorPalette.accent else colorPalette.background0)
                ) {
                    when {
                        state == LyricsProviderState.FETCHING -> CircularProgressIndicator(
                            modifier = Modifier.size(18.dp)
                        )

                        isCurrent || state == LyricsProviderState.FOUND -> Image(
                            painter = painterResource(
                                if (source.wordSynced) R.drawable.sparkles else R.drawable.time
                            ),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(
                                if (isCurrent) colorPalette.onAccent else colorPalette.text
                            ),
                            modifier = Modifier.size(18.dp)
                        )

                        state == LyricsProviderState.NOT_FOUND -> Image(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorPalette.textDisabled),
                            modifier = Modifier.size(16.dp)
                        )

                        else -> Image(
                            painter = painterResource(R.drawable.search),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorPalette.textSecondary),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    SourceLabelRow(
                        source = source,
                        highlighted = isCurrent,
                        muted = state == LyricsProviderState.NOT_FOUND,
                        badgeActive = enabled || isCurrent
                    )
                    BasicText(
                        text = status,
                        style = typography.xxs.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        DialogTextButton(
            text = stringResource(R.string.cancel),
            onClick = {
                haptic.performTickHaptic()
                onDismiss()
            }
        )
    }
}

@Composable
private fun SourceLabelRow(
    source: LyricsSource,
    highlighted: Boolean,
    muted: Boolean,
    badgeActive: Boolean
) {
    val (colorPalette, typography, _, thumbnailShape) = LocalAppearance.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BasicText(
            text = source.label,
            style = typography.xs.semiBold.let {
                when {
                    highlighted -> it.color(colorPalette.accent)
                    muted -> it.secondary
                    else -> it
                }
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (source.wordSynced) {
            BasicText(
                text = "Word",
                style = typography.xxs.medium.color(
                    if (badgeActive) colorPalette.onAccent else colorPalette.textDisabled
                ),
                maxLines = 1,
                modifier = Modifier
                    .clip(thumbnailShape)
                    .background(if (badgeActive) colorPalette.accent else colorPalette.background2)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}
