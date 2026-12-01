package ir.zadrooz.app.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import ir.zadrooz.app.calendar.BirthdayCalculator
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayOccurrenceSummary
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.SameDayMatch
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class BirthdayFilter(val labelFa: String) {
    ALL("همه"),
    SAME_DAY("هم‌روزها"),
    LEAP_SHIFTED("اختلاف کبیسه"),
    SHAHANSHAHI_ONLY("مبنای شاهنشاهی"),
    GREGORIAN_ONLY("مبنای میلادی")
}

enum class BirthdaySort(val labelFa: String) {
    SOONEST("نزدیک‌ترین تولد"),
    AGE_DESC("بزرگ‌ترین سن"),
    NAME("حروف الفبا")
}

data class ZadroozUiState(
    val todayGregorian: LocalDate = LocalDate.now(),
    val todayShahanshahi: ShahanshahiDate = ShahanshahiCalendar.todayShahanshahi(),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val people: List<BirthdayPerson> = emptyList(),
    val summaries: List<BirthdayOccurrenceSummary> = emptyList(),
    val sameDayMatches: List<SameDayMatch> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: BirthdayFilter = BirthdayFilter.ALL,
    val sortMode: BirthdaySort = BirthdaySort.SOONEST,
    // Bidirectional Converter State
    val converterShahYear: Int = ShahanshahiCalendar.todayShahanshahi().year,
    val converterShahMonth: Int = 12,
    val converterShahDay: Int = 23,
    val converterGregYear: Int = 2027,
    val converterGregMonth: Int = 3,
    val converterGregDay: Int = 14,
    // Same-day Equivalence Checker State
    val compareAShahYear: Int = ShahanshahiCalendar.todayShahanshahi().year,
    val compareAShahMonth: Int = 12,
    val compareAShahDay: Int = 23,
    val compareBGregYear: Int = 2027,
    val compareBGregMonth: Int = 3,
    val compareBGregDay: Int = 13,
    val bannerDismissed: Boolean = false
) {
    val converterGregorianDate: LocalDate
        get() = ShahanshahiCalendar.toGregorian(
            ShahanshahiDate(converterShahYear, converterShahMonth, converterShahDay)
        )

    val converterShahanshahiDate: ShahanshahiDate
        get() = ShahanshahiDate(converterShahYear, converterShahMonth, converterShahDay)

    val compareADate: LocalDate
        get() = ShahanshahiCalendar.toGregorian(
            ShahanshahiDate(compareAShahYear, compareAShahMonth, compareAShahDay)
        )

    val compareBDate: LocalDate
        get() = LocalDate.of(compareBGregYear, compareBGregMonth, compareBGregDay)

    val compareDayDifference: Long
        get() = ChronoUnit.DAYS.between(compareBDate, compareADate)

    val visibleSummaries: List<BirthdayOccurrenceSummary>
        get() {
            val sameDayIds = sameDayMatches.flatMap { listOf(it.personA.id, it.personB.id) }.toSet()
            val q = PersianFormat.normalizeDigitsToAscii(searchQuery.trim().lowercase())
            val filtered = summaries.filter { summary ->
                val p = summary.person
                val filterMatch = when (activeFilter) {
                    BirthdayFilter.ALL -> true
                    BirthdayFilter.SAME_DAY -> p.id in sameDayIds
                    BirthdayFilter.LEAP_SHIFTED -> !summary.isSameDayThisCycle
                    BirthdayFilter.SHAHANSHAHI_ONLY -> p.preferredCalendar == BirthdayCalendarBasis.SHAHANSHAHI
                    BirthdayFilter.GREGORIAN_ONLY -> p.preferredCalendar == BirthdayCalendarBasis.GREGORIAN
                }
                if (!filterMatch) return@filter false
                if (q.isEmpty()) return@filter true

                val haystack = listOf(
                    p.name,
                    p.relation.labelFa,
                    p.notes,
                    PersianFormat.formatShahanshahi(summary.birthShahanshahi),
                    PersianFormat.formatGregorianPersian(p.birthGregorian),
                    PersianFormat.formatGregorianEnglishShort(p.birthGregorian)
                ).joinToString(" ").let { PersianFormat.normalizeDigitsToAscii(it.lowercase()) }

                haystack.contains(q)
            }

            return when (sortMode) {
                BirthdaySort.SOONEST -> filtered.sortedWith(
                    compareBy<BirthdayOccurrenceSummary> { it.primaryDaysUntil }
                        .thenBy { it.person.name }
                )
                BirthdaySort.AGE_DESC -> filtered.sortedWith(
                    compareByDescending<BirthdayOccurrenceSummary> { it.completedYears }
                        .thenBy { it.primaryDaysUntil }
                )
                BirthdaySort.NAME -> filtered.sortedBy { it.person.name }
            }
        }
}

class ZadroozViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BirthdayRepository(application)
    private val _uiState = MutableStateFlow(ZadroozUiState())
    val uiState: StateFlow<ZadroozUiState> = _uiState.asStateFlow()

    init {
        val loaded = repository.load()
        val today = LocalDate.now()
        val todayShah = ShahanshahiCalendar.fromGregorian(today)
        val sampleEsfandGreg = ShahanshahiCalendar.toGregorian(ShahanshahiDate(todayShah.year, 12, 23))

        val summaries = loaded.people.map { BirthdayCalculator.summarize(it, today) }
        val matches = BirthdayCalculator.findSameDayMatches(summaries)

        _uiState.value = ZadroozUiState(
            todayGregorian = today,
            todayShahanshahi = todayShah,
            themeMode = loaded.themeMode,
            people = loaded.people,
            summaries = summaries,
            sameDayMatches = matches,
            converterShahYear = todayShah.year,
            converterShahMonth = 12,
            converterShahDay = 23,
            converterGregYear = sampleEsfandGreg.year,
            converterGregMonth = sampleEsfandGreg.monthValue,
            converterGregDay = sampleEsfandGreg.dayOfMonth,
            compareAShahYear = todayShah.year,
            compareAShahMonth = 12,
            compareAShahDay = 23,
            compareBGregYear = sampleEsfandGreg.year,
            compareBGregMonth = 3,
            compareBGregDay = 13
        )
    }

    fun refreshTodayIfNeeded() {
        val now = LocalDate.now()
        if (now != _uiState.value.todayGregorian) {
            recomputeWithPeople(_uiState.value.people, today = now)
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setFilter(filter: BirthdayFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun setSort(sort: BirthdaySort) {
        _uiState.update { it.copy(sortMode = sort) }
    }

    fun dismissSampleBanner() {
        _uiState.update { it.copy(bannerDismissed = true) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { state ->
            persist(state.people, mode)
            state.copy(themeMode = mode)
        }
    }

    fun upsertPerson(
        existingId: String?,
        name: String,
        birthGregorian: LocalDate,
        preferredCalendar: BirthdayCalendarBasis,
        leapDayPolicy: LeapDayPolicy,
        relation: RelationCategory,
        notes: String,
        avatarColorIndex: Int
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val currentPeople = _uiState.value.people.toMutableList()
        if (existingId == null) {
            currentPeople += BirthdayPerson(
                name = trimmedName,
                birthGregorian = birthGregorian,
                preferredCalendar = preferredCalendar,
                leapDayPolicy = leapDayPolicy,
                relation = relation,
                notes = notes.trim(),
                avatarColorIndex = avatarColorIndex
            )
        } else {
            val idx = currentPeople.indexOfFirst { it.id == existingId }
            if (idx >= 0) {
                currentPeople[idx] = currentPeople[idx].copy(
                    name = trimmedName,
                    birthGregorian = birthGregorian,
                    preferredCalendar = preferredCalendar,
                    leapDayPolicy = leapDayPolicy,
                    relation = relation,
                    notes = notes.trim(),
                    avatarColorIndex = avatarColorIndex
                )
            }
        }
        recomputeWithPeople(currentPeople)
    }

    fun deletePerson(id: String) {
        val updated = _uiState.value.people.filterNot { it.id == id }
        recomputeWithPeople(updated)
    }

    fun clearSampleOrAllPeople() {
        recomputeWithPeople(emptyList())
    }

    fun loadSamplePeople() {
        val existingIds = _uiState.value.people.map { it.id }.toSet()
        val samples = SampleBirthdays.create(_uiState.value.todayGregorian)
            .filterNot { it.id in existingIds }
        recomputeWithPeople(_uiState.value.people + samples)
    }

    fun exportJson(): String = BirthdayJsonCodec.encode(
        ZadroozStoragePayload(
            themeMode = _uiState.value.themeMode,
            sampleInitialized = true,
            people = _uiState.value.people
        )
    )

    fun importJson(rawJson: String): Result<Int> {
        return runCatching {
            val decoded = BirthdayJsonCodec.decode(rawJson)
            recomputeWithPeople(decoded.people)
            decoded.people.size
        }
    }

    // --- Converter Updates ---

    fun updateConverterFromShahanshahi(year: Int, month: Int, day: Int) {
        val safeYear = year.coerceIn(2450, 2680)
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = ShahanshahiCalendar.daysInShahanshahiMonth(safeYear, safeMonth)
        val safeDay = day.coerceIn(1, maxDay)
        val greg = ShahanshahiCalendar.toGregorian(ShahanshahiDate(safeYear, safeMonth, safeDay))

        _uiState.update {
            it.copy(
                converterShahYear = safeYear,
                converterShahMonth = safeMonth,
                converterShahDay = safeDay,
                converterGregYear = greg.year,
                converterGregMonth = greg.monthValue,
                converterGregDay = greg.dayOfMonth
            )
        }
    }

    fun updateConverterFromGregorian(year: Int, month: Int, day: Int) {
        val safeYear = year.coerceIn(1870, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = ShahanshahiCalendar.daysInGregorianMonth(safeYear, safeMonth)
        val safeDay = day.coerceIn(1, maxDay)
        val greg = LocalDate.of(safeYear, safeMonth, safeDay)
        val shah = ShahanshahiCalendar.fromGregorian(greg)

        _uiState.update {
            it.copy(
                converterShahYear = shah.year,
                converterShahMonth = shah.month,
                converterShahDay = shah.day,
                converterGregYear = safeYear,
                converterGregMonth = safeMonth,
                converterGregDay = safeDay
            )
        }
    }

    fun setConverterToToday() {
        val today = LocalDate.now()
        updateConverterFromGregorian(today.year, today.monthValue, today.dayOfMonth)
    }

    // --- Same-Day Equivalence Checker Updates ---

    fun updateCompareAShahanshahi(year: Int, month: Int, day: Int) {
        val safeYear = year.coerceIn(2450, 2680)
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = ShahanshahiCalendar.daysInShahanshahiMonth(safeYear, safeMonth)
        val safeDay = day.coerceIn(1, maxDay)
        _uiState.update {
            it.copy(
                compareAShahYear = safeYear,
                compareAShahMonth = safeMonth,
                compareAShahDay = safeDay
            )
        }
    }

    fun updateCompareBGregorian(year: Int, month: Int, day: Int) {
        val safeYear = year.coerceIn(1870, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = ShahanshahiCalendar.daysInGregorianMonth(safeYear, safeMonth)
        val safeDay = day.coerceIn(1, maxDay)
        _uiState.update {
            it.copy(
                compareBGregYear = safeYear,
                compareBGregMonth = safeMonth,
                compareBGregDay = safeDay
            )
        }
    }

    fun syncCompareBToA() {
        val greg = _uiState.value.compareADate
        updateCompareBGregorian(greg.year, greg.monthValue, greg.dayOfMonth)
    }

    private fun recomputeWithPeople(
        people: List<BirthdayPerson>,
        today: LocalDate = _uiState.value.todayGregorian
    ) {
        val todayShah = ShahanshahiCalendar.fromGregorian(today)
        val summaries = people.map { BirthdayCalculator.summarize(it, today) }
        val matches = BirthdayCalculator.findSameDayMatches(summaries)
        persist(people, _uiState.value.themeMode)
        _uiState.update {
            it.copy(
                todayGregorian = today,
                todayShahanshahi = todayShah,
                people = people,
                summaries = summaries,
                sameDayMatches = matches
            )
        }
    }

    private fun persist(people: List<BirthdayPerson>, themeMode: ThemeMode) {
        repository.save(
            ZadroozStoragePayload(
                themeMode = themeMode,
                sampleInitialized = true,
                people = people
            )
        )
    }
}
