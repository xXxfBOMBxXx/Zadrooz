package ir.zadrooz.app.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.zadrooz.app.calendar.BirthdayCalculator
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayOccurrenceSummary
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.SameDayMatch
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import ir.zadrooz.app.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Collator
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class BirthdayFilter(val labelFa: String) {
    ALL("همه"),
    SAME_DAY("هم‌روزها"),
    LEAP_SHIFTED("اختلاف کبیسه"),
    SHAHANSHAHI_ONLY("مبنای شمسی"),
    GREGORIAN_ONLY("مبنای میلادی")
}

enum class BirthdaySort(val labelFa: String) {
    SOONEST("نزدیک‌ترین تولد"),
    AGE_DESC("بزرگ‌ترین سن"),
    NAME("حروف الفبا")
}

data class ZadroozUiState(
    val isLoading: Boolean = true,
    val todayGregorian: LocalDate = LocalDate.now(),
    val todayShahanshahi: ShahanshahiDate = ShahanshahiCalendar.todayShahanshahi(),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val calendarSystem: CalendarYearSystem = CalendarYearSystem.SHAHANSHAHI,
    val sampleInitialized: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val googleAccount: GoogleAccountProfile? = null,
    val googleSignInLoading: Boolean = false,
    val googleSignInError: String? = null,
    val showGoogleSetupDialog: Boolean = false,
    val corruptedBackupWarning: String? = null,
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
            val q = PersianFormat.normalizeForSearch(searchQuery)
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
                    PersianFormat.formatShahanshahi(summary.birthShahanshahi, calendarSystem = CalendarYearSystem.SHAHANSHAHI),
                    PersianFormat.formatShahanshahi(summary.birthShahanshahi, calendarSystem = CalendarYearSystem.SOLAR_HIJRI),
                    PersianFormat.formatGregorianPersian(p.birthGregorian),
                    PersianFormat.formatGregorianEnglishShort(p.birthGregorian)
                ).joinToString(" ").let { PersianFormat.normalizeForSearch(it) }

                haystack.contains(q)
            }

            val persianCollator = Collator.getInstance(Locale.forLanguageTag("fa-IR")).apply {
                strength = Collator.SECONDARY
            }
            return when (sortMode) {
                BirthdaySort.SOONEST -> filtered.sortedWith(
                    compareBy<BirthdayOccurrenceSummary> { it.primaryDaysUntil }
                        .thenComparator { a, b -> persianCollator.compare(a.person.name, b.person.name) }
                )
                BirthdaySort.AGE_DESC -> filtered.sortedWith(
                    compareByDescending<BirthdayOccurrenceSummary> { it.completedYears }
                        .thenBy { it.primaryDaysUntil }
                )
                BirthdaySort.NAME -> filtered.sortedWith { a, b ->
                    persianCollator.compare(a.person.name, b.person.name)
                }
            }
        }
}

class ZadroozViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BirthdayRepository(application)
    private val accountPrefs = AccountPreferences(application)
    private val persistMutex = Mutex()
    private val _uiState = MutableStateFlow(ZadroozUiState())
    val uiState: StateFlow<ZadroozUiState> = _uiState.asStateFlow()

    private var converterModifiedByUser = false
    private var compareModifiedByUser = false

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadResult = repository.load()
            val loaded = loadResult.payload
            val savedAccount = accountPrefs.loadAccount()
            val today = LocalDate.now()
            val todayShah = ShahanshahiCalendar.fromGregorian(today)
            val sampleEsfandGreg = ShahanshahiCalendar.toGregorian(ShahanshahiDate(todayShah.year, 12, 23))

            val summaries = loaded.people.map { BirthdayCalculator.summarize(it, today) }
            val matches = BirthdayCalculator.findSameDayMatches(summaries, loaded.calendarSystem)

            _uiState.value = ZadroozUiState(
                isLoading = false,
                todayGregorian = today,
                todayShahanshahi = todayShah,
                themeMode = loaded.themeMode,
                calendarSystem = loaded.calendarSystem,
                sampleInitialized = loaded.sampleInitialized,
                reminderEnabled = loaded.reminderEnabled,
                reminderHour = loaded.reminderHour,
                reminderMinute = loaded.reminderMinute,
                googleAccount = savedAccount,
                corruptedBackupWarning = loadResult.loadErrorMessage,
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
    }

    fun refreshTodayIfNeeded() {
        val now = LocalDate.now()
        val current = _uiState.value
        if (now != current.todayGregorian) {
            val todayShah = ShahanshahiCalendar.fromGregorian(now)
            val summaries = current.people.map { BirthdayCalculator.summarize(it, now) }
            val matches = BirthdayCalculator.findSameDayMatches(summaries, current.calendarSystem)
            val sampleEsfandGreg = ShahanshahiCalendar.toGregorian(ShahanshahiDate(todayShah.year, 12, 23))

            _uiState.update { state ->
                var updated = state.copy(
                    todayGregorian = now,
                    todayShahanshahi = todayShah,
                    summaries = summaries,
                    sameDayMatches = matches
                )
                if (!converterModifiedByUser) {
                    updated = updated.copy(
                        converterShahYear = todayShah.year,
                        converterShahMonth = 12,
                        converterShahDay = 23,
                        converterGregYear = sampleEsfandGreg.year,
                        converterGregMonth = sampleEsfandGreg.monthValue,
                        converterGregDay = sampleEsfandGreg.dayOfMonth
                    )
                }
                if (!compareModifiedByUser) {
                    updated = updated.copy(
                        compareAShahYear = todayShah.year,
                        compareAShahMonth = 12,
                        compareAShahDay = 23,
                        compareBGregYear = sampleEsfandGreg.year,
                        compareBGregMonth = 3,
                        compareBGregDay = 13
                    )
                }
                updated
            }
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

    fun dismissCorruptedWarning() {
        _uiState.update { it.copy(corruptedBackupWarning = null) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        persistCurrentState()
    }

    fun setCalendarSystem(system: CalendarYearSystem) {
        _uiState.update { state ->
            val matches = BirthdayCalculator.findSameDayMatches(state.summaries, system)
            state.copy(calendarSystem = system, sameDayMatches = matches)
        }
        persistCurrentState()
    }

    fun toggleCalendarSystem() {
        val next = if (_uiState.value.calendarSystem == CalendarYearSystem.SHAHANSHAHI) {
            CalendarYearSystem.SOLAR_HIJRI
        } else {
            CalendarYearSystem.SHAHANSHAHI
        }
        setCalendarSystem(next)
    }

    fun setReminder(enabled: Boolean, hour: Int = _uiState.value.reminderHour, minute: Int = _uiState.value.reminderMinute) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        _uiState.update {
            it.copy(
                reminderEnabled = enabled,
                reminderHour = safeHour,
                reminderMinute = safeMinute
            )
        }
        val app = getApplication<Application>()
        if (enabled) {
            ReminderScheduler.scheduleDailyReminder(app, safeHour, safeMinute)
        } else {
            ReminderScheduler.cancelDailyReminder(app)
        }
        persistCurrentState()
    }

    // --- Google Sign-In ---

    fun setGoogleSignInLoading(loading: Boolean) {
        _uiState.update { it.copy(googleSignInLoading = loading, googleSignInError = null) }
    }

    fun handleGoogleSignInResult(result: GoogleSignInResult) {
        when (result) {
            is GoogleSignInResult.Success -> {
                accountPrefs.saveAccount(result.profile)
                _uiState.update {
                    it.copy(
                        googleAccount = result.profile,
                        googleSignInLoading = false,
                        googleSignInError = null
                    )
                }
            }
            GoogleSignInResult.Cancelled -> {
                _uiState.update { it.copy(googleSignInLoading = false) }
            }
            GoogleSignInResult.NotConfigured -> {
                _uiState.update {
                    it.copy(
                        googleSignInLoading = false,
                        showGoogleSetupDialog = true
                    )
                }
            }
            is GoogleSignInResult.Error -> {
                _uiState.update {
                    it.copy(
                        googleSignInLoading = false,
                        googleSignInError = result.messageFa
                    )
                }
            }
        }
    }

    fun dismissGoogleSetupDialog() {
        _uiState.update { it.copy(showGoogleSetupDialog = false) }
    }

    fun clearGoogleSignInError() {
        _uiState.update { it.copy(googleSignInError = null) }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            GoogleSignInManager.signOut(getApplication())
            accountPrefs.clearAccount()
            _uiState.update { it.copy(googleAccount = null, googleSignInError = null) }
        }
    }

    // --- Birthday CRUD ---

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
        if (birthGregorian.isAfter(_uiState.value.todayGregorian)) return
        if (!ShahanshahiCalendar.isValidGregorianDate(birthGregorian)) return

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

    fun exportJson(): String {
        val s = _uiState.value
        return BirthdayJsonCodec.encode(
            ZadroozStoragePayload(
                themeMode = s.themeMode,
                calendarSystem = s.calendarSystem,
                sampleInitialized = s.sampleInitialized,
                reminderEnabled = s.reminderEnabled,
                reminderHour = s.reminderHour,
                reminderMinute = s.reminderMinute,
                people = s.people
            )
        )
    }

    fun importJson(
        rawJson: String,
        merge: Boolean = false,
        restoreSettings: Boolean = true
    ): Result<ImportReport> {
        return runCatching {
            val report = BirthdayJsonCodec.decodeWithReport(rawJson)
            val decoded = report.payload
            val existing = _uiState.value.people

            val finalPeople = if (merge) {
                val map = LinkedHashMap<String, BirthdayPerson>(existing.size + decoded.people.size)
                existing.forEach { map[it.id] = it }
                decoded.people.forEach { map[it.id] = it }
                map.values.toList()
            } else {
                decoded.people
            }

            val nextTheme = if (restoreSettings) decoded.themeMode else _uiState.value.themeMode
            val nextCalendar = if (restoreSettings) decoded.calendarSystem else _uiState.value.calendarSystem
            val nextSampleInit = if (restoreSettings) decoded.sampleInitialized else _uiState.value.sampleInitialized

            val today = _uiState.value.todayGregorian
            val summaries = finalPeople.map { BirthdayCalculator.summarize(it, today) }
            val matches = BirthdayCalculator.findSameDayMatches(summaries, nextCalendar)

            _uiState.update {
                it.copy(
                    people = finalPeople,
                    summaries = summaries,
                    sameDayMatches = matches,
                    themeMode = nextTheme,
                    calendarSystem = nextCalendar,
                    sampleInitialized = nextSampleInit,
                    corruptedBackupWarning = null
                )
            }
            persistCurrentState()

            ImportReport(
                importedCount = decoded.people.size,
                addedOrUpdatedCount = decoded.people.size,
                skippedCount = report.skippedCount,
                merged = merge,
                restoredTheme = if (restoreSettings) decoded.themeMode else null,
                restoredCalendarSystem = if (restoreSettings) decoded.calendarSystem else null
            )
        }
    }

    // --- Converter Updates ---

    fun updateConverterFromShahanshahi(year: Int, month: Int, day: Int) {
        converterModifiedByUser = true
        val safeYear = year.coerceIn(
            ShahanshahiCalendar.PICKER_MIN_SHAHANSHAHI_YEAR,
            ShahanshahiCalendar.PICKER_MAX_SHAHANSHAHI_YEAR
        )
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
        converterModifiedByUser = true
        val safeYear = year.coerceIn(
            ShahanshahiCalendar.PICKER_MIN_GREGORIAN_YEAR,
            ShahanshahiCalendar.PICKER_MAX_GREGORIAN_YEAR
        )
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
        compareModifiedByUser = true
        val safeYear = year.coerceIn(
            ShahanshahiCalendar.PICKER_MIN_SHAHANSHAHI_YEAR,
            ShahanshahiCalendar.PICKER_MAX_SHAHANSHAHI_YEAR
        )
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
        compareModifiedByUser = true
        val safeYear = year.coerceIn(
            ShahanshahiCalendar.PICKER_MIN_GREGORIAN_YEAR,
            ShahanshahiCalendar.PICKER_MAX_GREGORIAN_YEAR
        )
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
        val calSystem = _uiState.value.calendarSystem
        val summaries = people.map { BirthdayCalculator.summarize(it, today) }
        val matches = BirthdayCalculator.findSameDayMatches(summaries, calSystem)
        _uiState.update {
            it.copy(
                todayGregorian = today,
                todayShahanshahi = todayShah,
                people = people,
                summaries = summaries,
                sameDayMatches = matches
            )
        }
        persistCurrentState()
    }

    private fun persistCurrentState() {
        val s = _uiState.value
        val payload = ZadroozStoragePayload(
            themeMode = s.themeMode,
            calendarSystem = s.calendarSystem,
            sampleInitialized = s.sampleInitialized,
            reminderEnabled = s.reminderEnabled,
            reminderHour = s.reminderHour,
            reminderMinute = s.reminderMinute,
            people = s.people
        )
        viewModelScope.launch(Dispatchers.IO) {
            persistMutex.withLock {
                repository.save(payload)
            }
        }
    }
}
