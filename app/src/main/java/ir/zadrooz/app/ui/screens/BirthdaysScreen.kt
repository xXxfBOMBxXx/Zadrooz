package ir.zadrooz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.zadrooz.app.R
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayOccurrenceSummary
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.SameDayMatch
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.data.BirthdayFilter
import ir.zadrooz.app.data.BirthdaySort
import ir.zadrooz.app.data.ZadroozUiState
import ir.zadrooz.app.ui.components.PersonAvatar
import ir.zadrooz.app.ui.components.ShamsehOrnamentCanvas
import ir.zadrooz.app.ui.components.StatusPill
import ir.zadrooz.app.ui.theme.LocalZadroozPalette
import kotlin.math.abs

@Composable
fun BirthdaysScreen(
    uiState: ZadroozUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (BirthdayFilter) -> Unit,
    onSortChange: (BirthdaySort) -> Unit,
    onToggleCalendarSystem: () -> Unit,
    onDismissBanner: () -> Unit,
    onDismissCorruptedWarning: () -> Unit,
    onPersonClick: (BirthdayPerson) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    val visible = uiState.visibleSummaries
    val todaysBirthdays = remember(uiState.summaries) {
        uiState.summaries.filter { it.isTodayAnyCalendar }
    }
    val thisMonthCount = remember(uiState.summaries, uiState.todayShahanshahi) {
        uiState.summaries.count { it.birthShahanshahi.month == uiState.todayShahanshahi.month }
    }
    val leapShiftedCount = remember(uiState.summaries) {
        uiState.summaries.count { !it.isSameDayThisCycle }
    }
    val sameDayPeerCount = remember(uiState.sameDayMatches) {
        uiState.sameDayMatches.flatMap { listOf(it.personA.id, it.personB.id) }.toSet().size
    }
    val hasSamples = remember(uiState.people) {
        uiState.people.any { it.id.startsWith("sample-") }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgDeep),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.corruptedBackupWarning != null) {
            item(key = "corrupted-warning") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.roseContainer,
                    border = BorderStroke(1.dp, palette.rose.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = palette.rose,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.corruptedBackupWarning,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissCorruptedWarning, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "today-hero") {
            TodayHeroBanner(
                uiState = uiState,
                onToggleCalendarSystem = onToggleCalendarSystem
            )
        }

        item(key = "stats-strip") {
            StatsSummaryRow(
                totalCount = uiState.people.size,
                thisMonthCount = thisMonthCount,
                sameDayCount = sameDayPeerCount,
                leapShiftedCount = leapShiftedCount,
                onFilterClick = onFilterChange
            )
        }

        if (todaysBirthdays.isNotEmpty()) {
            item(key = "today-celebration") {
                TodayCelebrationCard(
                    celebrants = todaysBirthdays,
                    calendarSystem = uiState.calendarSystem,
                    onPersonClick = onPersonClick
                )
            }
        }

        if (uiState.sameDayMatches.isNotEmpty()) {
            item(key = "same-day-strip") {
                SameDayInsightCard(
                    matches = uiState.sameDayMatches,
                    onFilterSameDay = { onFilterChange(BirthdayFilter.SAME_DAY) }
                )
            }
        }

        if (hasSamples && !uiState.bannerDismissed) {
            item(key = "sample-tip") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.sapphireContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, palette.sapphire.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "برای آشنایی با جابه‌جایی کبیسه (۲۳ اسفند ⟷ ۱۳/۱۴ مارچ) و هم‌روزی، چند نمونه آماده شده؛ می‌توانید ویرایش یا حذفشان کنید.",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "search-sort") {
            SearchAndSortBar(
                query = uiState.searchQuery,
                sortMode = uiState.sortMode,
                onQueryChange = onSearchChange,
                onSortChange = onSortChange
            )
        }

        item(key = "filter-chips") {
            FilterChipsRow(
                activeFilter = uiState.activeFilter,
                onFilterChange = onFilterChange
            )
        }

        if (visible.isEmpty()) {
            item(key = "empty-state") {
                EmptyBirthdaysState(
                    hasAnyPeople = uiState.people.isNotEmpty(),
                    onResetFilter = {
                        onSearchChange("")
                        onFilterChange(BirthdayFilter.ALL)
                    },
                    onAddClick = onAddClick
                )
            }
        } else {
            items(visible, key = { it.person.id }) { summary ->
                val hasSameDayPeer = uiState.sameDayMatches.any {
                    it.personA.id == summary.person.id || it.personB.id == summary.person.id
                }
                BirthdayPersonCard(
                    summary = summary,
                    calendarSystem = uiState.calendarSystem,
                    hasSameDayPeer = hasSameDayPeer,
                    onClick = { onPersonClick(summary.person) }
                )
            }
        }
    }
}

