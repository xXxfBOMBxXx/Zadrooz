package ir.zadrooz.app

import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ShahanshahiCalendarTest {

    @Test
    fun `shahanshahi offset maps 1405 SH to 2585 and matches 2026-12-01`() {
        assertEquals(2585, ShahanshahiCalendar.toShahanshahiYear(1405))
        assertEquals(1405, ShahanshahiCalendar.toSolarHijriYear(2585))

        val dec1 = LocalDate.of(2026, 12, 1)
        val shah = ShahanshahiCalendar.fromGregorian(dec1)
        assertEquals(ShahanshahiDate(2585, 9, 10), shah)
        assertEquals(dec1, ShahanshahiCalendar.toGregorian(shah))
    }

    @Test
    fun `iranian leap year 2583 (1403 SH) has 30 Esfand and shifts Nowruz 2584 to March 21`() {
        assertTrue(ShahanshahiCalendar.isShahanshahiLeapYear(2583))
        assertFalse(ShahanshahiCalendar.isShahanshahiLeapYear(2584))
        assertFalse(ShahanshahiCalendar.isShahanshahiLeapYear(2585))
        assertTrue(ShahanshahiCalendar.isShahanshahiLeapYear(2588))

        assertEquals(30, ShahanshahiCalendar.daysInShahanshahiMonth(2583, 12))
        assertEquals(29, ShahanshahiCalendar.daysInShahanshahiMonth(2584, 12))

        assertEquals(LocalDate.of(2025, 3, 20), ShahanshahiCalendar.toGregorian(ShahanshahiDate(2583, 12, 30)))
        assertEquals(LocalDate.of(2025, 3, 21), ShahanshahiCalendar.toGregorian(ShahanshahiDate(2584, 1, 1)))
        assertEquals(LocalDate.of(2026, 3, 21), ShahanshahiCalendar.toGregorian(ShahanshahiDate(2585, 1, 1)))
    }

    @Test
    fun `23 Esfand shifts accurately between 13 March and 14 March across leap years`() {
        val expected = mapOf(
            2582 to LocalDate.of(2024, 3, 13),
            2583 to LocalDate.of(2025, 3, 13),
            2584 to LocalDate.of(2026, 3, 14),
            2585 to LocalDate.of(2027, 3, 14),
            2586 to LocalDate.of(2028, 3, 13),
            2587 to LocalDate.of(2029, 3, 13),
            2588 to LocalDate.of(2030, 3, 13),
            2589 to LocalDate.of(2031, 3, 14)
        )

        for ((shYear, expectedGreg) in expected) {
            val shDate = ShahanshahiDate(shYear, 12, 23)
            val converted = ShahanshahiCalendar.toGregorian(shDate)
            assertEquals("Failed for Shahanshahi year $shYear", expectedGreg, converted)
            assertEquals("Round-trip failed for $expectedGreg", shDate, ShahanshahiCalendar.fromGregorian(expectedGreg))
        }
    }

    @Test
    fun `exhaustive round-trip conversion holds for every day between 1950 and 2060`() {
        var cursor = LocalDate.of(1950, 1, 1)
        val end = LocalDate.of(2060, 12, 31)
        while (!cursor.isAfter(end)) {
            val sh = ShahanshahiCalendar.fromGregorian(cursor)
            assertTrue("Invalid Shahanshahi date $sh for $cursor", ShahanshahiCalendar.isValidShahanshahiDate(sh.year, sh.month, sh.day))
            assertEquals("Round-trip mismatch on $cursor", cursor, ShahanshahiCalendar.toGregorian(sh))
            cursor = cursor.plusDays(1)
        }
    }

    @Test
    fun `persian formatter supports both shahanshahi 2585 and solar hijri 1405`() {
        val date = ShahanshahiDate(2585, 12, 23)
        assertEquals("۲۳ اسفند ۲۵۸۵", PersianFormat.formatShahanshahi(date, calendarSystem = CalendarYearSystem.SHAHANSHAHI))
        assertEquals("۲۳ اسفند ۱۴۰۵", PersianFormat.formatShahanshahi(date, calendarSystem = CalendarYearSystem.SOLAR_HIJRI))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromGregorian rejects date outside supported range`() {
        ShahanshahiCalendar.fromGregorian(LocalDate.of(400, 1, 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `month name rejects invalid month index`() {
        PersianFormat.shahanshahiMonthName(13)
    }
}
