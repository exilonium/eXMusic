@file:OptIn(ExperimentalTime::class)

package app.exmusic.exilonium.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaDescription
import android.media.MediaMetadata
import android.media.audiofx.BassBoost
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.support.v4.media.session.MediaSessionCompat
import android.text.format.DateUtils
import androidx.annotation.OptIn
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.startForegroundService
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.AuxEffectInfo
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioOffloadSupportProvider
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink.DefaultAudioProcessorChain
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import app.exmusic.compose.preferences.SharedPreferencesProperty
import app.exmusic.core.data.enums.ExoPlayerDiskCacheSize
import app.exmusic.core.data.utils.UriCache
import app.exmusic.core.ui.utils.EqualizerIntentBundleAccessor
import app.exmusic.core.ui.utils.isAtLeastAndroid10
import app.exmusic.core.ui.utils.isAtLeastAndroid12
import app.exmusic.core.ui.utils.isAtLeastAndroid13
import app.exmusic.core.ui.utils.isAtLeastAndroid6
import app.exmusic.core.ui.utils.isAtLeastAndroid8
import app.exmusic.core.ui.utils.isAtLeastAndroid9
import app.exmusic.core.ui.utils.songBundle
import app.exmusic.core.ui.utils.streamVolumeFlow
import app.exmusic.exilonium.BuildConfig
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.Dependencies
import app.exmusic.exilonium.MainActivity
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.Event
import app.exmusic.exilonium.models.Format
import app.exmusic.exilonium.models.QueuedMediaItem
import app.exmusic.exilonium.models.Song
import app.exmusic.exilonium.models.SongWithContentLength
import app.exmusic.exilonium.preferences.AppearancePreferences
import app.exmusic.exilonium.preferences.DataPreferences
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.utils.ActionReceiver
import app.exmusic.exilonium.utils.ChunkedDataSourceFactory
import app.exmusic.exilonium.utils.ConditionalCacheDataSourceFactory
import app.exmusic.exilonium.utils.InvincibleService
import app.exmusic.exilonium.utils.TimerJob
import app.exmusic.exilonium.utils.YouTubeDLResponse
import app.exmusic.exilonium.utils.YouTubeRadio
import app.exmusic.exilonium.utils.activityPendingIntent
import app.exmusic.exilonium.utils.asDataSource
import app.exmusic.exilonium.utils.broadcastPendingIntent
import app.exmusic.exilonium.utils.defaultDataSource
import app.exmusic.exilonium.utils.findCause
import app.exmusic.exilonium.utils.findNextMediaItemById
import app.exmusic.exilonium.utils.forcePlayFromBeginning
import app.exmusic.exilonium.utils.forceSeekToNext
import app.exmusic.exilonium.utils.forceSeekToPrevious
import app.exmusic.exilonium.utils.get
import app.exmusic.exilonium.utils.handleRangeErrors
import app.exmusic.exilonium.utils.handleUnknownErrors
import app.exmusic.exilonium.utils.intent
import app.exmusic.exilonium.utils.mediaItems
import app.exmusic.exilonium.utils.readOnlyWhen
import app.exmusic.exilonium.utils.retryIf
import app.exmusic.exilonium.utils.setPlaybackPitch
import app.exmusic.exilonium.utils.shouldBePlaying
import app.exmusic.exilonium.utils.storeRelatedPage
import app.exmusic.exilonium.utils.thumbnail
import app.exmusic.exilonium.utils.timer
import app.exmusic.exilonium.utils.toast
import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.InvalidHttpCodeException
import app.exmusic.providers.innertube.VisitorData
import app.exmusic.providers.innertube.models.NavigationEndpoint
import app.exmusic.providers.innertube.models.bodies.PlayerBody
import app.exmusic.providers.innertube.models.bodies.SearchBody
import app.exmusic.providers.innertube.requests.BotGate
import app.exmusic.providers.innertube.requests.LoginRequiredPlaybackException
import app.exmusic.providers.innertube.requests.NoPlayableFormatException
import app.exmusic.providers.innertube.requests.PlaybackStatusException
import app.exmusic.providers.innertube.requests.UnplayablePlaybackException
import app.exmusic.providers.innertube.requests.isBotCheck
import app.exmusic.providers.innertube.requests.markPlaybackFailure
import app.exmusic.providers.innertube.requests.playback
import app.exmusic.providers.innertube.requests.player
import app.exmusic.providers.innertube.requests.searchPage
import app.exmusic.providers.innertube.requests.servesBytes
import app.exmusic.providers.innertube.utils.from
import app.exmusic.providers.sponsorblock.SponsorBlock
import app.exmusic.providers.sponsorblock.models.Action
import app.exmusic.providers.sponsorblock.models.Category
import app.exmusic.providers.sponsorblock.requests.segments
import com.zemer.cipher.CipherDeobfuscator
import com.zemer.cipher.ZemerCipher
import com.zemer.cipher.potoken.PoTokenGenerator
import io.ktor.client.plugins.ClientRequestException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import android.os.Binder as AndroidBinder
import app.exmusic.providers.innertube.requests.VideoIdMismatchException as InnertubeVideoIdMismatchException

const val LOCAL_KEY_PREFIX = "local:"
private const val TAG = "PlayerService"

/**
 * What the player needs to keep fetching a stream it has already resolved.
 */
data class StreamMeta(
    val contentLength: Long?,
    val headers: Map<String, String> = emptyMap(),
    /**
     * Which YouTube client handed out the URL, so that one refused later can be skipped when the
     * song is resolved again.
     */
    val clientKey: String? = null,
    val isZemer: Boolean = false
)

/**
 * A stream URL plus the metadata worth persisting about it, regardless of where it came from.
 */
private data class ResolvedStream(
    val uri: Uri,
    val contentLength: Long?,
    val itag: Int?,
    val mimeType: String?,
    val bitrate: Long?,
    val loudnessDb: Float?,
    val lastModified: Long?,
    val approxDurationMs: Long?,
    val validUntil: Instant?,
    val headers: Map<String, String> = emptyMap(),
    val clientKey: String? = null,
    val isZemer: Boolean = false
)

@get:OptIn(UnstableApi::class)
val DataSpec.isLocal get() = key?.startsWith(LOCAL_KEY_PREFIX) == true

val MediaItem.isLocal get() = mediaId.startsWith(LOCAL_KEY_PREFIX)
val Song.isLocal get() = id.startsWith(LOCAL_KEY_PREFIX)

private const val LIKE_ACTION = "app.exmusic.exilonium.LIKE"
private const val LOOP_ACTION = "app.exmusic.exilonium.LOOP"

@kotlin.OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass", "TooManyFunctions") // intended in this class: it is a service
@OptIn(UnstableApi::class)
class PlayerService : InvincibleService(), Player.Listener, PlaybackStatsListener.Callback {
    private lateinit var mediaSession: MediaSession
    private lateinit var cacheDeferred: Deferred<Cache>

    @Volatile
    private var resolvedCache: Cache? = null
    private lateinit var cache: Cache
    private var activePlayerState by mutableStateOf<ExoPlayer?>(null)
    private var player: ExoPlayer
        get() = activePlayerState ?: error("Player accessed before onCreate")
        set(value) {
            activePlayerState = value
        }
    private var incomingPlayer: ExoPlayer? = null
    private var fadingPlayer: ExoPlayer? = null
    private var isCrossfading = false
    private var swappingCrossfade = false

    private val defaultActions =
        PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_STOP or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_REWIND or
            PlaybackState.ACTION_PLAY_FROM_SEARCH

    private val stateBuilder
        get() = PlaybackState.Builder().setActions(
            defaultActions.let {
                if (isAtLeastAndroid12) it or PlaybackState.ACTION_SET_PLAYBACK_SPEED else it
            }
        ).addCustomAction(
            PlaybackState.CustomAction.Builder(
                /* action = */
                LIKE_ACTION,
                /* name   = */
                getString(R.string.like),
                /* icon   = */
                if (isLikedState.value) R.drawable.heart else R.drawable.heart_outline
            ).build()
        ).addCustomAction(
            PlaybackState.CustomAction.Builder(
                /* action = */
                LOOP_ACTION,
                /* name   = */
                getString(R.string.queue_loop),
                /* icon   = */
                if (PlayerPreferences.trackLoopEnabled) R.drawable.repeat_on else R.drawable.repeat
            ).build()
        )

    private val playbackStateMutex = Mutex()
    private val metadataBuilder = MediaMetadata.Builder()

    private var timerJob: TimerJob? by mutableStateOf(null)
    private var radio: YouTubeRadio? = null

    private lateinit var bitmapProvider: BitmapProvider

    private val coroutineScope = CoroutineScope(Dispatchers.IO + Job())
    private var preferenceUpdaterJob: Job? = null
    private var volumeNormalizationJob: Job? = null
    private var crossfadeJob: Job? = null
    private var crossfadePairListener: Pair<ExoPlayer, Player.Listener>? = null
    private var sponsorBlockJob: Job? = null

    override var isInvincibilityEnabled by mutableStateOf(false)

