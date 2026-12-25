package com.pendive.photosync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class SyncRulesTest {
    private val utc = ZoneOffset.UTC
    private fun day(month: Int, day: Int) = LocalDate.of(2026, month, day)
    private val dayMillis = 24 * 60 * 60 * 1000L

    @Test
    fun singleDayCoversTheWholeDay() {
        val span = DaySpan.of(day(3, 5), day(3, 5), utc)
        assertEquals(day(3, 5).toEpochDay() * dayMillis, span.startMillis)
        assertEquals(dayMillis, span.endMillis - span.startMillis)
    }

    @Test
    fun reversedDatesAreSwapped() {
        assertEquals(DaySpan.of(day(3, 2), day(3, 9), utc), DaySpan.of(day(3, 9), day(3, 2), utc))
    }

    @Test
    fun presets() {
        assertEquals(day(3, 4) to day(3, 10), Preset.LAST_7_DAYS.range(day(3, 10)))
        assertEquals(day(3, 1) to day(3, 10), Preset.THIS_MONTH.range(day(3, 10)))
        assertEquals(day(2, 1) to day(2, 28), Preset.LAST_MONTH.range(day(3, 31)))
    }

    @Test
    fun missingCaptureTimeFallsBackToThePhotoThenTheFile() {
        assertEquals(5000L, FileNaming.effectiveMillis(5000L, 7000L, 9L))
        assertEquals(7000L, FileNaming.effectiveMillis(0L, 7000L, 9L))
        assertEquals(9000L, FileNaming.effectiveMillis(0L, null, 9L))
    }

    @Test
    fun exifDates() {
        assertEquals(DaySpan.of(day(3, 5), day(3, 5), utc).startMillis + 3_600_000L,
            FileNaming.parseExifDate("2026:03:05 01:00:00", utc))
        assertEquals(null, FileNaming.parseExifDate("0000:00:00 00:00:00", utc))
        assertEquals(null, FileNaming.parseExifDate(null, utc))
    }

    @Test
    fun dayFolder() {
        assertEquals("2026-03-05", FileNaming.dayFolder(DaySpan.of(day(3, 5), day(3, 5), utc).endMillis - 1, utc))
    }

    @Test
    fun namesAreStableAndDistinct() {
        assertEquals("ba7816bf8f", FileNaming.shortId("abc"))
        val first = FileNaming.fileName("IMG_1.jpg", 10, 20)
        assertEquals(first, FileNaming.fileName("IMG_1.jpg", 10, 20))
        assertNotEquals(first, FileNaming.fileName("IMG_1.jpg", 11, 20))
        assertEquals("IMG_1_${FileNaming.shortId("IMG_1.jpg|10|20")}.jpg", first)
    }

    @Test
    fun sanitizeRemovesCharactersDrivesReject() {
        assertEquals("a-b-c-d", FileNaming.sanitize("a/b:c?d"))
    }
}
