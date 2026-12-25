package com.pendive.photosync

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class SyncProgress(
    val total: Int,
    val done: Int = 0,
    val copied: Int = 0,
    val skipped: Int = 0,
    val bytesCopied: Long = 0,
    val current: MediaItem? = null,
    val failures: List<String> = emptyList()
)

class SyncException(message: String) : Exception(message)

object SyncEngine {
    const val ROOT_FOLDER = "PhotoSync"

    /**
     * Copies every item into PhotoSync/yyyy-MM-dd/ on the drive. Files already
     * there are left alone, and nothing is ever removed from the phone.
     */
    suspend fun run(
        context: Context,
        items: List<MediaItem>,
        treeUri: Uri,
        onProgress: (SyncProgress) -> Unit
    ) {
        val drive = DriveFolder(context.contentResolver, treeUri)
        var progress = SyncProgress(total = items.size)
        onProgress(progress)

        val unreachable = "The pendrive is not reachable. Plug it in and choose the folder again."
        val root = withContext(Dispatchers.IO) {
            if (!drive.isReachable()) throw SyncException(unreachable)
            drive.findOrCreateFolder(drive.rootId, ROOT_FOLDER)
        }
        // Day folder name -> (folder ID, what is in it).
        val folders = mutableMapOf<String, Pair<String, MutableMap<String, DriveFolder.Entry>>>()

        for (item in items) {
            currentCoroutineContext().ensureActive()
            progress = progress.copy(current = item)
            onProgress(progress)

            progress = withContext(Dispatchers.IO) {
                if (!drive.isReachable()) throw SyncException(unreachable)
                val day = FileNaming.dayFolder(item.millis)
                val name = FileNaming.fileName(item.name, item.sizeBytes, item.millis)
                try {
                    val (folderId, existing) = folders.getOrPut(day) {
                        val id = drive.findOrCreateFolder(root, day)
                        id to drive.children(id)
                    }
                    if (name.lowercase() in existing) {
                        progress.copy(done = progress.done + 1, skipped = progress.skipped + 1)
                    } else {
                        existing["$name.partial".lowercase()]?.let { drive.delete(it.id) }
                        val written = MediaLibrary.open(context, item).use { input ->
                            drive.write(folderId, name, input, coroutineContext)
                        }
                        existing[name.lowercase()] = DriveFolder.Entry("", false)
                        progress.copy(
                            done = progress.done + 1,
                            copied = progress.copied + 1,
                            bytesCopied = progress.bytesCopied + written
                        )
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    if (DriveFolder.isOutOfSpace(error)) {
                        throw SyncException(
                            "The pendrive is full. Free some space and sync again; finished files are skipped."
                        )
                    }
                    progress.copy(
                        done = progress.done + 1,
                        failures = progress.failures + "${item.name}: ${error.message}"
                    )
                }
            }
            onProgress(progress)
        }
    }
}
