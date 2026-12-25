package com.pendive.photosync

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val millis: Long,
    val isVideo: Boolean
)

object MediaLibrary {
    /** Permissions to ask for. Only the first one is required. */
    val permissions: Array<String> =
        if (Build.VERSION.SDK_INT >= 29) {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.ACCESS_MEDIA_LOCATION)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun hasAccess(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED

    /** Photos (and optionally videos) taken within the span, oldest first. */
    fun query(context: Context, span: DaySpan, includeVideos: Boolean): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        items += queryCollection(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, span, false)
        if (includeVideos) {
            items += queryCollection(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, span, true)
        }
        return items.sortedBy { it.millis }
    }

    @Suppress("DEPRECATION") // DATA is only used to recognise our own copies.
    private fun queryCollection(
        context: Context,
        collection: Uri,
        span: DaySpan,
        isVideo: Boolean
    ): List<MediaItem> {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            "datetaken",
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.DATA
        )
        // Rows without a capture time are all fetched; their date is worked out below.
        val selection = "(datetaken >= ? AND datetaken < ?) OR datetaken IS NULL OR datetaken <= 0"
        val args = arrayOf(span.startMillis.toString(), span.endMillis.toString())

        val items = mutableListOf<MediaItem>()
        context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                // Copies on an SD card show up in the library; do not copy them again.
                val path = cursor.getString(5).orEmpty()
                if (path.contains("/${SyncEngine.ROOT_FOLDER}/")) continue

                val id = cursor.getLong(0)
                val uri = ContentUris.withAppendedId(collection, id)
                val taken = cursor.getLong(3)
                val modified = cursor.getLong(4)
                val embedded =
                    if (taken <= 0 && !isVideo) embeddedDate(context, uri, modified) else null
                val millis = FileNaming.effectiveMillis(taken, embedded, modified)
                if (millis < span.startMillis || millis >= span.endMillis) continue

                items += MediaItem(
                    id = id,
                    uri = uri,
                    name = cursor.getString(1) ?: if (isVideo) "video_$id.mp4" else "photo_$id.jpg",
                    sizeBytes = cursor.getLong(2),
                    millis = millis,
                    isVideo = isVideo
                )
            }
        }
        return items
    }

    // Reading a photo's own date means opening it, so remember the answer.
    private val embeddedDates = ConcurrentHashMap<String, Long>()

    private fun embeddedDate(context: Context, uri: Uri, modified: Long): Long? {
        val cached = embeddedDates.getOrPut("$uri:$modified") {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    FileNaming.parseExifDate(
                        ExifInterface(it).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    )
                }
            }.getOrNull() ?: NO_DATE
        }
        return cached.takeIf { it != NO_DATE }
    }

    private const val NO_DATE = -1L

    /** Opens the untouched file, including location data when allowed. */
    fun open(context: Context, item: MediaItem): InputStream {
        var uri = item.uri
        if (Build.VERSION.SDK_INT >= 29 &&
            context.checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            uri = MediaStore.setRequireOriginal(uri)
        }
        return context.contentResolver.openInputStream(uri) ?: error("The file could not be opened")
    }

    private val thumbnails = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun cachedThumbnail(item: MediaItem): Bitmap? = thumbnails.get(item.uri.toString())

    @Suppress("DEPRECATION") // The older calls are needed below Android 10.
    fun loadThumbnail(context: Context, item: MediaItem): Bitmap? {
        cachedThumbnail(item)?.let { return it }
        val resolver = context.contentResolver
        val bitmap = runCatching {
            when {
                Build.VERSION.SDK_INT >= 29 -> resolver.loadThumbnail(item.uri, Size(256, 256), null)
                item.isVideo -> MediaStore.Video.Thumbnails.getThumbnail(
                    resolver, item.id, MediaStore.Video.Thumbnails.MINI_KIND, null
                )
                else -> MediaStore.Images.Thumbnails.getThumbnail(
                    resolver, item.id, MediaStore.Images.Thumbnails.MINI_KIND, null
                )
            }
        }.getOrNull()
        if (bitmap != null) thumbnails.put(item.uri.toString(), bitmap)
        return bitmap
    }
}
