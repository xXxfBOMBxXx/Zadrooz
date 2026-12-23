package ir.zadrooz.app.calendar

import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Display system for the Iranian Solar calendar year:
 * - SHAHANSHAHI: Imperial/Shahanshahi era (e.g., 2585 = 1405 + 1180)
 * - SOLAR_HIJRI: Solar Hijri / Khorshidi era (e.g., 1405)
 */
enum class CalendarYearSystem(
    val labelFa: String,
    val shortLabelFa: String,
    val eraBadgeFa: String,
    val exampleRangeFa: String
) {
    SHAHANSHAHI(
        labelFa = "شاهنشاهی (۲۵۸۰ به بالا)",
        shortLabelFa = "شاهنشاهی",
        eraBadgeFa = "تقویم خورشیدی شاهنشاهی",
        exampleRangeFa = "مثلاً ۲۵۸۵"
    ),
    SOLAR_HIJRI(
        labelFa = "خورشیدی / هجری شمسی (۱۴۰۰ به بالا)",
        shortLabelFa = "خورشیدی (۱۴۰۰)",
        eraBadgeFa = "تقویم هجری خورشیدی",
        exampleRangeFa = "مثلاً ۱۴۰۵"
    );

    fun displayYear(shahanshahiYear: Int): Int = when (this) {
        SHAHANSHAHI -> shahanshahiYear
        SOLAR_HIJRI -> ShahanshahiCalendar.toSolarHijriYear(shahanshahiYear)
    }

    fun toShahanshahiYear(displayYear: Int): Int = when (this) {
        SHAHANSHAHI -> displayYear
        SOLAR_HIJRI -> ShahanshahiCalendar.toShahanshahiYear(displayYear)
    }

    fun yearFieldLabel(): String = when (this) {
        SHAHANSHAHI -> "سال شاهنشاهی"
        SOLAR_HIJRI -> "سال خورشیدی"
    }
}

/**
 * Represents a date in the Iranian Solar Shahanshahi (پادشاهی) calendar.
 *
 * Shahanshahi year = Solar Hijri (Khorshidi) year + 1180
 * (for example, 1405 SH corresponds to 2585 Shahanshahi).
 */
data class ShahanshahiDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<ShahanshahiDate> {
    val solarHijriYear: Int
        get() = year - ShahanshahiCalendar.SHAHANSHAHI_OFFSET

    fun displayYear(system: CalendarYearSystem): Int = system.displayYear(year)

    override fun compareTo(other: ShahanshahiDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })
}

data class ShahanshahiYearInfo(
    val shahanshahiYear: Int,
    val solarHijriYear: Int,
    val isLeap: Boolean,
    val nowruzGregorian: LocalDate
)

/**
 * High-precision bidirectional converter between the Iranian Solar Shahanshahi calendar
 * and the proleptic Gregorian calendar using Kazimierz Borkowski's astronomical breakpoint
 * algorithm (exact match to Tehran vernal equinox for 1900–2100, including 1403/2583 leap).
 */
object ShahanshahiCalendar {

    const val SHAHANSHAHI_OFFSET = 1180

    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    const val MIN_SOLAR_HIJRI_YEAR = -61
    const val MAX_SOLAR_HIJRI_YEAR = 3177
    const val MIN_SHAHANSHAHI_YEAR = MIN_SOLAR_HIJRI_YEAR + SHAHANSHAHI_OFFSET
    const val MAX_SHAHANSHAHI_YEAR = MAX_SOLAR_HIJRI_YEAR + SHAHANSHAHI_OFFSET

    // Unified picker / UI ranges used across ViewModel, Converter, Comparison, and Add/Edit sheets
    const val PICKER_MIN_SHAHANSHAHI_YEAR = 2480
    const val PICKER_MAX_SHAHANSHAHI_YEAR = 2630
    const val PICKER_MIN_GREGORIAN_YEAR = 1900
    const val PICKER_MAX_GREGORIAN_YEAR = 2050

    val MIN_GREGORIAN_DATE: LocalDate by lazy {
        toGregorian(ShahanshahiDate(MIN_SHAHANSHAHI_YEAR, 1, 1))
    }

    val MAX_GREGORIAN_DATE: LocalDate by lazy {
        val maxDays = daysInShahanshahiMonth(MAX_SHAHANSHAHI_YEAR, 12)
        toGregorian(ShahanshahiDate(MAX_SHAHANSHAHI_YEAR, 12, maxDays))
    }

    fun todayShahanshahi(today: LocalDate = LocalDate.now()): ShahanshahiDate =
        fromGregorian(today)

    fun toShahanshahiYear(solarHijriYear: Int): Int = solarHijriYear + SHAHANSHAHI_OFFSET

    fun toSolarHijriYear(shahanshahiYear: Int): Int = shahanshahiYear - SHAHANSHAHI_OFFSET

    fun isShahanshahiLeapYear(shahanshahiYear: Int): Boolean =
        yearInfo(shahanshahiYear).isLeap

    fun isGregorianLeapYear(gregorianYear: Int): Boolean =
        Year.isLeap(gregorianYear.toLong())

    fun daysInShahanshahiMonth(shahanshahiYear: Int, month: Int): Int = when {
        month in 1..6 -> 31
        month in 7..11 -> 30
        month == 12 -> if (isShahanshahiLeapYear(shahanshahiYear)) 30 else 29
        else -> throw IllegalArgumentException("Invalid month: $month")
    }