    private var audioManager: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var bassBoost: BassBoost? = null
    private var reverb: PresetReverb? = null

    private val binder = Binder()

    private var isNotificationStarted = false

    // Media id of the item the error handler already re-prepared once, so a persistent
    // failure skips instead of retrying forever
    private var errorRecoveryMediaId: String? = null
    override val notificationId get() = ServiceNotifications.default.notificationId!!
    private val notificationActionReceiver = NotificationActionReceiver()

    private val mediaItemState = MutableStateFlow<MediaItem?>(null)
    private val isLikedState = mediaItemState
        .flatMapMerge { item ->
            item?.mediaId?.let {
                Database
                    .likedAt(it)
                    .distinctUntilChanged()
                    .cancellable()
            } ?: flowOf(null)
        }
        .map { it != null }
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    private var poiTimestamp: Long? by mutableStateOf(null)

    override fun onBind(intent: Intent?): AndroidBinder {
        super.onBind(intent)
        return binder
    }

    @Suppress("CyclomaticComplexMethod")
    override fun onCreate() {
        super.onCreate()

        notificationActionReceiver.register(flags = ContextCompat.RECEIVER_EXPORTED)

        bitmapProvider = BitmapProvider(
            getBitmapSize = {
                (512 * resources.displayMetrics.density)
                    .roundToInt()
                    .coerceAtMost(AppearancePreferences.maxThumbnailSize)
            },
            getColor = { isSystemInDarkMode ->
                if (isSystemInDarkMode) Color.BLACK else Color.WHITE
            },
            context = this
        )

        val deferred = Dependencies.takeOrCreateCacheDeferred(this)
        cacheDeferred = deferred
        cache = Proxy.newProxyInstance(
            Cache::class.java.classLoader,
            arrayOf(Cache::class.java)
        ) { _, method, args ->
            val resolved = resolvedCache ?: runBlocking { deferred.await() }.also { resolvedCache = it }
            try {
                method.invoke(resolved, *(args ?: emptyArray()))
            } catch (e: InvocationTargetException) {
                throw e.targetException
            }
        } as Cache
        player = createExoPlayer(handleAudioFocus = PlayerPreferences.handleAudioFocus).apply {
            addListener(this@PlayerService)
            addAnalyticsListener(
                PlaybackStatsListener(
                    /* keepHistory = */
                    false,
                    /* callback = */
                    this@PlayerService
                )
            )
        }

        updateRepeatMode()
        maybeRestorePlayerQueue()

        mediaSession = MediaSession(baseContext, TAG).apply {
            setCallback(SessionCallback())
            setPlaybackState(stateBuilder.build())
            setSessionActivity(activityPendingIntent<MainActivity>())
            isActive = true
        }

        coroutineScope.launch {
            var first = true
            combine(mediaItemState, isLikedState) { mediaItem, _ ->
                // work around NPE in other processes
                if (first) {
                    first = false
                    return@combine
                }

                if (mediaItem == null) return@combine
                withContext(Dispatchers.Main) {
                    updatePlaybackState()
                    if (isNotificationStarted) updateNotification()
                }
            }.collect()
        }

        maybeResumePlaybackWhenDeviceConnected()

        if (PlayerPreferences.streamSource.useYouTubeDl) coroutineScope.launch {
            delay(5_000L)
            Dependencies.warmUpYouTubeDl()
        }

        if (PlayerPreferences.streamSource.useYouTubeMusic) coroutineScope.launch {
            ensureZemerCipherInitialized(this@PlayerService)
            runCatching { CipherDeobfuscator.prewarm() }.let { }
        }

        preferenceUpdaterJob = coroutineScope.launch {
            fun <T : Any> subscribe(
                prop: SharedPreferencesProperty<T>,
                callback: (T) -> Unit
            ) = launch { prop.stateFlow.collectLatest { handler.post { callback(it) } } }

            subscribe(AppearancePreferences.isShowingThumbnailInLockscreenProperty) {
                maybeShowSongCoverInLockScreen()
            }

            subscribe(PlayerPreferences.bassBoostLevelProperty) { maybeBassBoost() }
            subscribe(PlayerPreferences.bassBoostProperty) { maybeBassBoost() }
            subscribe(PlayerPreferences.reverbProperty) { maybeReverb() }
            subscribe(PlayerPreferences.isInvincibilityEnabledProperty) {
                this@PlayerService.isInvincibilityEnabled = it
            }
            subscribe(PlayerPreferences.pitchProperty) {
                player.setPlaybackPitch(it.coerceAtLeast(0.01f))
            }
            subscribe(PlayerPreferences.queueLoopEnabledProperty) { updateRepeatMode() }
            subscribe(PlayerPreferences.resumePlaybackWhenDeviceConnectedProperty) {
                maybeResumePlaybackWhenDeviceConnected()
            }
            subscribe(PlayerPreferences.skipSilenceProperty) { player.skipSilenceEnabled = it }
            subscribe(PlayerPreferences.speedProperty) {
                player.setPlaybackSpeed(it.coerceAtLeast(0.01f))
                scheduleCrossfade()
            }
            subscribe(PlayerPreferences.trackLoopEnabledProperty) {
                updateRepeatMode()
                updateNotification()
            }
            subscribe(PlayerPreferences.volumeNormalizationBaseGainProperty) { maybeNormalizeVolume() }
            subscribe(PlayerPreferences.volumeNormalizationProperty) { maybeNormalizeVolume() }
            subscribe(PlayerPreferences.sponsorBlockEnabledProperty) { maybeSponsorBlock() }
            subscribe(PlayerPreferences.crossfadeDurationProperty) { scheduleCrossfade() }

            launch {
                val audioManager = getSystemService<AudioManager>()
                val stream = AudioManager.STREAM_MUSIC

                val min = when {
                    audioManager == null -> 0
                    isAtLeastAndroid9 -> audioManager.getStreamMinVolume(stream)
                    else -> 0
                }

                streamVolumeFlow(stream).collectLatest {
                    if (PlayerPreferences.stopOnMinimumVolume && it == min) handler.post(player::pause)
                }
            }
        }
    }

    private fun updateRepeatMode() {
        player.repeatMode = when {
            PlayerPreferences.trackLoopEnabled -> Player.REPEAT_MODE_ONE
            PlayerPreferences.queueLoopEnabled -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        scheduleCrossfade()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        maybeSavePlayerQueue()
        if (PlayerPreferences.stopWhenClosed) {
            broadcastPendingIntent<NotificationDismissReceiver>().send()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        // Saving rewrites the whole queue table; on resume nothing changed since the pause-time
        // save, so only persist when playback stops advancing
        if (!playWhenReady) maybeSavePlayerQueue() else maybeRecoverPlaybackError()
    }

    override fun onDestroy() {
        runCatching {
            maybeSavePlayerQueue()

            abortCrossfade()

            player.removeListener(this)
            player.stop()
            player.release()

            unregisterReceiver(notificationActionReceiver)

            mediaSession.isActive = false
            mediaSession.release()
            if (cacheDeferred.isCompleted) cache.release() else cacheDeferred.cancel()

            loudnessEnhancer?.release()
            bassBoost?.release()
            reverb?.release()
            if (isAtLeastAndroid6) audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
            preferenceUpdaterJob?.cancel()

            coroutineScope.cancel()
        }.let { }

        super.onDestroy()
    }

    override fun shouldBeInvincible() = !player.shouldBePlaying

    override fun onConfigurationChanged(newConfig: Configuration) {
        handler.post {
            if (!bitmapProvider.setDefaultBitmap() || player.currentMediaItem == null) return@post
            updateNotification()
        }

        super.onConfigurationChanged(newConfig)
    }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats
    ) {
        val totalPlayTimeMs = playbackStats.totalPlayTimeMs
        if (totalPlayTimeMs < 5000) return

        val mediaItem = eventTime.timeline[eventTime.windowIndex].mediaItem

        if (!DataPreferences.pausePlaytime || !DataPreferences.pauseHistory) {
            transaction {
                if (!DataPreferences.pausePlaytime) {
                    runCatching {
                        Database.incrementTotalPlayTimeMs(mediaItem.mediaId, totalPlayTimeMs)
                    }.let { }
                }
                if (!DataPreferences.pauseHistory) {
                    runCatching {
                        Database.insert(
                            Event(
                                songId = mediaItem.mediaId,
                                timestamp = System.currentTimeMillis(),
                                playTime = totalPlayTimeMs
                            )
                        )
                    }.let { }
                }
            }
        }

        maybeHarvestRelatedSongs(mediaItem)
    }

    /** Keeps what YouTube would play next to this song, as material for quick picks. */
    private val harvestingMediaIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private fun maybeHarvestRelatedSongs(mediaItem: MediaItem) {
        if (mediaItem.isLocal || DataPreferences.pauseHistory) return

        val mediaId = mediaItem.mediaId
        if (!harvestingMediaIds.add(mediaId)) return

        coroutineScope.launch {
            try {
                val known = runCatching { Database.hasRelatedSongs(mediaId) }.getOrDefault(false)
                if (known) return@launch

                storeRelatedPage(mediaItem)
            } finally {
                harvestingMediaIds.remove(mediaId)
            }
        }
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        loudnessEnhancer?.release()
        loudnessEnhancer = null
        bassBoost?.release()
        bassBoost = null
        reverb?.release()
        reverb = null

        maybeNormalizeVolume()
        maybeBassBoost()
        maybeReverb()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (!swappingCrossfade) abortCrossfade()

        if (
            AppearancePreferences.hideExplicit &&
            mediaItem?.mediaMetadata?.extras?.songBundle?.explicit == true
        ) {
            player.forceSeekToNext()
            return
        }

        mediaItemState.update { mediaItem }

        mediaItem?.let(::maybeHarvestRelatedSongs)

        maybeRecoverPlaybackError()
        maybeNormalizeVolume()
        maybeProcessRadio()
        if (!swappingCrossfade) scheduleCrossfade()

        with(bitmapProvider) {
            when {
                mediaItem == null -> load(null)
                mediaItem.mediaMetadata.artworkUri == lastUri -> bitmapProvider.load(lastUri)
            }
        }

        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
            updateMediaSessionQueue(player.currentTimeline)
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        // The item plays again, so a later error on it deserves a fresh retry
        if (playbackState == Player.STATE_READY) {
            errorRecoveryMediaId = null
            scheduleCrossfade()
        } else if (
            (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) &&
            !swappingCrossfade
        ) {
            abortCrossfade()
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        scheduleCrossfade()
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            if (isCrossfading && !swappingCrossfade) abortCrossfade()
            scheduleCrossfade()
        }
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        if (reason != Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) return
        updateMediaSessionQueue(timeline)
        maybeSavePlayerQueue()
        scheduleCrossfade()
    }

    override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
        mediaItemState.update { player.currentMediaItem }
        updateNotification()
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)
        if (!player.playWhenReady) return

