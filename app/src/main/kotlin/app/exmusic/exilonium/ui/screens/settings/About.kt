package app.exmusic.exilonium.ui.screens.settings

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.exmusic.core.data.utils.Version
import app.exmusic.core.data.utils.version
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.utils.isAtLeastAndroid13
import app.exmusic.core.ui.utils.isCompositionLaunched
import app.exmusic.exilonium.BuildConfig
import app.exmusic.exilonium.MainActivity
import app.exmusic.exilonium.R
import app.exmusic.exilonium.UpdateState
import app.exmusic.exilonium.preferences.DataPreferences
import app.exmusic.exilonium.service.ServiceNotifications
import app.exmusic.exilonium.setUpdateState
import app.exmusic.exilonium.ui.components.themed.CircularProgressIndicator
import app.exmusic.exilonium.ui.components.themed.DefaultDialog
import app.exmusic.exilonium.ui.screens.Route
import app.exmusic.exilonium.utils.activityPendingIntent
import app.exmusic.exilonium.utils.bold
import app.exmusic.exilonium.utils.center
import app.exmusic.exilonium.utils.cleanupApk
import app.exmusic.exilonium.utils.hasPermission
import app.exmusic.exilonium.utils.semiBold
import app.exmusic.providers.github.GitHub
import app.exmusic.providers.github.models.Release
import app.exmusic.providers.github.requests.releases
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.toJavaDuration

private val VERSION_NAME = BuildConfig.VERSION_NAME.substringBeforeLast("-")
private const val REPO_OWNER = "exilonium"
private const val REPO_NAME = "exmusic"

private data class Contributor(
    val name: String,
    @field:StringRes val descriptionId: Int,
    val url: String
)

private val contributors = listOf(
    Contributor(
        name = "exilonium",
        descriptionId = R.string.contributor_exilonium,
        url = "https://github.com/exilonium"
    ),
    Contributor(
        name = "bartoostveen (formerly 25huizengek1)",
        descriptionId = R.string.contributor_vitune,
        url = "https://github.com/bartoostveen"
    ),
    Contributor(
        name = "vfsfitvnm",
        descriptionId = R.string.contributor_vimusic,
        url = "https://github.com/vfsfitvnm"
    ),
    Contributor(
        name = "Jigen-Ohtsusuki",
        descriptionId = R.string.contributor_zimusic,
        url = "https://github.com/Jigen-Ohtsusuki"
    )
)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private val permission = Manifest.permission.POST_NOTIFICATIONS

class VersionCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    companion object {
        private const val WORK_TAG = "version_check_worker"
        private const val LAUNCH_CHECK_TAG = "version_check_launch"
        private const val LAUNCH_CHECK_COOLDOWN_MS = 3_600_000L

        @Volatile
        private var lastLaunchCheckElapsedMs = 0L

        fun upsert(context: Context, period: Duration?) = runCatching {
            val workManager = WorkManager.getInstance(context)

            if (period == null) {
                workManager.cancelAllWorkByTag(WORK_TAG)
                return@runCatching
            }

            val request = PeriodicWorkRequestBuilder<VersionCheckWorker>(period.toJavaDuration())
                .addTag(WORK_TAG)
                .setConstraints(
                    Constraints(
                        requiredNetworkType = NetworkType.CONNECTED,
                        requiresBatteryNotLow = true
                    )
                )
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_TAG,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                request
            )

            Unit
        }.also { it.exceptionOrNull()?.printStackTrace() }

        fun checkNow(context: Context) {
            val now = SystemClock.elapsedRealtime()
            if (lastLaunchCheckElapsedMs != 0L && now - lastLaunchCheckElapsedMs < LAUNCH_CHECK_COOLDOWN_MS) return
            lastLaunchCheckElapsedMs = now

            runCatching {
                val request = OneTimeWorkRequestBuilder<VersionCheckWorker>()
                    .addTag(LAUNCH_CHECK_TAG)
                    .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                    .build()

                WorkManager.getInstance(context).enqueueUniqueWork(
                    LAUNCH_CHECK_TAG,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }.also { it.exceptionOrNull()?.printStackTrace() }
        }
    }

    override suspend fun doWork(): Result = with(applicationContext) {
        cleanupApk(this)

        val result = withContext(Dispatchers.IO) {
            VERSION_NAME.version
                .getNewerVersion()
                .also { it?.exceptionOrNull()?.printStackTrace() }
        }

        result?.getOrNull()?.let { release ->
            val apkUrl = release.selectApkUrl()

            if (apkUrl != null) {
                setUpdateState(UpdateState.Available(release, apkUrl))
                if (
                    release.tag != DataPreferences.lastNotifiedVersion &&
                    (!isAtLeastAndroid13 || hasPermission(permission))
                ) {
                    DataPreferences.lastNotifiedVersion = release.tag
                    ServiceNotifications.version.sendNotification(this) {
                        setSmallIcon(R.drawable.download)
                            .setContentTitle(getString(R.string.new_version_available))
                            .setContentText(release.name ?: release.tag)
                            .setContentIntent(activityPendingIntent<MainActivity>())
                            .setAutoCancel(true)
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                    }
                }
            }
        }

        return when {
            result == null || result.isFailure -> Result.retry()
            result.isSuccess -> Result.success()
            else -> Result.failure()
        }
    }
}

