package com.pendive.photosync

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class SyncResult(val success: Boolean, val title: String, val detail: String)

class SyncViewModel(application: Application) : AndroidViewModel(application) {
    private val context get() = getApplication<Application>()

    var from: LocalDate by mutableStateOf(LocalDate.now())
        private set
    var to: LocalDate by mutableStateOf(LocalDate.now())
        private set
    var includeVideos by mutableStateOf(true)
        private set
    var hasAccess by mutableStateOf(false)
        private set
    /** null while the library is being counted. */
    var matches: List<MediaItem>? by mutableStateOf(null)
        private set
    var drive: DriveInfo? by mutableStateOf(null)
        private set
    var progress: SyncProgress? by mutableStateOf(null)
        private set
    var result: SyncResult? by mutableStateOf(null)
        private set
    var syncing by mutableStateOf(false)
        private set
    var error: String? by mutableStateOf(null)
        private set

    private var countJob: Job? = null
    private var syncJob: Job? = null

    fun refresh() {
        hasAccess = MediaLibrary.hasAccess(context)
        recount()
        viewModelScope.launch { refreshDrive() }
    }

    suspend fun refreshDrive() {
        drive = withContext(Dispatchers.IO) {
            DriveFolder.remembered(context)?.let {
                runCatching { DriveFolder.describe(context, it) }.getOrNull()
            }
        }
    }

    fun chooseFrom(date: LocalDate) {
        from = date
        if (to < date) to = date
        recount()
    }

    fun chooseTo(date: LocalDate) {
        to = date
        if (from > date) from = date
        recount()
    }

    fun choosePreset(preset: Preset) {
        val (first, last) = preset.range(LocalDate.now())
        from = first
        to = last
        recount()
    }

    fun chooseVideos(include: Boolean) {
        includeVideos = include
        recount()
    }

    fun chooseDrive(uri: Uri) {
        try {
            DriveFolder.remember(context, uri)
            error = null
        } catch (failure: Exception) {
            error = "Could not use that folder: ${failure.message}"
        }
        viewModelScope.launch { refreshDrive() }
    }

    private suspend fun find(): List<MediaItem> {
        val span = DaySpan.of(from, to)
        val videos = includeVideos
        return withContext(Dispatchers.IO) { MediaLibrary.query(context, span, videos) }
    }

    private fun recount() {
        countJob?.cancel()
        matches = null
        if (!hasAccess) return
        countJob = viewModelScope.launch {
            matches = try {
                find()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = "Could not read your photos: ${failure.message}"
                emptyList()
            }
        }
    }

    fun start() {
        val target = drive ?: return
        if (syncing) return
        syncing = true
        progress = null
        result = null
        error = null

        syncJob = viewModelScope.launch {
            try {
                SyncEngine.run(context, find(), target.treeUri) { progress = it }
                result = summary()
            } catch (cancelled: CancellationException) {
                result = SyncResult(false, "Stopped", "Sync again to copy the rest.")
                throw cancelled
            } catch (failure: Exception) {
                result = SyncResult(false, "Sync interrupted", failure.message ?: "Something went wrong.")
            } finally {
                syncing = false
                viewModelScope.launch { refreshDrive() }
            }
        }
    }

    private fun summary(): SyncResult {
        val done = progress ?: return SyncResult(true, "Sync complete", "")
        val counts = "${done.copied} copied (${formatBytes(done.bytesCopied)}), " +
            "${done.skipped} already on the drive"
        return if (done.failures.isEmpty()) {
            SyncResult(true, "Sync complete", counts)
        } else {
            SyncResult(false, "${done.failures.size} file(s) failed", counts)
        }
    }

    fun stop() {
        syncJob?.cancel()
    }

    fun dismissResult() {
        result = null
        progress = null
        recount()
    }
}
