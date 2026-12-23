package ir.zadrooz.app.data

import android.content.Context
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object SampleBirthdays {

    fun create(today: LocalDate = LocalDate.now()): List<BirthdayPerson> {
        val todaySh = ShahanshahiCalendar.fromGregorian(today)
        val sampleYear = (todaySh.year - 26).coerceAtLeast(2520)
        // Guard against 30 Esfand in a leap year when (year - 26) is not a leap year
        val safeDay = if (todaySh.month == 12 &&
            todaySh.day == 30 &&
            !ShahanshahiCalendar.isShahanshahiLeapYear(sampleYear)
        ) {
            29
        } else {
            todaySh.day
        }
        val birthdayToday = ShahanshahiCalendar.toGregorian(
            ShahanshahiDate(
                year = sampleYear,
                month = todaySh.month,
                day = safeDay
            )
        )
        return listOf(
            BirthdayPerson(
                id = "sample-sara",
                name = "سارا بهرامی",
                birthGregorian = LocalDate.of(2000, 3, 13), // ۲۳ اسفند ۲۵۵۸ / ۱۳۷۸
                preferredCalendar = BirthdayCalendarBasis.SHAHANSHAHI,
                leapDayPolicy = LeapDayPolicy.BEFORE_DAY,
                relation = RelationCategory.FRIEND,
                notes = "نمونه: متولد ۲۳ اسفند (بعضی سال‌ها ۱۳ مارچ و بعضی سال‌ها ۱۴ مارچ)",
                avatarColorIndex = 0
            ),
            BirthdayPerson(
                id = "sample-kian",
                name = "کیان رضایی",
                birthGregorian = LocalDate.of(2025, 3, 13), // ۲۳ اسفند ۲۵۸۳ / ۱۴۰۳
                preferredCalendar = BirthdayCalendarBasis.GREGORIAN,
                leapDayPolicy = LeapDayPolicy.BEFORE_DAY,
                relation = RelationCategory.FAMILY,
                notes = "نمونه: مبنای میلادی (۱۳ مارچ) — سال ۲۰۲۵ با ۲۳ اسفند یکی بود، سال ۲۰۲۷ یک روز اختلاف دارد",
                avatarColorIndex = 1
            ),
            BirthdayPerson(
                id = "sample-mahsa",
                name = "مهسا فرهادی",
                birthGregorian = LocalDate.of(2006, 3, 14), // ۲۳ اسفند ۲۵۶۴ / ۱۳۸۴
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
                notes = if (todaySh.month == 12 && todaySh.day == 30 && safeDay == 29) {
                    "نمونه نزدیک به امروز (کبیسه)"
                } else {
                    "نمونه تولد امروز"
                },
                avatarColorIndex = 3
            )
        )
    }
}

data class RepositoryLoadResult(
    val payload: ZadroozStoragePayload,
    val corruptedBackupFileName: String? = null,
    val loadErrorMessage: String? = null
)

class BirthdayRepository(
    private val storageDir: File,
    private val useEncryption: Boolean = false
) {

    private val dataFile = File(storageDir, "zadrooz_birthdays_v1.json")

    constructor(context: Context) : this(context.filesDir, useEncryption = true)

    fun load(): RepositoryLoadResult {
        if (!dataFile.exists()) {
            val initial = ZadroozStoragePayload(
                themeMode = ThemeMode.DARK,
                calendarSystem = CalendarYearSystem.SHAHANSHAHI,
                sampleInitialized = true,
                people = SampleBirthdays.create()
            )
            save(initial)
            return RepositoryLoadResult(payload = initial)
        }
        return runCatching {
            val rawDisk = dataFile.readText(Charsets.UTF_8)
            val json = if (useEncryption) ZadroozCrypto.decryptIfNeeded(rawDisk) else rawDisk
            val decoded = BirthdayJsonCodec.decode(json)
            RepositoryLoadResult(payload = decoded)
        }.getOrElse { error ->
            val backupName = backupCorruptedFile()
            RepositoryLoadResult(
                payload = ZadroozStoragePayload(
                    themeMode = ThemeMode.DARK,
                    calendarSystem = CalendarYearSystem.SHAHANSHAHI,
                    sampleInitialized = true,
                    people = emptyList()
                ),
                corruptedBackupFileName = backupName,
                loadErrorMessage = "فایل ذخیره محلی آسیب دیده بود. نسخه پشتیبان در «$backupName» ذخیره شد تا اطلاعات شما از بین نرود (${error.message ?: "خطای خواندن"})."
            )
        }
    }

    fun save(payload: ZadroozStoragePayload) {
        if (!storageDir.exists()) storageDir.mkdirs()
        val encoded = BirthdayJsonCodec.encode(payload)
        val contentToWrite = if (useEncryption) ZadroozCrypto.encryptIfAvailable(encoded) else encoded
        val tempFile = File(storageDir, "zadrooz_birthdays_v1.tmp")
        FileOutputStream(tempFile).use { fos ->
            fos.write(contentToWrite.toByteArray(Charsets.UTF_8))
            fos.flush()
            runCatching { fos.fd.sync() }
        }
        if (!tempFile.renameTo(dataFile)) {
            FileOutputStream(dataFile).use { fos ->
                fos.write(contentToWrite.toByteArray(Charsets.UTF_8))
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            tempFile.delete()
        }
    }

    private fun backupCorruptedFile(): String {
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val backupFile = File(storageDir, "zadrooz_birthdays_corrupted_$stamp.json")
        runCatching {
            dataFile.copyTo(backupFile, overwrite = true)
        }
        return backupFile.name
    }
}
