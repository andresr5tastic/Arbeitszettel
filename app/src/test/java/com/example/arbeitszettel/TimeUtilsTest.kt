package com.example.arbeitszettel

import com.example.arbeitszettel.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TimeUtilsTest {

    @Test
    fun testParseTimeValid() {
        assertEquals(8 * 60, TimeUtils.parseTime("8"))
        assertEquals(8 * 60 + 30, TimeUtils.parseTime("8:30"))
        assertEquals(8 * 60 + 30, TimeUtils.parseTime("08.30"))
        assertEquals(8 * 60 + 30, TimeUtils.parseTime("8,30"))
        assertEquals(8 * 60 + 30, TimeUtils.parseTime("0830"))
        assertEquals(24 * 60, TimeUtils.parseTime("24:00"))
        assertNull(TimeUtils.parseTime(""))
        assertNull(TimeUtils.parseTime("   "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun testParseTimeInvalidBounds() {
        TimeUtils.parseTime("25:00")
    }

    @Test(expected = IllegalArgumentException::class)
    fun testParseTimeInvalidFormat() {
        TimeUtils.parseTime("abc")
    }

    @Test
    fun testFormatTime() {
        assertEquals("08:00", TimeUtils.formatTime("8"))
        assertEquals("08:30", TimeUtils.formatTime("8.30"))
        assertEquals("14:15", TimeUtils.formatTime("14:15"))
        assertEquals("", TimeUtils.formatTime(""))
        assertEquals("invalid", TimeUtils.formatTime("invalid"))
    }

    @Test
    fun testPairStatus() {
        // Empty pair
        val (m1, ok1) = TimeUtils.pairStatus("", "")
        assertEquals(0, m1)
        assertTrue(ok1)

        // Valid pair 8:00 to 12:30 (4.5 hours = 270 mins)
        val (m2, ok2) = TimeUtils.pairStatus("08:00", "12:30")
        assertEquals(270, m2)
        assertTrue(ok2)

        // Invalid: start > end
        val (_, ok3) = TimeUtils.pairStatus("12:00", "08:00")
        assertFalse(ok3)

        // Invalid: incomplete pair
        val (_, ok4) = TimeUtils.pairStatus("08:00", "")
        assertFalse(ok4)
    }

    @Test
    fun testMondayOf() {
        // 2025-01-08 is Wednesday -> Monday is 2025-01-06
        val wed = LocalDate.of(2025, 1, 8)
        val mon = TimeUtils.mondayOf(wed)
        assertEquals(LocalDate.of(2025, 1, 6), mon)
    }

    @Test
    fun testFmtHours() {
        assertEquals("12,50", TimeUtils.fmtHours(12.5))
        assertEquals("0,00", TimeUtils.fmtHours(0.0))
    }

    @Test
    fun testToCamelCase() {
        assertEquals("MaxMustermann", TimeUtils.toCamelCase("Max Mustermann"))
        assertEquals("JohnDoe", TimeUtils.toCamelCase("john doe"))
        assertEquals("MariaAnna", TimeUtils.toCamelCase("maria-anna"))
        assertEquals("Name", TimeUtils.toCamelCase(""))
    }

    @Test
    fun testGenerateExportFileName() {
        val start = LocalDate.of(2025, 1, 6)
        val xlsxName = TimeUtils.generateExportFileName("Max Mustermann", start, "xlsx")
        assertEquals("AZ_MaxMustermann_2025-01-06_2025-02-02.xlsx", xlsxName)

        val pdfName = TimeUtils.generateExportFileName("Max Mustermann", start, "pdf")
        assertEquals("AZ_MaxMustermann_2025-01-06_2025-02-02.pdf", pdfName)
    }
}
