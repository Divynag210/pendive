package com.pendive.photosync

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.system.ErrnoException
import android.system.OsConstants
import kotlinx.coroutines.ensureActive
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import kotlin.coroutines.CoroutineContext

data class DriveInfo(
    val treeUri: Uri,
    val label: String,
    val folder: String,
    val freeBytes: Long?,
    val totalBytes: Long?
)

/** A folder the user picked, reached through Android's document picker. */
class DriveFolder(private val resolver: ContentResolver, private val treeUri: Uri) {
    data class Entry(val id: String, val isDirectory: Boolean)

    val rootId: String = DocumentsContract.getTreeDocumentId(treeUri)

    private fun uriOf(id: String) = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)

    fun isReachable(): Boolean = runCatching {
        resolver.query(uriOf(rootId), arrayOf(Document.COLUMN_DOCUMENT_ID), null, null, null)
            ?.use { it.moveToFirst() } ?: false
    }.getOrDefault(false)

    /** Files and folders inside a folder, keyed by lower-case name. */
    fun children(folderId: String): MutableMap<String, Entry> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderId)
        val columns = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE
        )
        val result = mutableMapOf<String, Entry>()
        val cursor = resolver.query(uri, columns, null, null, null)
            ?: throw IOException("The folder on the drive could not be read")
        cursor.use {
            while (it.moveToNext()) {
                val name = it.getString(1) ?: continue
                result[name.lowercase()] =
                    Entry(it.getString(0), it.getString(2) == Document.MIME_TYPE_DIR)
            }
        }
        return result
    }

    fun findOrCreateFolder(parentId: String, name: String): String {
        children(parentId)[name.lowercase()]?.let { if (it.isDirectory) return it.id }
        val created = DocumentsContract.createDocument(
            resolver, uriOf(parentId), Document.MIME_TYPE_DIR, name
        ) ?: throw IOException("Could not create the folder $name")
        return DocumentsContract.getDocumentId(created)
    }

    fun delete(id: String) {
        runCatching { DocumentsContract.deleteDocument(resolver, uriOf(id)) }
    }

    /**
     * Writes under a temporary name and renames at the end, so a pulled drive or
     * a crash never leaves a half-written file that looks finished.
     * Returns the number of bytes written.
     */
    fun write(folderId: String, name: String, input: InputStream, context: CoroutineContext): Long {
        var partial = DocumentsContract.createDocument(
            resolver, uriOf(folderId), "application/octet-stream", "$name.partial"
        ) ?: throw IOException("Could not create $name")
        try {
            var written = 0L
            val descriptor = resolver.openFileDescriptor(partial, "w")
                ?: throw IOException("Could not write $name")
            descriptor.use {
                FileOutputStream(it.fileDescriptor).use { output ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        context.ensureActive() // lets Stop work during a long video
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        written += count
                    }
                    output.flush()
                    runCatching { it.fileDescriptor.sync() } // push it onto the drive
                }
            }
            partial = DocumentsContract.renameDocument(resolver, partial, name)
                ?: throw IOException("Could not finish $name")
            return written
        } catch (error: Throwable) {
            runCatching { DocumentsContract.deleteDocument(resolver, partial) }
            throw error
        }
    }

    companion object {
        private const val PREFS = "drive"
        private const val KEY = "tree"
        private const val FLAGS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        fun remember(context: Context, uri: Uri) {
            context.contentResolver.takePersistableUriPermission(uri, FLAGS)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, uri.toString()).apply()
        }

        /** Gives back access to the chosen folder and forgets it. Files stay. */
        fun forget(context: Context) {
            context.contentResolver.persistedUriPermissions.forEach {
                runCatching { context.contentResolver.releasePersistableUriPermission(it.uri, FLAGS) }
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        }

        /** The remembered folder, or null when none was picked or access was lost. */
        fun remembered(context: Context): Uri? {
            val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, null) ?: return null
            return context.contentResolver.persistedUriPermissions
                .firstOrNull { it.uri.toString() == saved && it.isWritePermission }?.uri
        }

        /** Name and free space, or null when the drive is not plugged in. */
        fun describe(context: Context, uri: Uri): DriveInfo? {
            val drive = DriveFolder(context.contentResolver, uri)
            if (!drive.isReachable()) return null

            val volumeId = drive.rootId.substringBefore(':')
            val path = drive.rootId.substringAfter(':', "")
            val storage = context.getSystemService(StorageManager::class.java)
            val volume = storage.storageVolumes.firstOrNull {
                if (volumeId == "primary") it.isPrimary else it.uuid == volumeId
            }
            // Free space is a bonus: some phones do not let apps read it.
            val stats = if (volumeId == "primary") {
                context.getExternalFilesDir(null)?.let { runCatching { StatFs(it.path) }.getOrNull() }
            } else {
                runCatching { StatFs("/storage/$volumeId") }.getOrNull()
            }
            return DriveInfo(
                treeUri = uri,
                label = volume?.getDescription(context) ?: "Storage",
                folder = path.ifEmpty { "Top folder" },
                freeBytes = stats?.availableBytes,
                totalBytes = stats?.totalBytes
            )
        }

        fun isOutOfSpace(error: Throwable): Boolean {
            var cause: Throwable? = error
            while (cause != null) {
                if (cause is ErrnoException && cause.errno == OsConstants.ENOSPC) return true
                if (cause.message?.contains("ENOSPC") == true) return true
                cause = cause.cause
            }
            return false
        }
    }
}