    fun daysInGregorianMonth(gregorianYear: Int, month: Int): Int =
        YearMonth.of(gregorianYear, month).lengthOfMonth()

    fun isValidShahanshahiDate(year: Int, month: Int, day: Int): Boolean {
        if (year !in MIN_SHAHANSHAHI_YEAR..MAX_SHAHANSHAHI_YEAR) return false
        if (month !in 1..12) return false
        val maxDay = daysInShahanshahiMonth(year, month)
        return day in 1..maxDay
    }

    fun isValidGregorianDate(date: LocalDate): Boolean =
        !date.isBefore(MIN_GREGORIAN_DATE) && !date.isAfter(MAX_GREGORIAN_DATE)

    fun yearInfo(shahanshahiYear: Int): ShahanshahiYearInfo {
        val jy = shahanshahiYear - SHAHANSHAHI_OFFSET
        require(jy in MIN_SOLAR_HIJRI_YEAR..MAX_SOLAR_HIJRI_YEAR) {
            "Shahanshahi year $shahanshahiYear out of supported range ($MIN_SHAHANSHAHI_YEAR..$MAX_SHAHANSHAHI_YEAR)"
        }
        val cal = jalCal(jy)
        return ShahanshahiYearInfo(
            shahanshahiYear = shahanshahiYear,
            solarHijriYear = jy,
            isLeap = cal.leap == 0,
            nowruzGregorian = LocalDate.of(cal.gy, 3, cal.marchDay)
        )
    }

    fun toGregorian(date: ShahanshahiDate): LocalDate {
        require(isValidShahanshahiDate(date.year, date.month, date.day)) {
            "Invalid Shahanshahi date: $date"
        }
        val info = yearInfo(date.year)
        val dayOffset = (date.month - 1) * 31 - (date.month / 7) * (date.month - 7) + (date.day - 1)
        return info.nowruzGregorian.plusDays(dayOffset.toLong())
    }

    fun fromGregorian(date: LocalDate): ShahanshahiDate {
        require(date.year - 621 in (MIN_SOLAR_HIJRI_YEAR - 1)..MAX_SOLAR_HIJRI_YEAR) {
            "Gregorian date $date out of supported range ($MIN_GREGORIAN_DATE..$MAX_GREGORIAN_DATE)"
        }
        val candidateJy = date.year - 621
        val (jy, dayOfYear) = if (candidateJy in MIN_SOLAR_HIJRI_YEAR..MAX_SOLAR_HIJRI_YEAR) {
            val candidateNowruz = LocalDate.of(jalCal(candidateJy).gy, 3, jalCal(candidateJy).marchDay)
            val daysFromCandidate = ChronoUnit.DAYS.between(candidateNowruz, date).toInt()
            if (daysFromCandidate >= 0) {
                candidateJy to daysFromCandidate
            } else {
                val prevJy = candidateJy - 1
                require(prevJy in MIN_SOLAR_HIJRI_YEAR..MAX_SOLAR_HIJRI_YEAR) {
                    "Gregorian date $date out of supported range ($MIN_GREGORIAN_DATE..$MAX_GREGORIAN_DATE)"
                }
                val prevNowruz = LocalDate.of(jalCal(prevJy).gy, 3, jalCal(prevJy).marchDay)
                prevJy to ChronoUnit.DAYS.between(prevNowruz, date).toInt()
            }
        } else {
            val prevJy = candidateJy - 1
            require(prevJy in MIN_SOLAR_HIJRI_YEAR..MAX_SOLAR_HIJRI_YEAR) {
                "Gregorian date $date out of supported range ($MIN_GREGORIAN_DATE..$MAX_GREGORIAN_DATE)"
            }
            val prevNowruz = LocalDate.of(jalCal(prevJy).gy, 3, jalCal(prevJy).marchDay)
            prevJy to ChronoUnit.DAYS.between(prevNowruz, date).toInt()
        }

        val (month, day) = if (dayOfYear <= 185) {
            (1 + dayOfYear / 31) to (dayOfYear % 31 + 1)
        } else {
            val remaining = dayOfYear - 186
            (7 + remaining / 30) to (remaining % 30 + 1)
        }

        val result = ShahanshahiDate(
            year = jy + SHAHANSHAHI_OFFSET,
            month = month,
            day = day
        )
        require(isValidShahanshahiDate(result.year, result.month, result.day)) {
            "Gregorian date $date out of supported range ($MIN_GREGORIAN_DATE..$MAX_GREGORIAN_DATE)"
        }
        return result
    }

    fun dayOfYear(date: ShahanshahiDate): Int {
        require(isValidShahanshahiDate(date.year, date.month, date.day))
        return (date.month - 1) * 31 - (date.month / 7) * (date.month - 7) + date.day
    }

    private data class JalCalResult(val leap: Int, val gy: Int, val marchDay: Int)

    private fun jalCal(jy: Int): JalCalResult {
        val gy = jy + 621
        var leapJ = -14
        var jp = BREAKS[0]
        var jump = 0

        for (i in 1 until BREAKS.size) {
            val jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + (jump % 33) / 4
            jp = jm
        }

        var n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
        if (jump % 33 == 4 && jump - n == 4) {
            leapJ += 1
        }

        val leapG = (gy / 4) - (((gy / 100) + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG

        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4

        return JalCalResult(leap = leap, gy = gy, marchDay = march)
    }
}
