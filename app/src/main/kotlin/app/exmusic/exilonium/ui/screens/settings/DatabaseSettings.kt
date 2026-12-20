package app.exmusic.exilonium.ui.screens.settings

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.R
import app.exmusic.exilonium.internal
import app.exmusic.exilonium.preferences.DataPreferences
import app.exmusic.exilonium.query
import app.exmusic.exilonium.service.PlayerService
import app.exmusic.exilonium.transaction
import app.exmusic.exilonium.ui.components.themed.SliderDialog
import app.exmusic.exilonium.ui.components.themed.SliderDialogBody
import app.exmusic.exilonium.ui.screens.Route
import app.exmusic.exilonium.utils.AutoBackupWorker
import app.exmusic.exilonium.utils.backupFolderLabel
import app.exmusic.exilonium.utils.intent
import app.exmusic.exilonium.utils.toast
import app.exmusic.exilonium.utils.writeDatabaseBackup
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.system.exitProcess

@SuppressLint("RestrictedApi")
@Route
@Composable
fun DatabaseSettings() = with(DataPreferences) {
    val context = LocalContext.current

    val eventsCount by remember { Database.eventsCount().distinctUntilChanged() }
        .collectAsState(initial = 0)

    val blacklistLength by remember { Database.blacklistLength().distinctUntilChanged() }
        .collectAsState(initial = 0)

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(mimeType = "application/vnd.sqlite3")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        query {
            writeDatabaseBackup(context.applicationContext, uri)
        }
    }

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        val resolver = context.applicationContext.contentResolver
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val persisted = try {
            resolver.takePersistableUriPermission(uri, flags)
            true
        } catch (e: SecurityException) {
            Log.w("DatabaseSettings", "Failed to persist backup folder permission", e)
            false
        }
        if (!persisted) return@rememberLauncherForActivityResult

        val previous = autoBackupFolderUri.takeIf { it.isNotEmpty() }?.toUri()
        if (previous != null && previous != uri) {
            try {
                resolver.releasePersistableUriPermission(previous, flags)
            } catch (e: SecurityException) {
                Log.w("DatabaseSettings", "Failed to release backup folder permission", e)
            }
        }
        autoBackupFolderUri = uri.toString()
        AutoBackupWorker.upsertPeriodic(context.applicationContext, autoBackupPeriod.period)
    }

    val invalidBackupMsg = stringResource(R.string.invalid_backup_file)

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        query {
            val mainHandler = Handler(Looper.getMainLooper())
            val tempFile = File.createTempFile("restore", ".db", context.cacheDir)

            val restored = runCatching {
                context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                } ?: return@runCatching false

                val header = ByteArray(16)
                val isSqlite = FileInputStream(tempFile).use { it.read(header) } == 16 &&
                    header.decodeToString() == "SQLite format 3\u0000"
                if (!isSqlite) return@runCatching false

                Database.checkpoint()
                Database.internal.close()

                val dbPath = requireNotNull(Database.internal.path)
                tempFile.copyTo(File(dbPath), overwrite = true)
                File("$dbPath-wal").delete()
                File("$dbPath-shm").delete()

                true
            }.getOrDefault(false)

            tempFile.delete()

            if (!restored) {
                mainHandler.post { context.toast(invalidBackupMsg) }
                return@query
            }

            with(context) { stopService(intent<PlayerService>()) }

            exitProcess(0)
        }
    }

    SettingsCategoryScreen(title = stringResource(R.string.database)) {
        SettingsGroup(title = stringResource(R.string.cleanup)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.pause_playback_history),
                text = stringResource(R.string.pause_playback_history_description),
                isChecked = pauseHistory,
                onCheckedChange = { pauseHistory = !pauseHistory }
            )

            AnimatedVisibility(visible = pauseHistory) {
                SettingsDescription(
                    text = stringResource(R.string.pause_playback_history_warning),
                    important = true
                )
            }

            AnimatedVisibility(visible = !(pauseHistory && eventsCount == 0)) {
                SettingsEntry(
                    title = stringResource(R.string.reset_quick_picks),
                    text = if (eventsCount > 0) pluralStringResource(
                        R.plurals.format_reset_quick_picks_amount,
                        eventsCount,
                        eventsCount
                    )
                    else stringResource(R.string.quick_picks_empty),
                    onClick = {
                        query {
                            Database.clearEvents()
                            Database.clearRelatedSongs()
                        }
                    },
                    isEnabled = eventsCount > 0
                )
            }

            SwitchSettingsEntry(
                title = stringResource(R.string.pause_playback_time),
                text = stringResource(
                    R.string.format_pause_playback_time_description,
                    topListLength
                ),
                isChecked = pausePlaytime,
                onCheckedChange = { pausePlaytime = !pausePlaytime }
            )

            SettingsEntry(
                title = stringResource(R.string.reset_blacklist),
                text = if (blacklistLength > 0) pluralStringResource(
                    R.plurals.format_reset_blacklist_description,
                    blacklistLength,
                    blacklistLength
                ) else stringResource(R.string.blacklist_empty),
                isEnabled = blacklistLength > 0,
                onClick = {
                    transaction {
                        Database.resetBlacklist()
                    }
                }
            )
        }
        SettingsGroup(
            title = stringResource(R.string.backup),
            description = stringResource(R.string.backup_description)
        ) {
            val errorMsg = stringResource(R.string.no_file_chooser_installed)

            SettingsEntry(
                title = stringResource(R.string.backup),
                text = stringResource(R.string.backup_action_description),
                onClick = {
                    val dateFormat = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault())

                    try {
                        backupLauncher.launch("eXMusic_backup_${dateFormat.format(Date())}.db")
                    } catch (_: ActivityNotFoundException) {
                        context.toast(errorMsg)
                    }
                }
            )

            val openFolderPicker: (Uri?) -> Unit = { initialUri ->
                try {
                    folderLauncher.launch(initialUri)
                } catch (_: ActivityNotFoundException) {
                    context.toast(errorMsg)
                }
            }

            EnumValueSelectorSettingsEntry(
                title = stringResource(R.string.auto_backup),
                selectedValue = autoBackupPeriod,
                onValueSelect = {
                    autoBackupPeriod = it
                    if (it.period != null && autoBackupFolderUri.isEmpty()) {
                        openFolderPicker(null)
                    } else {
                        AutoBackupWorker.upsertPeriodic(context.applicationContext, it.period)
                    }
                },
                valueText = { it.displayName() }
            )

            AnimatedVisibility(
                visible = autoBackupPeriod != DataPreferences.AutoBackupPeriod.Off ||
                    autoBackupFolderUri.isNotEmpty()
            ) {
                val currentFolderUri = remember(autoBackupFolderUri) {
                    autoBackupFolderUri.takeIf { it.isNotEmpty() }?.toUri()
                }
                val folderLabel = remember(currentFolderUri) {
                    currentFolderUri?.let(::backupFolderLabel)
                }
                val lastRun = remember(lastAutoBackupTime) {
                    lastAutoBackupTime.takeIf { it > 0L }?.let {
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(Date(it))
                    }
                }
                val folderText = when {
                    folderLabel == null -> stringResource(R.string.backup_folder_not_selected)
                    lastRun == null -> folderLabel
                    else -> "$folderLabel\n${stringResource(R.string.backup_last_run, lastRun)}"
                }

                Column {
                    SettingsEntry(
                        title = stringResource(R.string.backup_folder),
                        text = folderText,
                        onClick = { openFolderPicker(currentFolderUri) }
                    )

                    var selectingMaxBackups by rememberSaveable { mutableStateOf(false) }

                    SettingsEntry(
                        title = stringResource(R.string.auto_backup_max_count),
                        text = autoBackupMaxCount.toString(),
                        onClick = { selectingMaxBackups = true }
                    )

                    if (selectingMaxBackups) SliderDialog(
                        onDismiss = { selectingMaxBackups = false },
                        title = stringResource(R.string.auto_backup_max_count)
                    ) {
                        SliderDialogBody(
                            provideState = {
                                remember(autoBackupMaxCount) {
                                    mutableFloatStateOf(autoBackupMaxCount.toFloat().coerceIn(5f, 100f))
                                }
                            },
                            onSlideComplete = { autoBackupMaxCount = it.roundToInt() },
                            min = 5f,
                            max = 100f,
                            toDisplay = { it.roundToInt().toString() },
                            steps = 18
                        )
                    }
                }
            }
        }
        SettingsGroup(
            title = stringResource(R.string.restore),
            description = stringResource(R.string.restore_warning),
            important = true
        ) {
            val errorMsg = stringResource(R.string.no_file_chooser_installed)

            SettingsEntry(
                title = stringResource(R.string.restore),
                text = stringResource(R.string.restore_description),
                onClick = {
                    try {
                        restoreLauncher.launch(
                            arrayOf(
                                "application/vnd.sqlite3",
                                "application/x-sqlite3",
                                "application/octet-stream"
                            )
                        )
                    } catch (_: ActivityNotFoundException) {
                        context.toast(errorMsg)
                    }
                }
            )
        }
    }
}
