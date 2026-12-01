package ir.zadrooz.app.calendar

import java.time.DayOfWeek
import java.time.LocalDate

object PersianFormat {

    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    val shahanshahiMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val gregorianMonthsPersian = listOf(
        "ژانویه", "فوریه", "مارچ",
        "آوریل", "می", "ژوئن",
        "جولای", "آگوست", "سپتامبر",
        "اکتبر", "نوامبر", "دسامبر"
    )

    val gregorianMonthsEnglishShort = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

    fun toPersianDigits(value: Long): String = toPersianDigits(value.toString())

    fun toPersianDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            if (ch in '0'..'9') {
                append(PERSIAN_DIGITS[ch - '0'])
            } else {
                append(ch)
            }
        }
    }

    fun normalizeDigitsToAscii(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> append(ch)
            }
        }
    }

    fun shahanshahiMonthName(month: Int): String = shahanshahiMonths[month - 1]

    fun gregorianMonthNameFa(month: Int): String = gregorianMonthsPersian[month - 1]

    fun gregorianMonthShortEn(month: Int): String = gregorianMonthsEnglishShort[month - 1]

    fun weekdayPersian(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یک‌شنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنج‌شنبه"
        DayOfWeek.FRIDAY -> "جمعه"
    }

    fun seasonOfShahanshahiMonth(month: Int): String = when (month) {
        in 1..3 -> "بهار"
        in 4..6 -> "تابستان"
        in 7..9 -> "پاییز"
        else -> "زمستان"
    }

    fun formatShahanshahi(date: ShahanshahiDate, includeWeekday: Boolean = false): String {
        val core = "${toPersianDigits(date.day)} ${shahanshahiMonthName(date.month)} ${toPersianDigits(date.year)}"
        if (!includeWeekday) return core
        val weekday = weekdayPersian(ShahanshahiCalendar.toGregorian(date).dayOfWeek)
        return "$weekday، $core"
    }

    fun formatShahanshahiDayMonth(month: Int, day: Int): String =
        "${toPersianDigits(day)} ${shahanshahiMonthName(month)}"

    fun formatGregorianPersian(date: LocalDate, includeWeekday: Boolean = false): String {
        val core = "${toPersianDigits(date.dayOfMonth)} ${gregorianMonthNameFa(date.monthValue)} ${toPersianDigits(date.year)}"
        if (!includeWeekday) return core
        val weekday = weekdayPersian(date.dayOfWeek)
        return "$weekday، $core"
    }

    fun formatGregorianDayMonthPersian(month: Int, day: Int): String =
        "${toPersianDigits(day)} ${gregorianMonthNameFa(month)}"

    fun formatGregorianEnglishShort(date: LocalDate): String =
        "${date.dayOfMonth} ${gregorianMonthShortEn(date.monthValue)} ${date.year}"

    fun formatCountdown(days: Long): String = when {
        days == 0L -> "امروز!"
        days == 1L -> "فردا"
        days == 2L -> "پس‌فردا"
        days < 0L -> "${toPersianDigits(-days)} روز پیش"
        else -> "${toPersianDigits(days)} روز دیگر"
    }
}
