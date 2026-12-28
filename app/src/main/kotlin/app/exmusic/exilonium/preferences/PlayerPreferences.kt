package app.exmusic.exilonium.preferences

import android.media.audiofx.PresetReverb
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.exmusic.exilonium.GlobalPreferencesHolder
import app.exmusic.exilonium.R
import app.exmusic.exilonium.utils.LyricsSource

object PlayerPreferences : GlobalPreferencesHolder() {
    val isInvincibilityEnabledProperty = boolean(false)
    var isInvincibilityEnabled by isInvincibilityEnabledProperty
    val trackLoopEnabledProperty = boolean(false)
    var trackLoopEnabled by trackLoopEnabledProperty
    val queueLoopEnabledProperty = boolean(true)
    var queueLoopEnabled by queueLoopEnabledProperty
    val skipSilenceProperty = boolean(false)
    var skipSilence by skipSilenceProperty
    val volumeNormalizationProperty = boolean(false)
    var volumeNormalization by volumeNormalizationProperty
    val volumeNormalizationBaseGainProperty = float(5.00f)
    var volumeNormalizationBaseGain by volumeNormalizationBaseGainProperty
    val bassBoostProperty = boolean(false)
    var bassBoost by bassBoostProperty
    val bassBoostLevelProperty = int(300)
    var bassBoostLevel by bassBoostLevelProperty
    val reverbProperty = enum(Reverb.None)
    var reverb by reverbProperty
    val resumePlaybackWhenDeviceConnectedProperty = boolean(false)
    var resumePlaybackWhenDeviceConnected by resumePlaybackWhenDeviceConnectedProperty
    val speedProperty = float(1f)
    var speed by speedProperty
    val pitchProperty = float(1f)
    var pitch by pitchProperty
    var minimumSilence by long(2_000_000L)
    var persistentQueue by boolean(true)
    var stopWhenClosed by boolean(false)
    var stopOnMinimumVolume by boolean(true)

    var isShowingLyrics by boolean(false)
    var isShowingSynchronizedLyrics by boolean(true)
    var wordSyncedLyrics by boolean(true)

    var isShowingPrevButtonCollapsed by boolean(true)
    var horizontalSwipeToClose by boolean(false)
    var horizontalSwipeToRemoveItem by boolean(true)

    var playerLayout by enum(PlayerLayout.Classic)
    var seekBarStyle by enum(SeekBarStyle.Wavy)
    var showLike by boolean(false)
    var showRemaining by boolean(false)
    var lyricsKeepScreenAwake by boolean(false)
    var lyricsShowSystemBars by boolean(true)
    var lyricsBlur by boolean(true)
    var lyricsSourceOrder by string(LyricsSource.defaultOrderString)
    var disabledLyricsSources by string("")
    var prioritizeWordSyncedLyrics by boolean(true)

    var skipOnError by boolean(true)
    var handleAudioFocus by boolean(true)

    var pauseCache by boolean(false)

    var streamSource by enum(StreamSource.YouTubeMusicWithFallback)

    val sponsorBlockEnabledProperty = boolean(false)
    var sponsorBlockEnabled by sponsorBlockEnabledProperty

    // Seconds; 0 turns the fade off
    val crossfadeDurationProperty = int(0)
    var crossfadeDuration by crossfadeDurationProperty

    /**
     * Where a playable stream URL comes from.
     */
    enum class StreamSource(
        val useYouTubeMusic: Boolean,
        val useYouTubeDl: Boolean,
        val displayName: @Composable () -> String,
        val description: @Composable () -> String
    ) {
        YouTubeMusicWithFallback(
            useYouTubeMusic = true,
            useYouTubeDl = true,
            displayName = { stringResource(R.string.stream_source_youtube_music_with_fallback) },
            description = {
                stringResource(R.string.stream_source_youtube_music_with_fallback_description)
            }
        ),
        YouTubeMusic(
            useYouTubeMusic = true,
            useYouTubeDl = false,
            displayName = { stringResource(R.string.stream_source_youtube_music) },
            description = { stringResource(R.string.stream_source_youtube_music_description) }
        ),
        YouTubeDl(
            useYouTubeMusic = false,
            useYouTubeDl = true,
            displayName = { stringResource(R.string.stream_source_yt_dlp) },
            description = { stringResource(R.string.stream_source_yt_dlp_description) }
        )
    }

    enum class PlayerLayout(val displayName: @Composable () -> String) {
        Classic(displayName = { stringResource(R.string.classic_player_layout_name) }),
        New(displayName = { stringResource(R.string.new_player_layout_name) })
    }

    enum class SeekBarStyle(val displayName: @Composable () -> String) {
        Static(displayName = { stringResource(R.string.static_seek_bar_name) }),
        Wavy(displayName = { stringResource(R.string.wavy_seek_bar_name) })
    }

    @Suppress("unused")
    enum class Reverb(val preset: Short, val displayName: @Composable () -> String) {
        None(
            preset = PresetReverb.PRESET_NONE,
            displayName = { stringResource(R.string.none) }
        ),
        SmallRoom(
            preset = PresetReverb.PRESET_SMALLROOM,
            displayName = { stringResource(R.string.reverb_small_room) }
        ),
        MediumRoom(
            preset = PresetReverb.PRESET_MEDIUMROOM,
            displayName = { stringResource(R.string.reverb_medium_room) }
        ),
        LargeRoom(
            preset = PresetReverb.PRESET_LARGEROOM,
            displayName = { stringResource(R.string.reverb_large_room) }
        ),
        MediumHall(
            preset = PresetReverb.PRESET_MEDIUMHALL,
            displayName = { stringResource(R.string.reverb_medium_hall) }
        ),
        LargeHall(
            preset = PresetReverb.PRESET_LARGEHALL,
            displayName = { stringResource(R.string.reverb_large_hall) }
        ),
        Plate(
            preset = PresetReverb.PRESET_PLATE,
            displayName = { stringResource(R.string.reverb_plate) }
        )
    }
}
