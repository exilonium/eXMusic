package app.exmusic.exilonium.utils

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.net.toUri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.exmusic.exilonium.Database
import app.exmusic.exilonium.internal
import app.exmusic.exilonium.preferences.DataPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.toJavaDuration

private const val TAG = "AutoBackup"
private const val AUTO_BACKUP_PREFIX = "eXMusic_auto_backup_"
private const val BACKUP_MIME_TYPE = "application/vnd.sqlite3"

fun writeDatabaseBackup(context: Context, uri: Uri): Boolean {
    val dbPath = Database.internal.path ?: return false
    Database.checkpoint()
    val output = context.contentResolver.openOutputStream(uri) ?: return false
    output.use { out ->
        FileInputStream(dbPath).use { input -> input.copyTo(out) }
    }
    return true
}

fun backupFolderLabel(uri: Uri): String = runCatching {
    DocumentsContract.getTreeDocumentId(uri).substringAfter(':').ifBlank { uri.toString() }
}.getOrDefault(uri.toString())

class AutoBackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = DataPreferences.autoBackupFolderUri
        if (uriString.isEmpty()) return@withContext Result.success()

        val treeUri = uriString.toUri()
        val timestamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date())
        val fileName = "$AUTO_BACKUP_PREFIX$timestamp.db"
        val resolver = applicationContext.contentResolver

        var createdUri: Uri? = null
        runCatching {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val fileUri = DocumentsContract.createDocument(
                resolver,
                parentUri,
                BACKUP_MIME_TYPE,
                fileName
            ) ?: return@withContext Result.retry()
            createdUri = fileUri

            if (!writeDatabaseBackup(applicationContext, fileUri)) {
                deleteDocument(resolver, fileUri)
                return@withContext Result.retry()
            }

            DataPreferences.lastAutoBackupTime = System.currentTimeMillis()
            runCatching { pruneOldBackups(applicationContext, treeUri, treeDocId) }
                .onFailure { Log.w(TAG, "Failed to prune old backups", it) }

            Result.success()
        }.getOrElse { error ->
            if (error is SecurityException) {
                Log.w(TAG, "Backup folder permission revoked", error)
                Result.failure()
            } else {
                createdUri?.let { deleteDocument(resolver, it) }
                Log.w(TAG, "Automatic backup failed", error)
                Result.retry()
            }
        }
    }

    private fun deleteDocument(resolver: ContentResolver, uri: Uri) {
        try {
            DocumentsContract.deleteDocument(resolver, uri)
        } catch (e: FileNotFoundException) {
            Log.w(TAG, "Backup already deleted", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Failed to delete backup", e)
        }
    }

    private fun pruneOldBackups(context: Context, treeUri: Uri, treeDocId: String) {
        val resolver = context.contentResolver
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val backups = mutableListOf<Triple<String, String, Long>>()
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0)
                val name = cursor.getString(1)
                if (docId != null && name != null && name.startsWith(AUTO_BACKUP_PREFIX)) {
                    backups += Triple(docId, name, cursor.getLong(2))
                }
            }
        }
        backups
            .sortedWith(compareByDescending<Triple<String, String, Long>> { it.third }.thenByDescending { it.second })
            .drop(DataPreferences.autoBackupMaxCount.coerceAtLeast(1))
            .forEach { (docId, _, _) ->
                deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(treeUri, docId))
            }
    }

    companion object {
        private const val WORK_TAG = "auto_backup_periodic"

        fun upsertPeriodic(
            context: Context,
            period: Duration?,
            replace: Boolean = true
        ) = runCatching {
            val workManager = WorkManager.getInstance(context)
            if (period == null || DataPreferences.autoBackupFolderUri.isEmpty()) {
                workManager.cancelUniqueWork(WORK_TAG)
                return@runCatching
            }

            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(period.toJavaDuration())
                .addTag(WORK_TAG)
                .setConstraints(Constraints(requiresStorageNotLow = true))
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_TAG,
                if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            Unit
        }.onFailure { Log.w(TAG, "Failed to schedule periodic backup", it) }
    }
}
