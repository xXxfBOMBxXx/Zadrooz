package ir.zadrooz.app.data

import android.content.Context
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import java.io.File
import java.time.LocalDate

object SampleBirthdays {

    fun create(today: LocalDate = LocalDate.now()): List<BirthdayPerson> {
        val todaySh = ShahanshahiCalendar.fromGregorian(today)
        val birthdayToday = ShahanshahiCalendar.toGregorian(
            ir.zadrooz.app.calendar.ShahanshahiDate(
                year = (todaySh.year - 26).coerceAtLeast(2520),
                month = todaySh.month,
                day = todaySh.day
            )
        )
        return listOf(
            BirthdayPerson(
                id = "sample-sara",
                name = "سارا بهرامی",
                birthGregorian = LocalDate.of(2000, 3, 13), // ۲۳ اسفند ۲۵۵۸
                preferredCalendar = BirthdayCalendarBasis.SHAHANSHAHI,
                leapDayPolicy = LeapDayPolicy.BEFORE_DAY,
                relation = RelationCategory.FRIEND,
                notes = "نمونه: متولد ۲۳ اسفند (بعضی سال‌ها ۱۳ مارچ و بعضی سال‌ها ۱۴ مارچ)",
                avatarColorIndex = 0
            ),
            BirthdayPerson(
                id = "sample-kian",
                name = "کیان رضایی",
                birthGregorian = LocalDate.of(2025, 3, 13), // ۲۳ اسفند ۲۵۸۳ در سال تولد هم‌روز بوده!
                preferredCalendar = BirthdayCalendarBasis.GREGORIAN,
                leapDayPolicy = LeapDayPolicy.BEFORE_DAY,
                relation = RelationCategory.FAMILY,
                notes = "نمونه: مبنای میلادی (۱۳ مارچ) — سال ۲۰۲۵ با ۲۳ اسفند یکی بود، سال ۲۰۲۷ یک روز اختلاف دارد",
                avatarColorIndex = 1
            ),
            BirthdayPerson(
                id = "sample-mahsa",
                name = "مهسا فرهادی",
                birthGregorian = LocalDate.of(2006, 3, 14), // ۲۳ اسفند ۲۵۶۴
                preferredCalendar = BirthdayCalendarBasis.SHAHANSHAHI,
                leapDayPolicy = LeapDayPolicy.BEFORE_DAY,
                relation = RelationCategory.COLLEAGUE,
                notes = "نمونه: هم‌روز شمسی با سارا (هر دو ۲۳ اسفند)",
                avatarColorIndex = 2
            ),
            BirthdayPerson(
                id = "sample-amir",
                name = "امیرحسین کاظمی",
                birthGregorian = birthdayToday,
                preferredCalendar = BirthdayCalendarBasis.SHAHANSHAHI,
                leapDayPolicy = LeapDayPolicy.BEFORE_DAY,
                relation = RelationCategory.SPECIAL,
                notes = "نمونه تولد امروز",
                avatarColorIndex = 3
            )
        )
    }
}

class BirthdayRepository(private val storageDir: File) {

    private val dataFile = File(storageDir, "zadrooz_birthdays_v1.json")

    constructor(context: Context) : this(context.filesDir)

    fun load(): ZadroozStoragePayload {
        if (!dataFile.exists()) {
            val initial = ZadroozStoragePayload(
                themeMode = ThemeMode.DARK,
                sampleInitialized = true,
                people = SampleBirthdays.create()
            )
            save(initial)
            return initial
        }
        return runCatching {
            val text = dataFile.readText(Charsets.UTF_8)
            BirthdayJsonCodec.decode(text)
        }.getOrElse {
            ZadroozStoragePayload()
        }
    }

    fun save(payload: ZadroozStoragePayload) {
        if (!storageDir.exists()) storageDir.mkdirs()
        val tempFile = File(storageDir, "zadrooz_birthdays_v1.tmp")
        tempFile.writeText(BirthdayJsonCodec.encode(payload), Charsets.UTF_8)
        if (!tempFile.renameTo(dataFile)) {
            dataFile.writeText(tempFile.readText(Charsets.UTF_8), Charsets.UTF_8)
            tempFile.delete()
        }
    }
}
