package com.pendive.photosync

import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Whole-day range: both the first and the last day are included. */
data class DaySpan(val startMillis: Long, val endMillis: Long) {
    companion object {
        fun of(from: LocalDate, to: LocalDate, zone: ZoneId = ZoneId.systemDefault()): DaySpan {
            val first = minOf(from, to)
            val last = maxOf(from, to)
            return DaySpan(
                startMillis = first.atStartOfDay(zone).toInstant().toEpochMilli(),
                // Exclusive: midnight after the last day.
                endMillis = last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            )
        }
    }
}

enum class Preset(val label: String) {
    TODAY("Today"),
    LAST_7_DAYS("Last 7 days"),
    THIS_MONTH("This month"),
    LAST_MONTH("Last month");

    fun range(today: LocalDate): Pair<LocalDate, LocalDate> = when (this) {
        TODAY -> today to today
        LAST_7_DAYS -> today.minusDays(6) to today
        THIS_MONTH -> today.withDayOfMonth(1) to today
        LAST_MONTH -> {
            val lastDay = today.withDayOfMonth(1).minusDays(1)
            lastDay.withDayOfMonth(1) to lastDay
        }
    }
}

object FileNaming {
    /**
     * When an item was taken. Android's library often leaves this empty, so the
     * date stored inside the photo comes next, and the time the file was last
     * changed is the last resort (screenshots, chat images).
     */
    fun effectiveMillis(takenMillis: Long, embeddedMillis: Long?, modifiedSeconds: Long): Long = when {
        takenMillis > 0 -> takenMillis
        embeddedMillis != null -> embeddedMillis
        else -> modifiedSeconds * 1000
    }

    /** Reads the camera's "2026:03:05 14:30:00" format, which is local time. */
    fun parseExifDate(text: String?, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (text == null) return null
        return runCatching {
            LocalDateTime.parse(text.trim(), exifFormat).atZone(zone).toInstant().toEpochMilli()
        }.getOrNull()?.takeIf { it > 0 }
    }

    private val exifFormat = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    /** Folder name such as "2026-12-19". */
    fun dayFolder(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()

    fun shortId(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray())
            .take(5)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    /**
     * Name on the drive. Different "IMG_0001" photos get different names, and the
     * same photo always gets the same one, so a second sync can skip it.
     */
    fun fileName(displayName: String, sizeBytes: Long, millis: Long): String {
        val dot = displayName.lastIndexOf('.')
        val base = if (dot > 0) displayName.substring(0, dot) else displayName
        val extension = if (dot > 0) displayName.substring(dot) else ""
        val id = shortId("$displayName|$sizeBytes|$millis")
        return "${sanitize(base).take(80)}_$id${sanitize(extension)}"
    }

    /** Replaces characters that FAT and exFAT drives do not allow. */
    fun sanitize(name: String): String =
        name.map { if (it in "\\/:*?\"<>|" || it.code < 32) '-' else it }.joinToString("")
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes.toDouble() / (1L shl 30))
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes.toDouble() / (1L shl 20))
    else -> "${(bytes + 1023) / 1024} KB"
}