private fun Release.selectApkUrl(): String? {
    val apks = assets.filter {
        it.contentType == "application/vnd.android.package-archive" &&
            it.state == Release.Asset.State.Uploaded
    }
    Build.SUPPORTED_ABIS.forEach { abi ->
        val token = when {
            abi.contains("arm64", ignoreCase = true) -> "arm64"
            abi.contains("x86_64", ignoreCase = true) -> "x64"
            else -> abi
        }
        apks.firstOrNull {
            it.name.contains(token, ignoreCase = true) || it.name.contains(abi, ignoreCase = true)
        }?.let { return it.downloadUrl.toString() }
    }
    return apks.firstOrNull()?.downloadUrl?.toString()
}

private suspend fun Version.getNewerVersion(
    repoOwner: String = REPO_OWNER,
    repoName: String = REPO_NAME,
    contentType: String = "application/vnd.android.package-archive"
) = GitHub.releases(
    owner = repoOwner,
    repo = repoName
)?.mapCatching { releases ->
    releases
        .sortedByDescending { it.publishedAt }
        .firstOrNull { release ->
            !release.draft &&
                !release.preRelease &&
                release.tag.version > this &&
                release.assets.any {
                    it.contentType == contentType && it.state == Release.Asset.State.Uploaded
                }
        }
}

@Route
@Composable
fun About() = SettingsCategoryScreen(
    title = stringResource(R.string.about),
    description = stringResource(
        R.string.format_version_credits,
        VERSION_NAME
    )
) {
    val (_, typography) = LocalAppearance.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    var hasPermission by remember(isCompositionLaunched()) {
        mutableStateOf(
            !isAtLeastAndroid13 || context.applicationContext.hasPermission(permission)
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { hasPermission = it }
    )

    SettingsGroup(title = stringResource(R.string.social)) {
        SettingsEntry(
            title = stringResource(R.string.github),
            text = stringResource(R.string.view_source),
            onClick = {
                uriHandler.openUri("https://github.com/$REPO_OWNER/$REPO_NAME")
            }
        )
    }

    SettingsGroup(title = stringResource(R.string.main_contributors)) {
        contributors.forEach { contributor ->
            SettingsEntry(
                title = contributor.name,
                text = stringResource(contributor.descriptionId),
                onClick = { uriHandler.openUri(contributor.url) }
            )
        }
    }

    SettingsGroup(title = stringResource(R.string.contact)) {
        SettingsEntry(
            title = stringResource(R.string.report_bug),
            text = stringResource(R.string.report_bug_description),
            onClick = {
                uriHandler.openUri(
                    @Suppress("MaximumLineLength")
                    "https://github.com/$REPO_OWNER/$REPO_NAME/issues/new?assignees=&labels=bug&template=bug_report.yaml"
                )
            }
        )

        SettingsEntry(
            title = stringResource(R.string.request_feature),
            text = stringResource(R.string.redirect_github),
            onClick = {
                uriHandler.openUri(
                    @Suppress("MaximumLineLength")
                    "https://github.com/$REPO_OWNER/$REPO_NAME/issues/new?assignees=&labels=enhancement&template=feature_request.md"
                )
            }
        )
    }

    var newVersionDialogOpened by rememberSaveable { mutableStateOf(false) }

    SettingsGroup(title = stringResource(R.string.version)) {
        SettingsEntry(
            title = stringResource(R.string.check_new_version),
            text = stringResource(R.string.current_version, VERSION_NAME),
            onClick = { newVersionDialogOpened = true }
        )

        EnumValueSelectorSettingsEntry(
            title = stringResource(R.string.version_check),
            selectedValue = DataPreferences.versionCheckPeriod,
            onValueSelect = onSelect@{
                DataPreferences.versionCheckPeriod = it
                if (isAtLeastAndroid13 && it.period != null && !hasPermission) {
                    launcher.launch(permission)
                }

                VersionCheckWorker.upsert(context.applicationContext, it.period)
            },
            valueText = { it.displayName() }
        )
    }

    if (newVersionDialogOpened) {
        DefaultDialog(
            onDismiss = { newVersionDialogOpened = false }
        ) {
            var newerVersion: Result<Release?>? by remember { mutableStateOf(null) }

            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    newerVersion = VERSION_NAME.version
                        .getNewerVersion()
                        ?.onFailure(Throwable::printStackTrace)
                }
            }

            LaunchedEffect(newerVersion) {
                newerVersion?.getOrNull()?.let { release ->
                    val apkUrl = release.selectApkUrl()

                    if (apkUrl != null) {
                        setUpdateState(UpdateState.Available(release, apkUrl))
                        newVersionDialogOpened = false
                    }
                }
            }

            newerVersion?.exceptionOrNull()?.let {
                BasicText(
                    text = stringResource(R.string.error_github),
                    style = typography.xs.semiBold.center,
                    modifier = Modifier.padding(all = 24.dp)
                )
            } ?: if (newerVersion?.getOrNull() == null && newerVersion?.isSuccess == true) {
                BasicText(
                    text = stringResource(R.string.up_to_date),
                    style = typography.xs.semiBold.center
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}
