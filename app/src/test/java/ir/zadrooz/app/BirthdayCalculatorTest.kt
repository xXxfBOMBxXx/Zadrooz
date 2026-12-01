package ir.zadrooz.app

import ir.zadrooz.app.calendar.BirthdayCalculator
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.SameDayMatchKind
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import ir.zadrooz.app.data.BirthdayJsonCodec
import ir.zadrooz.app.data.SampleBirthdays
import ir.zadrooz.app.data.ThemeMode
import ir.zadrooz.app.data.ZadroozStoragePayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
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

        // On 1 Dec 2026 (10 Azar 2585), upcoming 23 Esfand 2585 is 14 March 2027, while Gregorian is 13 March 2027
        val summary2585 = BirthdayCalculator.summarize(sara, today = LocalDate.of(2026, 12, 1))
        assertEquals(ShahanshahiDate(2585, 12, 23), summary2585.nextShahanshahiDate)
        assertEquals(LocalDate.of(2027, 3, 14), summary2585.nextShahanshahiAsGregorian)
        assertEquals(LocalDate.of(2027, 3, 13), summary2585.nextGregorianDate)
        assertEquals(1L, summary2585.leapShiftDays)
        assertFalse(summary2585.isSameDayThisCycle)

        // On 1 Dec 2027 (10 Azar 2586), 2028 is Gregorian leap year -> 23 Esfand 2586 is 13 March 2028!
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
        // 2583 -> 13 March 2025 (shift 0)
        assertEquals(LocalDate.of(2025, 3, 13), forecast[0].solarFallsOnGregorian)
        assertEquals(0L, forecast[0].shiftDays)
        // 2584 -> 14 March 2026 (shift +1)
        assertEquals(LocalDate.of(2026, 3, 14), forecast[1].solarFallsOnGregorian)
        assertEquals(1L, forecast[1].shiftDays)
        // 2585 -> 14 March 2027 (shift +1)
        assertEquals(LocalDate.of(2027, 3, 14), forecast[2].solarFallsOnGregorian)
        assertEquals(1L, forecast[2].shiftDays)
        // 2586 -> 13 March 2028 (shift 0)
        assertEquals(LocalDate.of(2028, 3, 13), forecast[3].solarFallsOnGregorian)
        assertEquals(0L, forecast[3].shiftDays)
    }

    @Test
    fun `same-day matcher detects exact twins, same upcoming celebration day, and calendar matches`() {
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
        assertTrue(matches.any { it.kind == SameDayMatchKind.SAME_UPCOMING_DAY && it.personA.id == "a" && it.personB.id == "b" })
    }

    @Test
    fun `leap-day birthdays on 30 Esfand and 29 Feb resolve safely in non-leap years`() {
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
    }

    @Test
    fun `json codec round-trips payload with persian text and special characters`() {
        val payload = ZadroozStoragePayload(
            themeMode = ThemeMode.LIGHT,
            sampleInitialized = true,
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

    @Test
    fun `december 31 and january 1 boundary dates compute accurate 1-day leap shift`() {
        val newYearBirth = LocalDate.of(2000, 1, 1) // 11 Dey 2558 (1378 was leap!)
        val forecast = BirthdayCalculator.forecastMultiYearShifts(
            birthGregorian = newYearBirth,
            startShahanshahiYear = 2583,
            yearsCount = 6
        )
        // 11 Dey 2583 falls on 2024-12-31 (because 2024 was Gregorian leap year!) vs Jan 1 2025 -> -1 day shift!
        assertEquals(LocalDate.of(2024, 12, 31), forecast[0].solarFallsOnGregorian)
        assertEquals(LocalDate.of(2025, 1, 1), forecast[0].nearestGregorianBirthday)
        assertEquals(-1L, forecast[0].shiftDays)
    }

    @Test
    fun `sample birthdays include today celebrant and same-day matches`() {
        val today = LocalDate.of(2026, 12, 1)
        val samples = SampleBirthdays.create(today)
        val summaries = samples.map { BirthdayCalculator.summarize(it, today) }
        assertTrue(summaries.any { it.isTodayAnyCalendar })
        val matches = BirthdayCalculator.findSameDayMatches(summaries)
        assertTrue(matches.isNotEmpty())
    }
}