@Composable
private fun TodayHeroBanner(
    uiState: ZadroozUiState,
    onToggleCalendarSystem: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    val shah = uiState.todayShahanshahi
    val greg = uiState.todayGregorian
    val calSystem = uiState.calendarSystem
    val isShahLeap = ShahanshahiCalendar.isShahanshahiLeapYear(shah.year)
    val season = PersianFormat.seasonOfShahanshahiMonth(shah.month)
    val otherSystem = if (calSystem == CalendarYearSystem.SHAHANSHAHI) {
        CalendarYearSystem.SOLAR_HIJRI
    } else {
        CalendarYearSystem.SHAHANSHAHI
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = palette.bgCard,
        border = BorderStroke(1.2.dp, palette.gold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            palette.bgCardElevated,
                            palette.bgCard,
                            palette.turquoiseContainer.copy(alpha = 0.55f)
                        )
                    )
                )
        ) {
            ShamsehOrnamentCanvas(
                accentColor = palette.gold,
                modifier = Modifier.matchParentSize()
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = calSystem.eraBadgeFa,
                        containerColor = palette.goldContainer,
                        contentColor = palette.gold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.bgCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleCalendarSystem)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "تغییر مبنای سال",
                                tint = palette.gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = PersianFormat.toPersianDigits(otherSystem.displayYear(shah.year)),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = PersianFormat.formatShahanshahi(shah, includeWeekday = true, calendarSystem = calSystem),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "معادل میلادی: ${PersianFormat.formatGregorianPersian(greg)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.sapphire,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${PersianFormat.formatGregorianEnglishShort(greg)} • معادل ${otherSystem.shortLabelFa}: ${PersianFormat.toPersianDigits(otherSystem.displayYear(shah.year))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                    StatusPill(
                        text = "$season • ${if (isShahLeap) "کبیسه" else "عادی"}",
                        containerColor = palette.turquoiseContainer,
                        contentColor = palette.turquoise
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsSummaryRow(
    totalCount: Int,
    thisMonthCount: Int,
    sameDayCount: Int,
    leapShiftedCount: Int,
    onFilterClick: (BirthdayFilter) -> Unit
) {
    val palette = LocalZadroozPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MiniStatCard(
            label = "کل تولدها",
            value = totalCount,
            accent = palette.turquoise,
            onClick = { onFilterClick(BirthdayFilter.ALL) },
            modifier = Modifier.weight(1f)
        )
        MiniStatCard(
            label = "این ماه",
            value = thisMonthCount,
            accent = palette.sapphire,
            onClick = { onFilterClick(BirthdayFilter.ALL) },
            modifier = Modifier.weight(1f)
        )
        MiniStatCard(
            label = "هم‌روزها",
            value = sameDayCount,
            accent = palette.gold,
            onClick = { onFilterClick(BirthdayFilter.SAME_DAY) },
            modifier = Modifier.weight(1f)
        )
        MiniStatCard(
            label = "کبیسه",
            value = leapShiftedCount,
            accent = palette.amber,
            onClick = { onFilterClick(BirthdayFilter.LEAP_SHIFTED) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.bgCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = PersianFormat.toPersianDigits(value),
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TodayCelebrationCard(
    celebrants: List<BirthdayOccurrenceSummary>,
    calendarSystem: CalendarYearSystem,
    onPersonClick: (BirthdayPerson) -> Unit
) {
    val palette = LocalZadroozPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.roseContainer,
        border = BorderStroke(1.dp, palette.rose.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Cake,
                    contentDescription = null,
                    tint = palette.rose,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "امروز جشن تولد داریم!",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.rose
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            celebrants.forEach { summary ->
                val basisNote = when {
                    summary.daysUntilShahanshahi == 0L && summary.daysUntilGregorian == 0L ->
                        "امروز هم‌زمان هم تولد شمسی و هم تولد میلادی اوست!"
                    summary.daysUntilShahanshahi == 0L ->
                        "امروز تولد شمسی (${PersianFormat.formatShahanshahi(summary.nextShahanshahiDate, calendarSystem = calendarSystem)}) اوست"
                    else ->
                        "امروز تولد میلادی (${PersianFormat.formatGregorianPersian(summary.nextGregorianDate)}) اوست"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgCard.copy(alpha = 0.9f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPersonClick(summary.person) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PersonAvatar(
                            name = summary.person.name,
                            colorIndex = summary.person.avatarColorIndex,
                            badgeEmoji = "🎂",
                            sizeDp = 44
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${summary.person.name} (${PersianFormat.toPersianDigits(summary.primaryTurningAge)} ساله شد)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = basisNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SameDayInsightCard(
    matches: List<SameDayMatch>,
    onFilterSameDay: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.goldContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onFilterSameDay)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✨ تولدهای هم‌روز (${PersianFormat.toPersianDigits(matches.size)} تطابق)",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.gold
                )
                Text(
                    text = "نمایش همه",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.gold,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            matches.take(2).forEach { match ->
                Text(
                    text = "• ${match.descriptionFa}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SearchAndSortBar(
    query: String,
    sortMode: BirthdaySort,
    onQueryChange: (String) -> Unit,
    onSortChange: (BirthdaySort) -> Unit
) {
    val palette = LocalZadroozPalette.current
    var sortExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text("جستجوی نام، ماه (مثلاً اسفند یا مارچ)...", maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textMuted)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = palette.textMuted
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.bgCard,
                unfocusedContainerColor = palette.bgCard,
                focusedBorderColor = palette.turquoise,
                unfocusedBorderColor = palette.borderSubtle,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                focusedPlaceholderColor = palette.textMuted,
                unfocusedPlaceholderColor = palette.textMuted
            ),
            modifier = Modifier.weight(1f)
        )

        Box {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { sortExpanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = stringResource(R.string.cd_sort),
                        tint = palette.gold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = sortMode.labelFa,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = { sortExpanded = false },
                containerColor = palette.bgCard
            ) {
                BirthdaySort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.labelFa,
                                color = if (option == sortMode) palette.turquoise else palette.textPrimary
                            )
                        },
                        onClick = {
                            onSortChange(option)
                            sortExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    activeFilter: BirthdayFilter,
    onFilterChange: (BirthdayFilter) -> Unit
) {
    val palette = LocalZadroozPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BirthdayFilter.entries.forEach { filter ->
            val selected = filter == activeFilter
            FilterChip(
                selected = selected,
                onClick = { onFilterChange(filter) },
                label = { Text(filter.labelFa, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.turquoiseContainer,
                    selectedLabelColor = palette.turquoise,
                    containerColor = palette.bgCard,
                    labelColor = palette.textSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = palette.borderSubtle,
                    selectedBorderColor = palette.turquoise.copy(alpha = 0.5f)
                )
            )
        }
    }
}

@Composable
private fun BirthdayPersonCard(
    summary: BirthdayOccurrenceSummary,
    calendarSystem: CalendarYearSystem,
    hasSameDayPeer: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    val person = summary.person

    val countdownBg = when {
        summary.isTodayAnyCalendar -> palette.roseContainer
        summary.primaryDaysUntil <= 14 -> palette.goldContainer
        else -> palette.turquoiseContainer
    }
    val countdownFg = when {
        summary.isTodayAnyCalendar -> palette.rose
        summary.primaryDaysUntil <= 14 -> palette.gold
        else -> palette.turquoise
    }

    val basisBadgeText = when (person.preferredCalendar) {
        BirthdayCalendarBasis.SHAHANSHAHI -> calendarSystem.shortLabelFa
        BirthdayCalendarBasis.GREGORIAN -> "میلادی"
        BirthdayCalendarBasis.BOTH -> "هر دو"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.bgCard,
        border = BorderStroke(
            width = if (summary.isTodayAnyCalendar) 1.5.dp else 1.dp,
            color = if (summary.isTodayAnyCalendar) palette.rose.copy(alpha = 0.6f) else palette.borderSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PersonAvatar(
                    name = person.name,
                    colorIndex = person.avatarColorIndex,
                    badgeEmoji = person.relation.emoji,
                    sizeDp = 50
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = person.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill(
                            text = basisBadgeText,
                            containerColor = palette.bgCardElevated,
                            contentColor = palette.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${person.relation.labelFa} • ${PersianFormat.toPersianDigits(summary.completedYears)} ساله (بعدی: ${PersianFormat.toPersianDigits(summary.primaryTurningAge)} سالگی)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = countdownBg,
                    border = BorderStroke(1.dp, countdownFg.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = PersianFormat.formatCountdown(summary.primaryDaysUntil),
                        color = countdownFg,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgCardElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "☀️ تولد ${calendarSystem.shortLabelFa}: ${PersianFormat.formatShahanshahi(summary.birthShahanshahi, calendarSystem = calendarSystem)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.turquoise,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🌍 تولد میلادی: ${PersianFormat.formatGregorianPersian(person.birthGregorian)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.sapphire,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = PersianFormat.formatGregorianEnglishShort(person.birthGregorian),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val solarNextLine =
                "شمسی بعدی: ${PersianFormat.formatShahanshahi(summary.nextShahanshahiDate, calendarSystem = calendarSystem)} ← ${PersianFormat.formatGregorianPersian(summary.nextShahanshahiAsGregorian)}"
            val gregNextLine =
                "میلادی بعدی: ${PersianFormat.formatGregorianPersian(summary.nextGregorianDate)} ← ${PersianFormat.formatShahanshahi(summary.nextGregorianAsShahanshahi, calendarSystem = calendarSystem)}"

            Text(
                text = solarNextLine,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary
            )
            if (person.preferredCalendar == BirthdayCalendarBasis.GREGORIAN || !summary.isSameDayThisCycle) {
                Text(
                    text = gregNextLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (summary.isSameDayThisCycle) {
                    StatusPill(
                        text = "✅ امسال هم‌روز هستند (۰ روز اختلاف)",
                        containerColor = palette.turquoiseContainer,
                        contentColor = palette.turquoise
                    )
                } else {
                    val absShift = abs(summary.leapShiftDays)
                    StatusPill(
                        text = "⚡ امسال ${PersianFormat.toPersianDigits(absShift)} روز اختلاف کبیسه",
                        containerColor = palette.amberContainer,
                        contentColor = palette.amber
                    )
                }
                if (hasSameDayPeer) {
                    StatusPill(
                        text = "👥 هم‌روز با دیگران",
                        containerColor = palette.goldContainer,
                        contentColor = palette.gold
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyBirthdaysState(
    hasAnyPeople: Boolean,
    onResetFilter: () -> Unit,
    onAddClick: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.bgCard,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "🎂", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (hasAnyPeople) "تولدی با این فیلتر پیدا نشد" else "هنوز تولدی ذخیره نشده است",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (hasAnyPeople) {
                    "فیلتر یا عبارت جستجو را تغییر دهید."
                } else {
                    "تولد دوستان و خانواده را به شمسی خورشیدی، شاهنشاهی یا میلادی اضافه کنید."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = if (hasAnyPeople) onResetFilter else onAddClick) {
                Text(
                    text = if (hasAnyPeople) stringResource(R.string.action_show_all) else stringResource(R.string.action_add_first),
                    color = palette.turquoise,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
