package ir.zadrooz.app.calendar

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.abs

object BirthdayCalculator {

    fun resolveShahanshahiOccurrence(
        birthShahanshahi: ShahanshahiDate,
        targetShahanshahiYear: Int,
        leapDayPolicy: LeapDayPolicy
    ): ShahanshahiDate {
        if (birthShahanshahi.month == 12 &&
            birthShahanshahi.day == 30 &&
            !ShahanshahiCalendar.isShahanshahiLeapYear(targetShahanshahiYear)
        ) {
            return when (leapDayPolicy) {
                LeapDayPolicy.BEFORE_DAY -> ShahanshahiDate(targetShahanshahiYear, 12, 29)
                LeapDayPolicy.AFTER_DAY -> ShahanshahiDate(targetShahanshahiYear + 1, 1, 1)
            }
        }
        return ShahanshahiDate(targetShahanshahiYear, birthShahanshahi.month, birthShahanshahi.day)
    }

    fun resolveGregorianOccurrence(
        birthGregorian: LocalDate,
        targetGregorianYear: Int,
        leapDayPolicy: LeapDayPolicy
    ): LocalDate {
        if (birthGregorian.monthValue == 2 &&
            birthGregorian.dayOfMonth == 29 &&
            !ShahanshahiCalendar.isGregorianLeapYear(targetGregorianYear)
        ) {
            return when (leapDayPolicy) {
                LeapDayPolicy.BEFORE_DAY -> LocalDate.of(targetGregorianYear, 2, 28)
                LeapDayPolicy.AFTER_DAY -> LocalDate.of(targetGregorianYear, 3, 1)
            }
        }
        return LocalDate.of(targetGregorianYear, birthGregorian.monthValue, birthGregorian.dayOfMonth)
    }

    fun summarize(
        person: BirthdayPerson,
        today: LocalDate = LocalDate.now()
    ): BirthdayOccurrenceSummary {
        val todayShah = ShahanshahiCalendar.fromGregorian(today)
        val birthShah = person.birthShahanshahi

        // Next Solar Shahanshahi birthday
        var targetShahYear = todayShah.year
        var nextShahDate = resolveShahanshahiOccurrence(birthShah, targetShahYear, person.leapDayPolicy)
        var nextShahAsGreg = ShahanshahiCalendar.toGregorian(nextShahDate)
        if (nextShahAsGreg.isBefore(today)) {
            targetShahYear += 1
            nextShahDate = resolveShahanshahiOccurrence(birthShah, targetShahYear, person.leapDayPolicy)
            nextShahAsGreg = ShahanshahiCalendar.toGregorian(nextShahDate)
        }
        val daysUntilShah = ChronoUnit.DAYS.between(today, nextShahAsGreg)
        // Use targetShahYear (not nextShahDate.year) so 30 Esfand + AFTER_DAY resolving to 1 Farvardin
        // of the following year does not inflate the turning age by +1.
        val turningAgeShah = (targetShahYear - birthShah.year).coerceAtLeast(0)

        // Next Gregorian birthday
        var targetGregYear = today.year
        var nextGregDate = resolveGregorianOccurrence(person.birthGregorian, targetGregYear, person.leapDayPolicy)
        if (nextGregDate.isBefore(today)) {
            targetGregYear += 1
            nextGregDate = resolveGregorianOccurrence(person.birthGregorian, targetGregYear, person.leapDayPolicy)
        }
        val nextGregAsShah = ShahanshahiCalendar.fromGregorian(nextGregDate)
        val daysUntilGreg = ChronoUnit.DAYS.between(today, nextGregDate)
        val turningAgeGreg = (targetGregYear - person.birthGregorian.year).coerceAtLeast(0)

        val (primaryNextDate, primaryDaysUntil, primaryTurningAge) = when (person.preferredCalendar) {
            BirthdayCalendarBasis.SHAHANSHAHI ->
                Triple(nextShahAsGreg, daysUntilShah, turningAgeShah)

            BirthdayCalendarBasis.GREGORIAN ->
                Triple(nextGregDate, daysUntilGreg, turningAgeGreg)

            BirthdayCalendarBasis.BOTH ->
                if (daysUntilShah <= daysUntilGreg) {
                    Triple(nextShahAsGreg, daysUntilShah, turningAgeShah)
                } else {
                    Triple(nextGregDate, daysUntilGreg, turningAgeGreg)
                }
        }

        val correspondingGreg = findNearestGregorianAnniversary(
            birthGregorian = person.birthGregorian,
            aroundGregorianDate = nextShahAsGreg,
            leapDayPolicy = person.leapDayPolicy
        )
        val leapShiftDays = ChronoUnit.DAYS.between(correspondingGreg, nextShahAsGreg)

        val completedYears = if (today.isBefore(person.birthGregorian)) {
            0
        } else {
            Period.between(person.birthGregorian, today).years
        }

        return BirthdayOccurrenceSummary(
            person = person,
            birthShahanshahi = birthShah,
            nextShahanshahiDate = nextShahDate,
            nextShahanshahiAsGregorian = nextShahAsGreg,
            daysUntilShahanshahi = daysUntilShah,
            turningAgeShahanshahi = turningAgeShah,
            nextGregorianDate = nextGregDate,
            nextGregorianAsShahanshahi = nextGregAsShah,
            daysUntilGregorian = daysUntilGreg,
            turningAgeGregorian = turningAgeGreg,
            primaryNextDate = primaryNextDate,
            primaryDaysUntil = primaryDaysUntil,
            primaryTurningAge = primaryTurningAge,
            isTodayPrimary = primaryDaysUntil == 0L,
            isTodayAnyCalendar = daysUntilShah == 0L || daysUntilGreg == 0L,
            isSameDayThisCycle = leapShiftDays == 0L,
            leapShiftDays = leapShiftDays,
            completedYears = completedYears
        )
    }

