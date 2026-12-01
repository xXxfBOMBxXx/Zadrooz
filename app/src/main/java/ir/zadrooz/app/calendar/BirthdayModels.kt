package ir.zadrooz.app.calendar

import java.time.LocalDate
import java.util.UUID

enum class BirthdayCalendarBasis(val labelFa: String, val shortLabelFa: String) {
    SHAHANSHAHI("شمسی شاهنشاهی", "شاهنشاهی"),
    GREGORIAN("میلادی", "میلادی"),
    BOTH("هر دو (نزدیک‌ترین)", "هر دو")
}

enum class LeapDayPolicy(val labelFa: String) {
    BEFORE_DAY("روز قبل (۲۹ اسفند / ۲۸ فوریه)"),
    AFTER_DAY("روز بعد (۱ فروردین / ۱ مارچ)")
}

enum class RelationCategory(val labelFa: String, val emoji: String) {
    FAMILY("خانواده", "🏡"),
    FRIEND("دوست", "✨"),
    COLLEAGUE("همکار", "💼"),
    SPECIAL("ویژه", "💛"),
    OTHER("سایر", "🎂")
}

data class BirthdayPerson(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val birthGregorian: LocalDate,
    val preferredCalendar: BirthdayCalendarBasis = BirthdayCalendarBasis.SHAHANSHAHI,
    val leapDayPolicy: LeapDayPolicy = LeapDayPolicy.BEFORE_DAY,
    val relation: RelationCategory = RelationCategory.FRIEND,
    val notes: String = "",
    val avatarColorIndex: Int = 0
) {
    val birthShahanshahi: ShahanshahiDate
        get() = ShahanshahiCalendar.fromGregorian(birthGregorian)
}

data class BirthdayOccurrenceSummary(
    val person: BirthdayPerson,
    val birthShahanshahi: ShahanshahiDate,
    val nextShahanshahiDate: ShahanshahiDate,
    val nextShahanshahiAsGregorian: LocalDate,
    val daysUntilShahanshahi: Long,
    val turningAgeShahanshahi: Int,
    val nextGregorianDate: LocalDate,
    val nextGregorianAsShahanshahi: ShahanshahiDate,
    val daysUntilGregorian: Long,
    val turningAgeGregorian: Int,
    val primaryNextDate: LocalDate,
    val primaryDaysUntil: Long,
    val primaryTurningAge: Int,
    val isTodayPrimary: Boolean,
    val isTodayAnyCalendar: Boolean,
    val isSameDayThisCycle: Boolean,
    /**
     * Signed difference (nextShahanshahiAsGregorian - nextGregorianDate) in days when comparing
     * corresponding anniversaries around the upcoming cycle.
     */
    val leapShiftDays: Long,
    val completedYears: Int
)

data class YearlyShiftPoint(
    val shahanshahiYear: Int,
    val solarBirthday: ShahanshahiDate,
    val solarFallsOnGregorian: LocalDate,
    val nearestGregorianBirthday: LocalDate,
    val nearestGregorianFallsOnSolar: ShahanshahiDate,
    val shiftDays: Long,
    val isShahanshahiYearLeap: Boolean,
    val isGregorianYearLeap: Boolean
) {
    val isSameDay: Boolean
        get() = shiftDays == 0L
}

enum class SameDayMatchKind(val titleFa: String) {
    EXACT_BIRTH_DATE("دقیقاً هم‌زاد (یک روز تاریخی)"),
    SAME_UPCOMING_DAY("امسال در یک روز می‌افتند"),
    SAME_SHAHANSHAHI_DAY("هم‌روز شمسی"),
    SAME_GREGORIAN_DAY("هم‌روز میلادی")
}

data class SameDayMatch(
    val personA: BirthdayPerson,
    val personB: BirthdayPerson,
    val kind: SameDayMatchKind,
    val descriptionFa: String
)