        if (
            error.findCause<InvalidResponseCodeException>()?.responseCode == 416
        ) {
            player.pause()
            player.prepare()
            player.play()
            return
        }

        // Retry in place once per item: prepare() keeps the position, and a re-resolve can
        // outlive an expired stream URL. An item that fails twice falls through to the skip
        val mediaId = player.currentMediaItem?.mediaId
        if (mediaId != null && mediaId != errorRecoveryMediaId) {
            errorRecoveryMediaId = mediaId
            player.prepare()
            player.play()
            return
        }

        if (!PlayerPreferences.skipOnError || !player.hasNextMediaItem()) {
            abortCrossfade()
            return
        }

        val prev = player.currentMediaItem ?: return
        player.seekToNextMediaItem()

        ServiceNotifications.autoSkip.sendNotification(this) {
            this
                .setSmallIcon(R.drawable.app_icon)
                .setCategory(NotificationCompat.CATEGORY_ERROR)
                .setOnlyAlertOnce(false)
                .setContentIntent(activityPendingIntent<MainActivity>())
                .setContentText(
                    prev.mediaMetadata.title?.let {
                        getString(R.string.skip_on_error_notification, it)
                    } ?: getString(R.string.skip_on_error_notification_unknown_song)
                )
                .setContentTitle(getString(R.string.skip_on_error))
        }
    }

    private fun updateMediaSessionQueue(timeline: Timeline) = mediaSession.setQueue(
        List(timeline.windowCount) { index ->
            val mediaItem = timeline.getWindow(index, Timeline.Window()).mediaItem
            MediaSession.QueueItem(
                MediaDescription.Builder()
                    .setMediaId(mediaItem.mediaId)
                    .setTitle(mediaItem.mediaMetadata.title)
                    .setSubtitle(mediaItem.mediaMetadata.artist)
                    .setIconUri(mediaItem.mediaMetadata.artworkUri)
                    .build(),
                index.toLong()
            )
        }
    )

    private fun maybeRecoverPlaybackError() {
        if (player.playerError != null) player.prepare()
    }

    private fun maybeProcessRadio() {
        if (player.mediaItemCount - player.currentMediaItemIndex > 3) return

        radio?.let { radio ->
            coroutineScope.launch(Dispatchers.Main) {
                player.addMediaItems(radio.process())
            }
        }
    }

    private fun maybeSavePlayerQueue() {
        if (!PlayerPreferences.persistentQueue) return

        val mediaItems = player.currentTimeline.mediaItems
        val mediaItemIndex = player.currentMediaItemIndex
        val mediaItemPosition = player.currentPosition

        transaction {
            runCatching {
                Database.clearQueue()
                Database.insert(
                    mediaItems.mapIndexed { index, mediaItem ->
                        QueuedMediaItem(
                            mediaItem = mediaItem,
                            position = if (index == mediaItemIndex) mediaItemPosition else null
                        )
                    }
                )
            }.let { }
        }
    }

    private fun maybeRestorePlayerQueue() {
        if (!PlayerPreferences.persistentQueue) return

        transaction {
            val queue = Database.queue()
            if (queue.isEmpty()) return@transaction

            val index = queue
                .indexOfFirst { it.position != null }
                .coerceAtLeast(0)

            handler.post {
                runCatching {
                    player.setMediaItems(
                        /* mediaItems = */
                        queue.map { item ->
                            item.mediaItem.buildUpon()
                                .setUri(item.mediaItem.mediaId)
                                .setCustomCacheKey(item.mediaItem.mediaId)
                                .build()
                                .apply {
                                    mediaMetadata.extras?.songBundle?.apply {
                                        isFromPersistentQueue = true
                                    }
                                }
                        },
                        /* startIndex = */
                        index,
                        /* startPositionMs = */
                        queue[index].position ?: C.TIME_UNSET
                    )
                    player.prepare()
                    Dependencies.initialQueueItem = null
                }.let { }
            }
            Database.clearQueue()
        }
    }

    private fun maybeNormalizeVolume() {
        if (!PlayerPreferences.volumeNormalization) {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
            loudnessEnhancer = null
            volumeNormalizationJob?.cancel()
            volumeNormalizationJob?.invokeOnCompletion { volumeNormalizationJob = null }
            // The crossfade loop owns the volume while it runs
            if (!isCrossfading) player.volume = 1f
            return
        }

        if (player.audioSessionId == C.AUDIO_SESSION_ID_UNSET) return

        runCatching {
            if (loudnessEnhancer == null) loudnessEnhancer = LoudnessEnhancer(player.audioSessionId)
        }.onFailure { return }

        val songId = player.currentMediaItem?.mediaId ?: return
        volumeNormalizationJob?.cancel()
        volumeNormalizationJob = coroutineScope.launch {
            runCatching {
                fun Float?.toMb() = ((this ?: 0f) * 100).toInt()

                Database.loudnessDb(songId).distinctUntilChanged().cancellable().collectLatest { loudness ->
                    val loudnessMb = loudness.toMb().let {
                        if (it !in -2000..2000) {
                            withContext(Dispatchers.Main) {
                                toast(
                                    getString(
                                        R.string.loudness_normalization_extreme,
                                        getString(R.string.format_db, (it / 100f).toString())
                                    )
                                )
                            }

                            0
                        } else {
                            it
                        }
                    }

                    Database.loudnessBoost(songId).distinctUntilChanged().cancellable().collectLatest { boost ->
                        withContext(Dispatchers.Main) {
                            loudnessEnhancer?.setTargetGain(
                                PlayerPreferences.volumeNormalizationBaseGain.toMb() + boost.toMb() - loudnessMb
                            )
                            loudnessEnhancer?.enabled = true
                        }
                    }
                }
            }.let { }
        }
    }

    private fun scheduleCrossfade() {
        if (isCrossfading) return
        abortCrossfade()

        val seconds = PlayerPreferences.crossfadeDuration
        if (seconds <= 0) {
            player.volume = 1f
            return
        }
        val fadeMs = seconds * 1_000L
        val duration = player.duration
        val readyToSchedule = player.isPlaying &&
            player.repeatMode != Player.REPEAT_MODE_ONE &&
            player.nextMediaItemIndex != C.INDEX_UNSET &&
            duration != C.TIME_UNSET &&
            duration > fadeMs
        if (!readyToSchedule) return

        val remainingMs = duration - player.currentPosition
        if (remainingMs <= 500L) return

        val speed = player.playbackParameters.speed.coerceAtLeast(0.1f)
        val armDelayMs = ((remainingMs - fadeMs - 8_000L) / speed).toLong().coerceAtLeast(0L)
        val targetMediaId = player.currentMediaItem?.mediaId

        crossfadeJob = launchCrossfade(targetMediaId, armDelayMs, fadeMs)
    }

    private fun launchCrossfade(targetMediaId: String?, armDelayMs: Long, fadeMs: Long): Job =
        coroutineScope.launch(Dispatchers.Main) {
            var handedOff = false
            try {
                if (armDelayMs > 0L) delay(armDelayMs)
                if (isActive && player.currentMediaItem?.mediaId == targetMediaId && player.isPlaying) {
                    handedOff = runCrossfade(targetMediaId, fadeMs)
                }
            } finally {
                runCatching {
                    fadingPlayer?.volume = 0f
                    player.volume = 1f
                }.let { }
                cleanupCrossfade()
                if (handedOff) runCatching { scheduleCrossfade() }.let { }
            }
        }

    private suspend fun runCrossfade(targetMediaId: String?, fadeMs: Long): Boolean {
        val outgoing = player
        val nextPlayer = prepareIncomingPlayer(outgoing) ?: return false
        incomingPlayer = nextPlayer

        val effectiveFadeMs = awaitCrossfadePoint(outgoing, nextPlayer, targetMediaId, fadeMs)
            ?: return false

        isCrossfading = true
        nextPlayer.playWhenReady = true
        if (!awaitIncomingPlaying(outgoing, nextPlayer)) return false

        return rampCrossfade(outgoing, nextPlayer, effectiveFadeMs)
    }

    private fun prepareIncomingPlayer(outgoing: ExoPlayer): ExoPlayer? {
        val targetIndex = outgoing.nextMediaItemIndex
        if (targetIndex == C.INDEX_UNSET || targetIndex >= outgoing.mediaItemCount) return null

        val items = (0 until outgoing.mediaItemCount).map { outgoing.getMediaItemAt(it) }
        return createExoPlayer(handleAudioFocus = false).apply {
            setMediaItems(items)
            if (outgoing.shuffleModeEnabled) copyPlayOrder(from = outgoing, to = this)
            repeatMode = outgoing.repeatMode
            shuffleModeEnabled = outgoing.shuffleModeEnabled
            playbackParameters = outgoing.playbackParameters
            volume = 0f
            seekTo(targetIndex, 0L)
            playWhenReady = false
            prepare()
        }
    }

    private suspend fun awaitCrossfadePoint(
        outgoing: ExoPlayer,
        nextPlayer: ExoPlayer,
        targetMediaId: String?,
        fadeMs: Long
    ): Long? {
        while (currentCoroutineContext().isActive) {
            val activeSameTrack = player === outgoing &&
                outgoing.currentMediaItem?.mediaId == targetMediaId &&
                outgoing.isPlaying &&
                outgoing.repeatMode != Player.REPEAT_MODE_ONE
            if (!activeSameTrack) return null

            val remainingMs = (outgoing.duration - outgoing.currentPosition).coerceAtLeast(0L)
            if (remainingMs <= 300L || nextPlayer.playbackState == Player.STATE_IDLE) return null
            if (remainingMs <= fadeMs && nextPlayer.playbackState == Player.STATE_READY) {
                return remainingMs.coerceAtMost(fadeMs)
            }
            delay(40.milliseconds)
        }
        return null
    }

    private suspend fun awaitIncomingPlaying(outgoing: ExoPlayer, nextPlayer: ExoPlayer): Boolean {
        val deadline = SystemClock.elapsedRealtime() + 2_000L
        while (currentCoroutineContext().isActive && !nextPlayer.isPlaying) {
            if (!outgoing.isPlaying || SystemClock.elapsedRealtime() > deadline) return false
            delay(30.milliseconds)
        }
        return currentCoroutineContext().isActive
    }

    private suspend fun rampCrossfade(
        outgoing: ExoPlayer,
        nextPlayer: ExoPlayer,
        effectiveFadeMs: Long
    ): Boolean {
        val startOutVolume = runCatching { outgoing.volume }.getOrDefault(1f)
        var handedOff = false
        var heardMs = 0L
        var lastClock = SystemClock.elapsedRealtime()
        var lastPosition = nextPlayer.currentPosition

        while (currentCoroutineContext().isActive && heardMs < effectiveFadeMs) {
            delay(30.milliseconds)
            if (!handedOff && !outgoing.playWhenReady) return false

            val now = SystemClock.elapsedRealtime()
            val position = nextPlayer.currentPosition
            heardMs += heardDeltaMs(nextPlayer, now - lastClock, position - lastPosition)
            lastClock = now
            lastPosition = position

            val progress = (heardMs.toFloat() / effectiveFadeMs).coerceIn(0f, 1f)
            if (!applyCrossfadeGains(outgoing, nextPlayer, startOutVolume, progress)) break

            if (!handedOff && (progress >= 0.5f || outgoing.playbackState == Player.STATE_ENDED)) {
                handoffCrossfade(outgoing, nextPlayer)
                handedOff = true
            }
        }

        if (!handedOff && currentCoroutineContext().isActive) {
            handoffCrossfade(outgoing, nextPlayer)
            handedOff = true
        }
        return handedOff
    }

    private fun heardDeltaMs(nextPlayer: ExoPlayer, wallMs: Long, movedMs: Long): Long {
        val speed = nextPlayer.playbackParameters.speed.coerceAtLeast(0.1f)
        return when {
            movedMs in 0..(wallMs * 4 + 250) -> (movedMs / speed).toLong()
            nextPlayer.isPlaying -> wallMs
            else -> 0L
        }
    }

    private fun applyCrossfadeGains(
        outgoing: ExoPlayer,
        nextPlayer: ExoPlayer,
        startOutVolume: Float,
        progress: Float
    ): Boolean = try {
        val angle = progress * Math.PI / 2.0
        nextPlayer.volume = sin(angle).toFloat()
        outgoing.volume = startOutVolume * cos(angle).toFloat()
        true
    } catch (_: Exception) {
        false
    }

    private fun copyPlayOrder(from: Player, to: ExoPlayer) {
        val timeline = from.currentTimeline
        if (timeline.isEmpty || timeline.windowCount != to.mediaItemCount) return
        val order = ArrayList<Int>(timeline.windowCount)
        var index = timeline.getFirstWindowIndex(true)
        while (index != C.INDEX_UNSET && order.size < timeline.windowCount) {
            order += index
            index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, true)
        }
        if (order.size != timeline.windowCount) return
        to.setShuffleOrder(DefaultShuffleOrder(order.toIntArray(), System.currentTimeMillis()))
    }

    private fun handoffCrossfade(outgoing: ExoPlayer, nextPlayer: ExoPlayer) {
        incomingPlayer = null
        fadingPlayer = outgoing

        outgoing.removeListener(this)
        outgoing.pauseAtEndOfMediaItems = true

        val attributes = createAudioAttributes()
        outgoing.setAudioAttributes(attributes, false)
        nextPlayer.setAudioAttributes(attributes, PlayerPreferences.handleAudioFocus)

        player = nextPlayer
        nextPlayer.addListener(this)
        nextPlayer.addAnalyticsListener(PlaybackStatsListener(false, this))

        crossfadePairListener?.let { (p, l) -> runCatching { p.removeListener(l) }.let { } }
        val pairListener = object : Player.Listener {
            private fun follow() {
                val out = fadingPlayer
                if (!isCrossfading || out == null) {
                    nextPlayer.removeListener(this)
                    return
                }
                if (!nextPlayer.playWhenReady) {
                    out.pause()
                    return
                }
                val finished = out.playbackState == Player.STATE_ENDED ||
                    (out.duration > 0 && out.currentPosition >= out.duration - 250)
                if (!finished && !out.playWhenReady) out.play()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) = follow()
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = follow()
        }
        nextPlayer.addListener(pairListener)
        crossfadePairListener = nextPlayer to pairListener

        swappingCrossfade = true
        try {
            onAudioSessionIdChanged(nextPlayer.audioSessionId)
            onMediaItemTransition(player.currentMediaItem, Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
            updateMediaSessionMetadata()
            updatePlaybackState()
            if (isNotificationStarted) updateNotification()
        } finally {
            swappingCrossfade = false
        }
    }

    private fun abortCrossfade() {
        crossfadeJob?.cancel()
        crossfadeJob = null
        cleanupCrossfade()
        runCatching { player.volume = 1f }.let { }
    }

    private fun cleanupCrossfade() {
        crossfadePairListener?.let { (p, l) -> runCatching { p.removeListener(l) }.let { } }
        crossfadePairListener = null
        listOfNotNull(incomingPlayer, fadingPlayer).forEach { extra ->
            runCatching {
                extra.stop()
                extra.clearMediaItems()
                extra.release()
            }.let { }
        }
        incomingPlayer = null
        fadingPlayer = null
        isCrossfading = false
    }

    private fun createAudioAttributes() = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    private fun createExoPlayer(handleAudioFocus: Boolean): ExoPlayer =
        ExoPlayer.Builder(this, createRendersFactory(), createMediaSourceFactory())
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(
                /* audioAttributes = */
                createAudioAttributes(),
                /* handleAudioFocus = */
                handleAudioFocus
            )
            .setUsePlatformDiagnostics(false)
            .build()
            .apply {
                skipSilenceEnabled = PlayerPreferences.skipSilence
            }

    @Suppress("CyclomaticComplexMethod") // TODO: evaluate CyclomaticComplexMethod threshold
    private fun maybeSponsorBlock() {
        poiTimestamp = null

        if (!PlayerPreferences.sponsorBlockEnabled) {
            sponsorBlockJob?.cancel()
            sponsorBlockJob?.invokeOnCompletion { sponsorBlockJob = null }
            return
        }

        sponsorBlockJob?.cancel()
        sponsorBlockJob = coroutineScope.launch {
            mediaItemState.onStart { emit(mediaItemState.value) }.collectLatest { mediaItem ->
                poiTimestamp = null
                val videoId = mediaItem?.mediaId
                    ?.removePrefix("https://youtube.com/watch?v=")
                    ?.takeIf { it.isNotBlank() } ?: return@collectLatest

                SponsorBlock
                    .segments(videoId)
                    ?.onSuccess { segments ->
                        poiTimestamp =
                            segments.find { it.category == Category.PoiHighlight }?.start?.inWholeMilliseconds
                    }
                    ?.map { segments ->
                        segments
                            .sortedBy { it.start.inWholeMilliseconds }
                            .filter { it.action == Action.Skip }
                    }
                    ?.mapCatching { segments ->
                        suspend fun playerState() = withContext(Dispatchers.Main) {
                            player.currentPosition to player.playbackParameters.speed.toDouble()
                        }

                        suspend fun seek(millis: Long) =
                            withContext(Dispatchers.Main) { player.seekTo(millis) }

                        val ctx = currentCoroutineContext()
                        val lastSegmentEnd =
                            segments.lastOrNull()?.end?.inWholeMilliseconds ?: return@mapCatching

                        @Suppress("LoopWithTooManyJumpStatements")
                        do {
                            val (pos, speed) = playerState()
                            if (lastSegmentEnd < pos) {
                                // All segments passed; only a backwards seek can bring one back
                                delay(1.seconds)
                                continue
                            }

                            val nextSegment =
                                segments.firstOrNull { pos < it.end.inWholeMilliseconds }

                            if (nextSegment == null) {
                                delay(1.seconds)
                                continue
                            }

                            // Wait for next segment
                            if (nextSegment.start.inWholeMilliseconds > pos) {
                                val timeNextSegment = nextSegment.start.inWholeMilliseconds - pos
                                delay((timeNextSegment / speed).milliseconds)
                            }

                            val (currentPos, _) = playerState()
                            if (currentPos.milliseconds !in nextSegment.start..nextSegment.end) {
                                // Player is not in the segment for some reason, maybe the user seeked in the meantime
                                delay(500.milliseconds)
                                continue
                            }

                            seek(nextSegment.end.inWholeMilliseconds)
                        } while (ctx.isActive)
                    }?.onFailure {
                        it.printStackTrace()
                    }
            }
        }
    }

    private fun maybeBassBoost() {
        if (!PlayerPreferences.bassBoost) {
            runCatching {
                bassBoost?.enabled = false
                bassBoost?.release()
            }.let { }
            bassBoost = null
            maybeNormalizeVolume()
            return
        }

        if (player.audioSessionId == C.AUDIO_SESSION_ID_UNSET) return

        runCatching {
            if (bassBoost == null) bassBoost = BassBoost(0, player.audioSessionId)
            bassBoost?.setStrength(PlayerPreferences.bassBoostLevel.toShort())
            bassBoost?.enabled = true
        }.onFailure {
            toast(getString(R.string.error_bassboost_init))
        }
    }

    private fun maybeReverb() {
        if (PlayerPreferences.reverb == PlayerPreferences.Reverb.None) {
            runCatching {
                reverb?.enabled = false
                player.clearAuxEffectInfo()
                reverb?.release()
            }.let { }
            reverb = null
            return
        }

        if (player.audioSessionId == C.AUDIO_SESSION_ID_UNSET) return

        runCatching {
            if (reverb == null) reverb = PresetReverb(1, player.audioSessionId)
            reverb?.preset = PlayerPreferences.reverb.preset
            reverb?.enabled = true
            reverb?.id?.let { player.setAuxEffectInfo(AuxEffectInfo(it, 1f)) }
        }.let { }
    }

    private fun maybeShowSongCoverInLockScreen() = handler.post {
        val bitmap = if (isAtLeastAndroid13 || AppearancePreferences.isShowingThumbnailInLockscreen) {
            bitmapProvider.bitmap
        } else {
            null
        }
        val uri = player.mediaMetadata.artworkUri?.toString()?.thumbnail(512)

        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, bitmap)
        metadataBuilder.putString(MediaMetadata.METADATA_KEY_ART_URI, uri)

        metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bitmap)
        metadataBuilder.putString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI, uri)

        if (isAtLeastAndroid13 && player.currentMediaItemIndex == 0) {
            metadataBuilder.putText(
                MediaMetadata.METADATA_KEY_TITLE,
                "${player.mediaMetadata.title} "
            )
        }

        mediaSession.setMetadata(metadataBuilder.build())
    }

    private fun maybeResumePlaybackWhenDeviceConnected() {
        if (!isAtLeastAndroid6) return

        if (!PlayerPreferences.resumePlaybackWhenDeviceConnected) {
            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
            audioDeviceCallback = null
            return
        }
        if (audioManager == null) audioManager = getSystemService<AudioManager>()
        audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)

        audioDeviceCallback = object : AudioDeviceCallback() {
            private fun canPlayMusic(audioDeviceInfo: AudioDeviceInfo) =
                audioDeviceInfo.isSink && (
                    audioDeviceInfo.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        audioDeviceInfo.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        audioDeviceInfo.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                    )
                    .let {
                        if (!isAtLeastAndroid8) {
                            it
                        } else {
                            it || audioDeviceInfo.type == AudioDeviceInfo.TYPE_USB_HEADSET
                        }
                    }

            override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) {
                if (!player.isPlaying && addedDevices.any(::canPlayMusic)) player.play()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) = Unit
        }

        audioManager?.registerAudioDeviceCallback(audioDeviceCallback, handler)
    }

    private fun openEqualizer() =
        EqualizerIntentBundleAccessor.sendOpenEqualizer(player.audioSessionId)

    private fun closeEqualizer() =
        EqualizerIntentBundleAccessor.sendCloseEqualizer(player.audioSessionId)

    private fun updatePlaybackState() = coroutineScope.launch {
        playbackStateMutex.withLock {
            withContext(Dispatchers.Main) {
                mediaSession.setPlaybackState(
                    stateBuilder
                        .setActiveQueueItemId(player.currentMediaItemIndex.toLong())
                        .setState(
                            player.androidPlaybackState,
                            player.currentPosition,
                            player.playbackParameters.speed,
                            SystemClock.elapsedRealtime()
                        )
                        .setBufferedPosition(player.bufferedPosition)
                        .build()
                )
            }
        }
    }

    private val Player.androidPlaybackState
        get() = when (playbackState) {
            Player.STATE_BUFFERING -> if (playWhenReady) PlaybackState.STATE_BUFFERING else PlaybackState.STATE_PAUSED
            Player.STATE_READY -> if (playWhenReady) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
            Player.STATE_ENDED -> PlaybackState.STATE_STOPPED
            Player.STATE_IDLE -> PlaybackState.STATE_NONE
            else -> PlaybackState.STATE_NONE
        }

    private fun updateMediaSessionMetadata() {
        metadataBuilder
            .putText(
                MediaMetadata.METADATA_KEY_TITLE,
                player.mediaMetadata.title?.toString().orEmpty()
            )
            .putText(
                MediaMetadata.METADATA_KEY_ARTIST,
                player.mediaMetadata.artist?.toString().orEmpty()
            )
            .putText(
                MediaMetadata.METADATA_KEY_ALBUM,
                player.mediaMetadata.albumTitle?.toString().orEmpty()
            )
        if (player.duration != C.TIME_UNSET) {
            metadataBuilder.putLong(MediaMetadata.METADATA_KEY_DURATION, player.duration)
        }
        mediaSession.setMetadata(metadataBuilder.build())
    }

    // legacy behavior may cause inconsistencies, but not available on sdk 24 or lower
    @Suppress("DEPRECATION")
    override fun onEvents(player: Player, events: Player.Events) {
        // Metadata lives in the timeline/media item; pushing it over IPC on every event is wasteful
        if (
            events.containsAny(
                Player.EVENT_MEDIA_METADATA_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_TIMELINE_CHANGED
            ) && player.duration != C.TIME_UNSET
        ) {
            updateMediaSessionMetadata()
        }

        if (
            events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_IS_LOADING_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_PLAYBACK_PARAMETERS_CHANGED
            )
        ) updatePlaybackState()

        if (
            !events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_IS_LOADING_CHANGED,
                Player.EVENT_MEDIA_METADATA_CHANGED
            )
        ) {
            return
        }

        val notification = notification()

        if (notification == null) {
            isNotificationStarted = false
            makeInvincible(false)
            stopForeground(false)
            closeEqualizer()
            ServiceNotifications.default.cancel(this)
            return
        }

        if (player.shouldBePlaying && !isNotificationStarted) {
            isNotificationStarted = true
            startForegroundService(this@PlayerService, intent<PlayerService>())
            startForeground()
            makeInvincible(false)
            openEqualizer()
        } else if (isNotificationStarted) {
            if (!player.shouldBePlaying) closeEqualizer() else openEqualizer()
            updateNotification()
        }
    }

    private fun notification(): (NotificationCompat.Builder.() -> NotificationCompat.Builder)? {
        if (player.currentMediaItem == null) return null

        val mediaMetadata = player.mediaMetadata

        bitmapProvider.load(mediaMetadata.artworkUri) {
            maybeShowSongCoverInLockScreen()
            updateNotification()
        }

        return {
            @Suppress("DEPRECATION")
            this
                .setContentTitle(mediaMetadata.title?.toString().orEmpty())
                .setContentText(mediaMetadata.artist?.toString().orEmpty())
                .setSubText(player.playerError?.message)
                .setLargeIcon(bitmapProvider.bitmap)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setSmallIcon(
                    player.playerError?.let { R.drawable.alert_circle } ?: R.drawable.app_icon
                )
                .setOngoing(false)
                .setContentIntent(
                    activityPendingIntent<MainActivity>(flags = PendingIntent.FLAG_UPDATE_CURRENT)
                )
                .setDeleteIntent(broadcastPendingIntent<NotificationDismissReceiver>())
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .addAction(
                    R.drawable.play_skip_back,
                    getString(R.string.skip_back),
                    notificationActionReceiver.previous.pendingIntent
                )
                .let {
                    if (player.shouldBePlaying) {
                        it.addAction(
                            R.drawable.pause,
                            getString(R.string.pause),
                            notificationActionReceiver.pause.pendingIntent
                        )
                    } else {
                        it.addAction(
                            R.drawable.play,
                            getString(R.string.play),
                            notificationActionReceiver.play.pendingIntent
                        )
                    }
                }
                .addAction(
                    R.drawable.play_skip_forward,
                    getString(R.string.skip_forward),
                    notificationActionReceiver.next.pendingIntent
                )
                .addAction(
                    if (isLikedState.value) R.drawable.heart else R.drawable.heart_outline,
                    getString(R.string.like),
                    notificationActionReceiver.like.pendingIntent
                )
                .addAction(
                    if (PlayerPreferences.trackLoopEnabled) R.drawable.repeat_on else R.drawable.repeat,
                    getString(R.string.queue_loop),
                    notificationActionReceiver.loop.pendingIntent
                )
                .setStyle(
                    androidx.media.app.NotificationCompat.MediaStyle()
                        .setShowActionsInCompactView(0, 1, 2)
                        .setMediaSession(MediaSessionCompat.Token.fromToken(mediaSession.sessionToken))
                )
        }
    }

    private fun updateNotification() = runCatching {
        handler.post {
            notification()?.let { ServiceNotifications.default.sendNotification(this, it) }
        }
    }

    override fun startForeground() {
        notification()
            ?.let { ServiceNotifications.default.startForeground(this, it) }
    }

    private fun createMediaSourceFactory() = DefaultMediaSourceFactory(
        /* dataSourceFactory = */
        createYouTubeDataSourceResolverFactory(
            findMediaItem = { videoId ->
                withContext(Dispatchers.Main) {
                    player.findNextMediaItemById(videoId)
                }
            },
            context = applicationContext,
            cache = cache
        ),
        /* extractorsFactory = */
        DefaultExtractorsFactory()
    ).setLoadErrorHandlingPolicy(
        object : DefaultLoadErrorHandlingPolicy() {
            override fun isEligibleForFallback(exception: IOException) = true
        }
    )

    private fun createRendersFactory() = object : DefaultRenderersFactory(this) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean
        ): AudioSink {
            val minimumSilenceDuration =
                PlayerPreferences.minimumSilence.coerceIn(1000L..2_000_000L)

            @Suppress("DEPRECATION")
            return DefaultAudioSink.Builder(applicationContext)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioOutputPlaybackParameters(enableAudioTrackPlaybackParams)
                .setAudioOffloadSupportProvider(
                    DefaultAudioOffloadSupportProvider(applicationContext)
                )
                .setAudioProcessorChain(
                    DefaultAudioProcessorChain(
                        arrayOf(),
                        SilenceSkippingAudioProcessor(
                            /* minimumSilenceDurationUs = */
                            minimumSilenceDuration,
                            /* silenceRetentionRatio = */
                            0.01f,
                            /* maxSilenceToKeepDurationUs = */
                            minimumSilenceDuration,
                            /* minVolumeToKeepPercentageWhenMuting = */
                            0,
                            /* silenceThresholdLevel = */
                            256
                        ),
                        SonicAudioProcessor()
                    )
                )
                .build()
                .apply {
                    if (isAtLeastAndroid10) setOffloadMode(AudioSink.OFFLOAD_MODE_DISABLED)
                }
        }
    }

    @Stable
    inner class Binder : AndroidBinder() {
        val player: ExoPlayer
            get() = this@PlayerService.player

        val cache: Cache
            get() = this@PlayerService.cache

        val mediaSession
            get() = this@PlayerService.mediaSession

        val sleepTimerMillisLeft: StateFlow<Long?>?
            get() = timerJob?.millisLeft

        private var radioJob: Job? = null

        var isLoadingRadio by mutableStateOf(false)
            private set

        var invincible
            get() = isInvincibilityEnabled
            set(value) {
                isInvincibilityEnabled = value
            }

        val poiTimestamp get() = this@PlayerService.poiTimestamp

        fun setBitmapListener(listener: ((Bitmap?) -> Unit)?) = bitmapProvider.setListener(listener)

        fun startSleepTimer(delayMillis: Long) {
            timerJob?.cancel()

            timerJob = coroutineScope.timer(delayMillis) {
                ServiceNotifications.sleepTimer.sendNotification(this@PlayerService) {
                    this
                        .setContentTitle(getString(R.string.sleep_timer_ended))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .setOnlyAlertOnce(true)
                        .setShowWhen(true)
                        .setSmallIcon(R.drawable.app_icon)
                }

                handler.post {
                    player.pause()
                    player.stop()
                }
            }
        }

        fun cancelSleepTimer() {
            timerJob?.cancel()
            timerJob = null
        }

        fun setupRadio(endpoint: NavigationEndpoint.Endpoint.Watch?) =
            startRadio(endpoint = endpoint, justAdd = true)

        fun playRadio(endpoint: NavigationEndpoint.Endpoint.Watch?) =
            startRadio(endpoint = endpoint, justAdd = false)

        private fun startRadio(endpoint: NavigationEndpoint.Endpoint.Watch?, justAdd: Boolean) {
            radioJob?.cancel()
            radio = null

            YouTubeRadio(
                endpoint?.videoId,
                endpoint?.playlistId,
                endpoint?.playlistSetVideoId,
                endpoint?.params
            ).let { radioData ->
                isLoadingRadio = true
                radioJob = coroutineScope.launch {
                    val items = radioData.process().let { Database.filterBlacklistedSongs(it) }

                    withContext(Dispatchers.Main) {
                        if (justAdd) {
                            player.addMediaItems(items.drop(1))
                        } else {
                            player.forcePlayFromBeginning(items)
                        }
                    }

                    radio = radioData
                    isLoadingRadio = false
                }
            }
        }

        fun stopRadio() {
            isLoadingRadio = false
            radioJob?.cancel()
            radio = null
        }

        /**
         * This method should ONLY be called when the application (sc. activity) is in the foreground!
         */
        fun restartForegroundOrStop() {
            player.pause()
            isInvincibilityEnabled = false
            stopSelf()
        }

        fun isCached(song: SongWithContentLength) =
            song.contentLength?.let { cache.isCached(song.song.id, 0L, it) } ?: false

        fun playFromSearch(query: String) {
            coroutineScope.launch {
                Innertube.searchPage(
                    body = SearchBody(
                        query = query,
                        params = Innertube.SearchFilter.Song.value
                    ),
                    fromMusicShelfRendererContent = Innertube.SongItem.Companion::from
                )
                    ?.getOrNull()
                    ?.items
                    ?.firstOrNull()
                    ?.info
                    ?.endpoint
                    ?.let { playRadio(it) }
            }
        }
    }

    private fun likeAction() = mediaItemState.value?.let { mediaItem ->
        query {
            runCatching {
                Database.like(
                    songId = mediaItem.mediaId,
                    likedAt = if (isLikedState.value) null else System.currentTimeMillis()
                )
            }.let { }
        }
    }.let { }

    private fun loopAction() {
        PlayerPreferences.trackLoopEnabled = !PlayerPreferences.trackLoopEnabled
    }

    private inner class SessionCallback : MediaSession.Callback() {
        override fun onPlay() = player.play()
        override fun onPause() = player.pause()
        override fun onSkipToPrevious() = runCatching(player::forceSeekToPrevious).let { }
        override fun onSkipToNext() = runCatching(player::forceSeekToNext).let { }
        override fun onSeekTo(pos: Long) = player.seekTo(pos)
        override fun onStop() = player.pause()
        override fun onRewind() = player.seekToDefaultPosition()
        override fun onSkipToQueueItem(id: Long) =
            runCatching { player.seekToDefaultPosition(id.toInt()) }.let { }

        override fun onSetPlaybackSpeed(speed: Float) {
            PlayerPreferences.speed = speed.coerceIn(0.01f..2f)
        }

        override fun onPlayFromSearch(query: String?, extras: Bundle?) {
            if (query.isNullOrBlank()) return
            binder.playFromSearch(query)
        }

        override fun onCustomAction(action: String, extras: Bundle?) {
            super.onCustomAction(action, extras)
            when (action) {
                LIKE_ACTION -> likeAction()
                LOOP_ACTION -> loopAction()
            }
        }
    }

    inner class NotificationActionReceiver internal constructor() :
        ActionReceiver("app.exmusic.exilonium") {
        val pause by action { _, _ ->
            player.pause()
        }
        val play by action { _, _ ->
            player.play()
        }
        val next by action { _, _ ->
            player.forceSeekToNext()
        }
        val previous by action { _, _ ->
            player.forceSeekToPrevious()
        }
        val like by action { _, _ ->
            likeAction()
        }
        val loop by action { _, _ ->
            loopAction()
        }
    }

    class NotificationDismissReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = with(context) {
            stopService(intent<PlayerService>())
            Unit
        }
    }

    companion object {
        private const val DEFAULT_CACHE_DIRECTORY = "exoplayer"
        private const val DEFAULT_CHUNK_LENGTH = 512 * 1024L

        @Volatile
        private var databaseProvider: StandaloneDatabaseProvider? = null

        fun createDatabaseProvider(context: Context): StandaloneDatabaseProvider =
            databaseProvider ?: synchronized(this) {
                databaseProvider ?: StandaloneDatabaseProvider(context.applicationContext).also {
                    databaseProvider = it
                }
            }
        fun createCache(
            context: Context,
            directoryName: String = DEFAULT_CACHE_DIRECTORY,
            size: ExoPlayerDiskCacheSize = DataPreferences.exoPlayerDiskCacheMaxSize
        ) = with(context) {
            val cacheEvictor = when (size) {
                ExoPlayerDiskCacheSize.Unlimited -> NoOpCacheEvictor()
                else -> LeastRecentlyUsedCacheEvictor(size.bytes)
            }

            val directory = noBackupFilesDir.resolve(directoryName).apply {
                if (!exists()) mkdir()
            }

            SimpleCache(directory, cacheEvictor, createDatabaseProvider(context))
        }

        /**
         * Restates a resolution failure as the matching playback exception, so the player surfaces
         * why a song would not play rather than a generic error.
         */
        private fun Throwable.asPlaybackException(): PlaybackException = when (this) {
            is LoginRequiredPlaybackException -> LoginRequiredException(this)
            is UnplayablePlaybackException -> UnplayableException(this)
            is NoPlayableFormatException -> PlayableFormatNotFoundException(this)
            is InnertubeVideoIdMismatchException -> VideoIdMismatchException(this)
            is PlaybackStatusException -> RestrictedVideoException(this)
            else -> UnplayableException(this)
        }

        @Volatile
        private var zemerCipherInitialized = false

        private fun ensureZemerCipherInitialized(context: Context) {
            if (zemerCipherInitialized) return
            synchronized(this) {
                if (zemerCipherInitialized) return
                ZemerCipher.initialize(
                    context = context.applicationContext,
                    debugLogging = BuildConfig.DEBUG
                )
                zemerCipherInitialized = true
            }
        }

        /**
         * Resolves a stream according to [source], falling back to Zemer Cipher or yt-dlp when
         * YouTube Music could not produce a playable URL and the user allows it.
         */
        private suspend fun resolveStream(
            context: Context,
            mediaId: String,
            source: PlayerPreferences.StreamSource
        ): ResolvedStream {
            var lastError: Throwable? = null

            // Read before resolving: the attempt below raises the gate itself, and what matters
            // here is whether an earlier song had already run into it
            val wasGated = BotGate.isUp

            if (source.useYouTubeMusic) {
                runCatching {
                    resolveFromYouTubeMusic(mediaId)
                }.onSuccess { return it }.onFailure {
                    it.printStackTrace()
                    lastError = it
                }

                runCatching {
                    resolveFromZemerCipher(context, mediaId)
                }.onSuccess { return it }.onFailure { error ->
                    error.printStackTrace()
                    lastError?.let(error::addSuppressed)
                    lastError = error
                }
            }

            if (!source.useYouTubeDl) throw lastError ?: UnplayableException()

            // yt-dlp asks the same endpoint the same way, so while the bot check is up it spends
            // several seconds of Python to arrive at the same refusal. Once one song has proved the
            // gate is closed, the rest of the queue skips straight past it.
            lastError?.let { if (wasGated && it.isBotCheck) throw it }

            return runCatching {
                resolveFromYouTubeDl(mediaId)
            }.getOrElse { youTubeDlError ->
                lastError?.let(youTubeDlError::addSuppressed)
                throw youTubeDlError
            }
        }

        private suspend fun fetchZemerPlayerResponse(
            webContext: app.exmusic.providers.innertube.models.Context,
            mediaId: String,
            sts: String?,
            playerRequestPoToken: String?
        ): app.exmusic.providers.innertube.models.PlayerResponse {
            val response = Innertube.player(
                body = PlayerBody(
                    context = webContext,
                    videoId = mediaId,
                    playbackContext = sts?.let {
                        PlayerBody.PlaybackContext(
                            PlayerBody.PlaybackContext.ContentPlaybackContext(signatureTimestamp = it)
                        )
                    },
                    serviceIntegrityDimensions = playerRequestPoToken?.let {
                        PlayerBody.ServiceIntegrityDimensions(poToken = it)
                    }
                ),
                checkIsValid = false,
                contexts = listOf(webContext)
            )?.getOrElse { throw it.asPlaybackException() } ?: throw UnplayableException()

            when (val status = response.playabilityStatus?.status) {
                "OK" -> Unit
                "LOGIN_REQUIRED" -> throw LoginRequiredException(null)
                "UNPLAYABLE" -> throw UnplayableException(null)
                else -> throw UnplayableException(PlaybackStatusException(status, response.playabilityStatus?.reason))
            }

            return response
        }

        private suspend fun buildZemerStreamUri(
            mediaId: String,
            format: app.exmusic.providers.innertube.models.PlayerResponse.StreamingData.AdaptiveFormat,
            cpn: String?,
            streamingDataPoToken: String?
        ): Uri {
            val baseUrl = format.signatureCipher
                ?.let { CipherDeobfuscator.deobfuscateStreamUrl(it, mediaId) }
                ?: format.url
                ?: throw UnplayableException()
            val resolvedUrl = CipherDeobfuscator.transformNParamInUrl(baseUrl)

            return resolvedUrl.toUri().buildUpon().apply {
                cpn?.let { appendQueryParameter("cpn", it) }
                streamingDataPoToken?.let { appendQueryParameter("pot", it) }
            }.build()
        }

        private suspend fun resolveZemerClient(
            webContext: app.exmusic.providers.innertube.models.Context,
            mediaId: String,
            sts: String?,
            poToken: com.zemer.cipher.potoken.PoTokenResult?
        ): ResolvedStream {
            val response = fetchZemerPlayerResponse(
                webContext = webContext,
                mediaId = mediaId,
                sts = sts,
                playerRequestPoToken = poToken?.playerRequestPoToken
            )

            val streamingData = response.streamingData ?: throw UnplayableException()
            val format = streamingData.highestQualityFormat ?: throw UnplayableException()
            val headers = webContext.client.streamHeaders
            val streamingPot = poToken?.streamingDataPoToken

            var uri = buildZemerStreamUri(mediaId, format, response.cpn, streamingPot)
            if (!Innertube.servesBytes(uri.toString(), headers)) {
                val configChanged = runCatching { CipherDeobfuscator.onStreamRejected() }.getOrDefault(false)
                if (!configChanged) throw UnplayableException()

                uri = buildZemerStreamUri(mediaId, format, response.cpn, streamingPot)
                if (!Innertube.servesBytes(uri.toString(), headers)) throw UnplayableException()
            }

            return ResolvedStream(
                uri = uri,
                contentLength = format.contentLength,
                itag = format.itag,
                mimeType = format.mimeType,
                bitrate = format.bitrate,
                loudnessDb = response.playerConfig?.audioConfig?.normalizedLoudnessDb,
                lastModified = format.lastModified,
                approxDurationMs = format.approxDurationMs,
                validUntil = streamingData.expiresInSeconds
                    ?.seconds
                    ?.let { Clock.System.now() + it },
                headers = headers,
                isZemer = true
            )
        }

        private suspend fun resolveFromZemerCipher(context: Context, mediaId: String): ResolvedStream {
            ensureZemerCipherInitialized(context)

            val sts = CipherDeobfuscator.signatureTimestamp()?.toString()
            val visitorData = VisitorData.get()
            val poToken = if (visitorData == VisitorData.FALLBACK) null else runCatching {
                PoTokenGenerator.getWebClientPoToken(mediaId, visitorData)
            }.getOrNull()

            val clients = listOf(
                app.exmusic.providers.innertube.models.Context.DefaultWeb,
                app.exmusic.providers.innertube.models.Context.DefaultTvSimply
            )

            var lastError: Throwable? = null
            for (client in clients) {
                runCatching {
                    resolveZemerClient(client, mediaId, sts, poToken)
                }.onSuccess { return it }.onFailure { error ->
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    lastError?.let(error::addSuppressed)
                    lastError = error
                }
            }

            throw lastError ?: UnplayableException()
        }

        private suspend fun resolveFromYouTubeMusic(mediaId: String): ResolvedStream {
            val playback = Innertube.playback(videoId = mediaId)
                ?.getOrElse { throw it.asPlaybackException() }
                ?: throw UnplayableException()

            val uri = playback.url.toUri().let {
                if (playback.cpn == null) it
                else it
                    .buildUpon()
                    .appendQueryParameter("cpn", playback.cpn)
                    .build()
            }

            return ResolvedStream(
                uri = uri,
                contentLength = playback.format.contentLength,
                itag = playback.format.itag,
                mimeType = playback.format.mimeType,
                bitrate = playback.format.bitrate,
                loudnessDb = playback.loudnessDb,
                lastModified = playback.format.lastModified,
                approxDurationMs = playback.format.approxDurationMs,
                validUntil = playback.expiresInSeconds
                    ?.seconds
                    ?.let { Clock.System.now() + it },
                headers = playback.streamHeaders,
                clientKey = playback.clientKey
            )
        }

        private suspend fun resolveFromYouTubeDl(mediaId: String): ResolvedStream {
            val body = Innertube.player(PlayerBody(videoId = mediaId))?.getOrNull()
            val youtubeFormat = body?.streamingData?.highestQualityFormat

            // Surfacing yt-dlp's own failure rather than folding it into a mismatch, which reads
            // as "we got the wrong song" when the truth is that yt-dlp never answered
            val info = runCatching {
                Dependencies.runDownload(mediaId)
            }.mapCatching {
                YouTubeDLResponse.fromString(it)
            }.getOrElse {
                it.printStackTrace()
                throw UnplayableException(it)
            }
            if (info.id != mediaId) throw VideoIdMismatchException()
            val format = info.formats?.firstOrNull { it.formatId == info.formatId }

            val uri = runCatching { info.url?.toUri() }.getOrNull() ?: throw UnplayableException()

            return ResolvedStream(
                uri = uri,
                contentLength = info.contentLength,
                itag = info.formatId?.toIntOrNull(),
                mimeType = youtubeFormat?.mimeType,
                bitrate = format?.abr?.let { it * 1000 }?.toLong(),
                loudnessDb = body?.playerConfig?.audioConfig?.normalizedLoudnessDb,
                lastModified = youtubeFormat?.lastModified,
                approxDurationMs = youtubeFormat?.approxDurationMs,
                // yt-dlp URLs carry their own expiry, which we cannot read here
                validUntil = null
            )
        }

        @Suppress("CyclomaticComplexMethod")
        fun createYouTubeDataSourceResolverFactory(
            context: Context,
            cache: Cache,
            chunkLength: Long? = DEFAULT_CHUNK_LENGTH,
            findMediaItem: suspend (videoId: String) -> MediaItem? = { null },
            uriCache: UriCache<String, StreamMeta> = UriCache()
        ): DataSource.Factory = ResolvingDataSource.Factory(
            ConditionalCacheDataSourceFactory(
                cacheDataSourceFactory = cache.readOnlyWhen { PlayerPreferences.pauseCache }.asDataSource,
                upstreamDataSourceFactory = if (chunkLength == null) {
                    ChunkedDataSourceFactory(context.defaultDataSource, DEFAULT_CHUNK_LENGTH)
                } else context.defaultDataSource,
                shouldCache = { !it.isLocal }
            )
        ) { dataSpec ->
            val mediaId = dataSpec.key?.removePrefix("https://youtube.com/watch?v=")
                ?: error("A key must be set")

            /**
             * Bounds this read to a single chunk starting where the player asked, so a seek costs
             * one chunk rather than the rest of the song.
             *
             * The offset handed to [DataSpec.subrange] is relative to the position already on the
             * spec, so it has to stay zero: adding the position to itself would send the request to
             * twice the offset the player is waiting on, which reads as a seek where the bar keeps
             * moving and nothing plays. Only the length is ours to set, and it is measured from
             * that same position so the final chunk stops at the end of the stream.
             */
            fun DataSpec.ranged(meta: StreamMeta): DataSpec {
                val spec =
                    if (meta.headers.isEmpty()) this else withAdditionalHeaders(meta.headers)

                if (chunkLength == null || meta.contentLength == null) return spec

                val length = (meta.contentLength - position).coerceAtMost(chunkLength)

                return spec.subrange(0, length)
            }

            val cachedLength = ContentMetadata.getContentLength(cache.getContentMetadata(mediaId))
            val knownLength = cachedLength.takeIf { it != C.LENGTH_UNSET.toLong() }
                ?: runCatching { Database.formatContentLength(mediaId) }.getOrNull()
            val remainingCached = knownLength?.let { (it - dataSpec.position).coerceAtLeast(0L) }
            val requestedLength = dataSpec.length.takeIf { it != C.LENGTH_UNSET.toLong() }
            val checkLength = listOfNotNull(requestedLength, remainingCached).minOrNull()
            val isCachedRange =
                (knownLength != null && dataSpec.position >= knownLength) ||
                    (checkLength != null && checkLength > 0L && cache.isCached(mediaId, dataSpec.position, checkLength))

            if (dataSpec.isLocal || isCachedRange) {
                // If SimpleCache lacks exo_len metadata, bound an unbounded read to Format.contentLength
                // so CacheDataSource stops cleanly at EOF instead of probing upstream offline.
                if (
                    !dataSpec.isLocal &&
                    cachedLength == C.LENGTH_UNSET.toLong() &&
                    requestedLength == null &&
                    remainingCached != null &&
                    remainingCached > 0L
                ) {
                    dataSpec.subrange(0, remainingCached)
                } else {
                    dataSpec
                }
            } else {
                uriCache[mediaId]?.let { cachedUri ->
                    dataSpec
                        .withUri(cachedUri.uri)
                        .ranged(cachedUri.meta)
                } ?: run {
                    val (stream, mediaItem) = runBlocking(Dispatchers.IO) {
                        val resolved = resolveStream(
                            context = context,
                            mediaId = mediaId,
                            source = PlayerPreferences.streamSource
                        )
                        resolved to runCatching { findMediaItem(mediaId) }.getOrNull()
                    }

                    val extras = mediaItem?.mediaMetadata?.extras?.songBundle
                    if (extras?.durationText == null) stream.approxDurationMs
                        ?.div(1000)
                        ?.let(DateUtils::formatElapsedTime)
                        ?.removePrefix("0")
                        ?.let { durationText ->
                            extras?.durationText = durationText
                            Database.updateDurationText(mediaId, durationText)
                        }

                    transaction {
                        runCatching {
                            mediaItem?.let(Database::insert)
                            Database.insert(
                                Format(
                                    songId = mediaId,
                                    itag = stream.itag,
                                    mimeType = stream.mimeType,
                                    bitrate = stream.bitrate,
                                    loudnessDb = stream.loudnessDb,
                                    contentLength = stream.contentLength,
                                    lastModified = stream.lastModified
                                )
                            )
                        }.let { }
                    }

                    val meta = StreamMeta(
                        contentLength = stream.contentLength,
                        headers = stream.headers,
                        clientKey = stream.clientKey,
                        isZemer = stream.isZemer
                    )

                    uriCache.push(
                        key = mediaId,
                        meta = meta,
                        uri = stream.uri,
                        validUntil = stream.validUntil
                    )

                    dataSpec
                        .withUri(stream.uri)
                        .ranged(meta)
                }
            }
        }
            .handleUnknownErrors()
            // A stream URL can start serving 403s partway through, which strands playback mid-song
            // unless the URL is resolved again
            .retryIf(
                maxRetries = 1,
                printStackTrace = true
            ) { dataSpec, ex ->
                val isForbidden = ex.findCause<InvalidResponseCodeException>()?.responseCode == 403 ||
                    ex.findCause<ClientRequestException>()?.response?.status?.value == 403 ||
                    ex.findCause<InvalidHttpCodeException>() != null

                if (isForbidden) {
                    // Blaming the client that produced the URL sends the retry to a different one,
                    // where clearing the cache alone would resolve the same dead stream again
                    dataSpec.key
                        ?.removePrefix("https://youtube.com/watch?v=")
                        ?.let { mediaId ->
                            val meta = uriCache[mediaId]?.meta
                            when {
                                meta?.clientKey != null -> {
                                    Innertube.markPlaybackFailure(videoId = mediaId, clientKey = meta.clientKey)
                                }

                                meta?.isZemer == true -> {
                                    // Self-heal stale player.js / cipher config before retrying
                                    runBlocking {
                                        runCatching { CipherDeobfuscator.onStreamRejected() }
                                    }
                                }
                            }
                        }
                }
                uriCache.clear()

                isForbidden
            }
            .handleRangeErrors()
    }
}
