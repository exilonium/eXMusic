package app.exmusic.exilonium.preferences

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.exmusic.core.data.enums.CoilDiskCacheSize
import app.exmusic.core.data.enums.ExoPlayerDiskCacheSize
import app.exmusic.exilonium.GlobalPreferencesHolder
import app.exmusic.exilonium.R
import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.VisitorData
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

object DataPreferences : GlobalPreferencesHolder() {
    var coilDiskCacheMaxSize by enum(CoilDiskCacheSize.`128MB`)
    var exoPlayerDiskCacheMaxSize by enum(ExoPlayerDiskCacheSize.`2GB`)
    var pauseHistory by boolean(false)
    var pausePlaytime by boolean(false)
    var pauseSearchHistory by boolean(false)
    val topListLengthProperty = int(50)
    var topListLength by topListLengthProperty
    val topListPeriodProperty = enum(TopListPeriod.AllTime)
    var topListPeriod by topListPeriodProperty
    var versionCheckPeriod by enum(VersionCheckPeriod.Daily)
    var lastNotifiedVersion by string("")

    /** The shelves last shown under quick picks, so they survive going offline. */
    var cachedQuickPicks by json(Innertube.RelatedPage())
    var autoSyncPlaylists by boolean(true)

    /** Kept between runs so YouTube sees the same listener each launch. See [VisitorData]. */
    var visitorData by string("")
    var autoBackupPeriod by enum(AutoBackupPeriod.Off)
    var autoBackupFolderUri by string("")
    var autoBackupMaxCount by int(10)
    var lastAutoBackupTime by long(0L)

    enum class TopListPeriod(
        val displayName: @Composable () -> String,
        val duration: Duration? = null
    ) {
        PastDay(displayName = { stringResource(R.string.past_24_hours) }, duration = 1.days),
        PastWeek(displayName = { stringResource(R.string.past_week) }, duration = 7.days),
        PastMonth(displayName = { stringResource(R.string.past_month) }, duration = 30.days),
        PastYear(displayName = { stringResource(R.string.past_year) }, 365.days),
        AllTime(displayName = { stringResource(R.string.all_time) })
    }

    @Suppress("unused")
    enum class VersionCheckPeriod(
        val displayName: @Composable () -> String,
        val period: Duration?
    ) {
        Off(displayName = { stringResource(R.string.off_text) }, period = null),
        Hourly(displayName = { stringResource(R.string.hourly) }, period = 1.hours),
        Daily(displayName = { stringResource(R.string.daily) }, period = 1.days),
        Weekly(displayName = { stringResource(R.string.weekly) }, period = 7.days)
    }

    @Suppress("unused")
    enum class AutoBackupPeriod(
        val displayName: @Composable () -> String,
        val period: Duration?
    ) {
        Off(displayName = { stringResource(R.string.off_text) }, period = null),
        Daily(displayName = { stringResource(R.string.daily) }, period = 1.days),
        Weekly(displayName = { stringResource(R.string.weekly) }, period = 7.days)
    }
}
