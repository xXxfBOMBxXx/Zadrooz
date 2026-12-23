package ir.zadrooz.app

import ir.zadrooz.app.calendar.BirthdayCalculator
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.SameDayMatchKind
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import ir.zadrooz.app.data.BirthdayJsonCodec
import ir.zadrooz.app.data.BirthdayRepository
import ir.zadrooz.app.data.SampleBirthdays
import ir.zadrooz.app.data.ThemeMode
import ir.zadrooz.app.data.ZadroozStoragePayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

class BirthdayCalculatorTest {

    @Test
    fun `detects 1 day leap shift in 2585 and same-day alignment in 2586 for 23 Esfand`() {
        val sara = BirthdayPerson(
            id = "sara",
            name = "سارا",
            birthGregorian = LocalDate.of(2000, 3, 13), // 23 Esfand 2558
            preferredCalendar = BirthdayCalendarBasis.SHAHANSHAHI
        )

        val summary2585 = BirthdayCalculator.summarize(sara, today = LocalDate.of(2026, 12, 1))
        assertEquals(ShahanshahiDate(2585, 12, 23), summary2585.nextShahanshahiDate)
        assertEquals(LocalDate.of(2027, 3, 14), summary2585.nextShahanshahiAsGregorian)
        assertEquals(LocalDate.of(2027, 3, 13), summary2585.nextGregorianDate)
        assertEquals(1L, summary2585.leapShiftDays)
        assertFalse(summary2585.isSameDayThisCycle)

        val summary2586 = BirthdayCalculator.summarize(sara, today = LocalDate.of(2027, 12, 1))
        assertEquals(ShahanshahiDate(2586, 12, 23), summary2586.nextShahanshahiDate)
        assertEquals(LocalDate.of(2028, 3, 13), summary2586.nextShahanshahiAsGregorian)
        assertEquals(LocalDate.of(2028, 3, 13), summary2586.nextGregorianDate)
        assertEquals(0L, summary2586.leapShiftDays)
        assertTrue(summary2586.isSameDayThisCycle)
    }

    @Test
    fun `multi-year shift forecast shows exact 13 vs 14 March transitions`() {
        val forecast = BirthdayCalculator.forecastMultiYearShifts(
            birthGregorian = LocalDate.of(2000, 3, 13),
            startShahanshahiYear = 2583,
            yearsCount = 6
        )
        assertEquals(6, forecast.size)
        assertEquals(LocalDate.of(2025, 3, 13), forecast[0].solarFallsOnGregorian)
        assertEquals(0L, forecast[0].shiftDays)
        assertEquals(LocalDate.of(2026, 3, 14), forecast[1].solarFallsOnGregorian)
        assertEquals(1L, forecast[1].shiftDays)
        assertEquals(LocalDate.of(2027, 3, 14), forecast[2].solarFallsOnGregorian)
        assertEquals(1L, forecast[2].shiftDays)
        assertEquals(LocalDate.of(2028, 3, 13), forecast[3].solarFallsOnGregorian)
        assertEquals(0L, forecast[3].shiftDays)
    }

    @Test
    fun `same-day matcher returns ALL applicable match kinds`() {
        val today = LocalDate.of(2026, 12, 1)
        val personSolar23Esfand = BirthdayPerson(
            id = "a",
            name = "آوا",
            birthGregorian = LocalDate.of(2000, 3, 13), // 23 Esfand 2558 -> next in 2585 is 2027-03-14
            preferredCalendar = BirthdayCalendarBasis.SHAHANSHAHI
        )
        val personGreg14March = BirthdayPerson(
            id = "b",
            name = "برنا",
            birthGregorian = LocalDate.of(2006, 3, 14), // also 23 Esfand 2564, tracks Gregorian 14 March -> 2027-03-14
            preferredCalendar = BirthdayCalendarBasis.GREGORIAN
        )
        val twinOfAva = BirthdayPerson(
            id = "c",
            name = "پویا",
            birthGregorian = LocalDate.of(2000, 3, 13),
            preferredCalendar = BirthdayCalendarBasis.SHAHANSHAHI
        )

        val summaries = listOf(personSolar23Esfand, personGreg14March, twinOfAva)
            .map { BirthdayCalculator.summarize(it, today) }

        val matches = BirthdayCalculator.findSameDayMatches(summaries)
        assertTrue(matches.any { it.kind == SameDayMatchKind.EXACT_BIRTH_DATE && it.personA.id == "a" && it.personB.id == "c" })
        assertTrue(matches.any { it.kind == SameDayMatchKind.SAME_UPCOMING_DAY && it.personA.id == "a" && it.personB.id == "c" })
        assertTrue(matches.any { it.kind == SameDayMatchKind.SAME_UPCOMING_DAY && it.personA.id == "a" && it.personB.id == "b" })
        assertTrue(matches.any { it.kind == SameDayMatchKind.SAME_SHAHANSHAHI_DAY && it.personA.id == "a" && it.personB.id == "b" })
    }