    fun forecastMultiYearShifts(
        birthGregorian: LocalDate,
        startShahanshahiYear: Int,
        yearsCount: Int = 10,
        leapDayPolicy: LeapDayPolicy = LeapDayPolicy.BEFORE_DAY
    ): List<YearlyShiftPoint> {
        val birthShah = ShahanshahiCalendar.fromGregorian(birthGregorian)
        return (0 until yearsCount).mapNotNull { offset ->
            val shYear = startShahanshahiYear + offset
            if (shYear !in ShahanshahiCalendar.MIN_SHAHANSHAHI_YEAR until ShahanshahiCalendar.MAX_SHAHANSHAHI_YEAR) {
                return@mapNotNull null
            }
            val solarBirthday = resolveShahanshahiOccurrence(birthShah, shYear, leapDayPolicy)
            val solarAsGreg = ShahanshahiCalendar.toGregorian(solarBirthday)
            val nearestGreg = findNearestGregorianAnniversary(birthGregorian, solarAsGreg, leapDayPolicy)
            val nearestGregAsSolar = ShahanshahiCalendar.fromGregorian(nearestGreg)
            val shift = ChronoUnit.DAYS.between(nearestGreg, solarAsGreg)
            YearlyShiftPoint(
                shahanshahiYear = shYear,
                solarBirthday = solarBirthday,
                solarFallsOnGregorian = solarAsGreg,
                nearestGregorianBirthday = nearestGreg,
                nearestGregorianFallsOnSolar = nearestGregAsSolar,
                shiftDays = shift,
                isShahanshahiYearLeap = ShahanshahiCalendar.isShahanshahiLeapYear(shYear),
                isGregorianYearLeap = ShahanshahiCalendar.isGregorianLeapYear(solarAsGreg.year)
            )
        }
    }

    /**
     * Returns ALL applicable same-day match relationships between every pair of people
     * (instead of hiding lower-priority matches behind a single `when` branch).
     */
    fun findSameDayMatches(
        summaries: List<BirthdayOccurrenceSummary>,
        calendarSystem: CalendarYearSystem = CalendarYearSystem.SHAHANSHAHI
    ): List<SameDayMatch> {
        val matches = mutableListOf<SameDayMatch>()
        for (i in summaries.indices) {
            for (j in i + 1 until summaries.size) {
                val a = summaries[i]
                val b = summaries[j]
                val pa = a.person
                val pb = b.person

                if (pa.birthGregorian == pb.birthGregorian) {
                    matches += SameDayMatch(
                        personA = pa,
                        personB = pb,
                        kind = SameDayMatchKind.EXACT_BIRTH_DATE,
                        descriptionFa = "${pa.name} و ${pb.name} دقیقاً در یک روز متولد شده‌اند (${PersianFormat.formatShahanshahi(a.birthShahanshahi, calendarSystem = calendarSystem)} ⟷ ${PersianFormat.formatGregorianPersian(pa.birthGregorian)})."
                    )
                }

                if (a.primaryNextDate == b.primaryNextDate) {
                    val nextSh = ShahanshahiCalendar.fromGregorian(a.primaryNextDate)
                    matches += SameDayMatch(
                        personA = pa,
                        personB = pb,
                        kind = SameDayMatchKind.SAME_UPCOMING_DAY,
                        descriptionFa = "تولد بعدی ${pa.name} و ${pb.name} در یک روز می‌افتد: ${PersianFormat.formatShahanshahi(nextSh, calendarSystem = calendarSystem)} (${PersianFormat.formatGregorianPersian(a.primaryNextDate)})."
                    )
                }

                if (a.birthShahanshahi.month == b.birthShahanshahi.month &&
                    a.birthShahanshahi.day == b.birthShahanshahi.day &&
                    pa.birthGregorian != pb.birthGregorian
                ) {
                    matches += SameDayMatch(
                        personA = pa,
                        personB = pb,
                        kind = SameDayMatchKind.SAME_SHAHANSHAHI_DAY,
                        descriptionFa = "${pa.name} و ${pb.name} هر دو متولد ${PersianFormat.formatShahanshahiDayMonth(a.birthShahanshahi.month, a.birthShahanshahi.day)} هستند."
                    )
                }

                if (pa.birthGregorian.monthValue == pb.birthGregorian.monthValue &&
                    pa.birthGregorian.dayOfMonth == pb.birthGregorian.dayOfMonth &&
                    pa.birthGregorian != pb.birthGregorian
                ) {
                    matches += SameDayMatch(
                        personA = pa,
                        personB = pb,
                        kind = SameDayMatchKind.SAME_GREGORIAN_DAY,
                        descriptionFa = "${pa.name} و ${pb.name} هر دو متولد ${PersianFormat.formatGregorianDayMonthPersian(pa.birthGregorian.monthValue, pa.birthGregorian.dayOfMonth)} هستند."
                    )
                }
            }
        }
        return matches
    }

    private fun findNearestGregorianAnniversary(
        birthGregorian: LocalDate,
        aroundGregorianDate: LocalDate,
        leapDayPolicy: LeapDayPolicy
    ): LocalDate {
        val baseYear = aroundGregorianDate.year
        val candidates = listOf(baseYear - 1, baseYear, baseYear + 1).map { yr ->
            resolveGregorianOccurrence(birthGregorian, yr, leapDayPolicy)
        }
        return candidates.minBy { candidate ->
            abs(ChronoUnit.DAYS.between(aroundGregorianDate, candidate))
        }
    }
}