    @Test
    fun `leap-day birthday 30 Esfand with AFTER_DAY does not inflate turning age by 1`() {
        val esfand30Birth = ShahanshahiCalendar.toGregorian(ShahanshahiDate(2583, 12, 30))
        val pBefore = BirthdayPerson(
            id = "e1",
            name = "یلدا",
            birthGregorian = esfand30Birth,
            leapDayPolicy = LeapDayPolicy.BEFORE_DAY
        )
        val pAfter = pBefore.copy(id = "e2", leapDayPolicy = LeapDayPolicy.AFTER_DAY)

        val sBefore = BirthdayCalculator.summarize(pBefore, today = LocalDate.of(2026, 12, 1))
        val sAfter = BirthdayCalculator.summarize(pAfter, today = LocalDate.of(2026, 12, 1))

        assertEquals(ShahanshahiDate(2585, 12, 29), sBefore.nextShahanshahiDate)
        assertEquals(ShahanshahiDate(2586, 1, 1), sAfter.nextShahanshahiDate)
        assertEquals(2, sBefore.turningAgeShahanshahi)
        assertEquals(2, sAfter.turningAgeShahanshahi)
    }

    @Test
    fun `sample birthdays do not crash when executed on 30 Esfand of a leap year`() {
        val esfand30Of2583 = LocalDate.of(2025, 3, 20)
        assertEquals(ShahanshahiDate(2583, 12, 30), ShahanshahiCalendar.fromGregorian(esfand30Of2583))
        val samples = SampleBirthdays.create(esfand30Of2583)
        assertTrue(samples.isNotEmpty())
        assertTrue(samples.any { it.id == "sample-amir" })
    }

    @Test
    fun `json codec round-trips payload including calendarSystem and reminder settings`() {
        val payload = ZadroozStoragePayload(
            themeMode = ThemeMode.LIGHT,
            calendarSystem = CalendarYearSystem.SOLAR_HIJRI,
            sampleInitialized = false,
            reminderEnabled = true,
            reminderHour = 8,
            reminderMinute = 30,
            people = listOf(
                BirthdayPerson(
                    id = "p1",
                    name = "سارا \"عزیز\"",
                    birthGregorian = LocalDate.of(2000, 3, 13),
                    preferredCalendar = BirthdayCalendarBasis.BOTH,
                    leapDayPolicy = LeapDayPolicy.AFTER_DAY,
                    relation = RelationCategory.FAMILY,
                    notes = "خط اول\nخط دوم",
                    avatarColorIndex = 4
                )
            )
        )
        val encoded = BirthdayJsonCodec.encode(payload)
        val decoded = BirthdayJsonCodec.decode(encoded)
        assertEquals(payload, decoded)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `json codec rejects object missing people array`() {
        BirthdayJsonCodec.decode("""{"themeMode":"DARK"}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `json codec rejects unescaped control character in string`() {
        BirthdayJsonCodec.decode("{\"people\":[{\"id\":\"1\",\"name\":\"a\nb\"}]}")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `json codec rejects truncated unicode escape`() {
        BirthdayJsonCodec.decode("""{"people":[{"id":"\u00"}]}""")
    }

    @Test
    fun `json codec reports skipped invalid records`() {
        val raw = """
            {
              "people": [
                {"id": "ok", "name": "سارا", "birthGregorian": "2000-03-13"},
                {"id": "bad", "name": "", "birthGregorian": "invalid-date"}
              ]
            }
        """.trimIndent()
        val report = BirthdayJsonCodec.decodeWithReport(raw)
        assertEquals(2, report.totalPeopleInFile)
        assertEquals(1, report.skippedCount)
        assertEquals(1, report.payload.people.size)
    }

    @Test
    fun `repository backs up corrupted file and reports warning instead of silent wipe`() {
        val tempDir = Files.createTempDirectory("zadrooz-repo-test").toFile()
        try {
            val dataFile = File(tempDir, "zadrooz_birthdays_v1.json")
            dataFile.writeText("{corrupted-json", Charsets.UTF_8)

            val repo = BirthdayRepository(tempDir, useEncryption = false)
            val result = repo.load()

            assertNotNull(result.corruptedBackupFileName)
            assertNotNull(result.loadErrorMessage)
            val backupFile = File(tempDir, result.corruptedBackupFileName!!)
            assertTrue(backupFile.exists())
            assertEquals("{corrupted-json", backupFile.readText(Charsets.UTF_8))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `december 31 and january 1 boundary dates compute accurate 1-day leap shift`() {
        val newYearBirth = LocalDate.of(2000, 1, 1)
        val forecast = BirthdayCalculator.forecastMultiYearShifts(
            birthGregorian = newYearBirth,
            startShahanshahiYear = 2583,
            yearsCount = 6
        )
        assertEquals(LocalDate.of(2024, 12, 31), forecast[0].solarFallsOnGregorian)
        assertEquals(LocalDate.of(2025, 1, 1), forecast[0].nearestGregorianBirthday)
        assertEquals(-1L, forecast[0].shiftDays)
    }

    @Test
    fun `search normalization handles Arabic and Persian letters uniformly`() {
        assertEquals(
            PersianFormat.normalizeForSearch("كيان يوسفي"),
            PersianFormat.normalizeForSearch("کیان یوسفی")
        )
        assertEquals("1405", PersianFormat.normalizeForSearch("۱۴۰۵"))
    }
}
