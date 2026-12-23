package ir.zadrooz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.zadrooz.app.R
import ir.zadrooz.app.calendar.BirthdayCalculator
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import ir.zadrooz.app.data.ZadroozUiState
import ir.zadrooz.app.ui.components.CalendarSystemSegmentedToggle
import ir.zadrooz.app.ui.components.PersianCalendarDateSelector
import ir.zadrooz.app.ui.components.StatusPill
import ir.zadrooz.app.ui.theme.LocalZadroozPalette
import kotlin.math.abs

@Composable
fun ConverterScreen(
    uiState: ZadroozUiState,
    onSelectCalendarSystem: (CalendarYearSystem) -> Unit,
    onUpdateFromShahanshahi: (year: Int, month: Int, day: Int) -> Unit,
    onUpdateFromGregorian: (year: Int, month: Int, day: Int) -> Unit,
    onSetToday: () -> Unit,
    onUpdateCompareA: (year: Int, month: Int, day: Int) -> Unit,
    onUpdateCompareB: (year: Int, month: Int, day: Int) -> Unit,
    onSyncCompareBToA: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    var inputModeShahanshahi by rememberSaveable { mutableStateOf(true) }
    val calSystem = uiState.calendarSystem

    val selectedShah = uiState.converterShahanshahiDate
    val selectedGreg = uiState.converterGregorianDate
    val shiftForecast = remember(selectedGreg, selectedShah.year) {
        BirthdayCalculator.forecastMultiYearShifts(
            birthGregorian = selectedGreg,
            startShahanshahiYear = (selectedShah.year - 2).coerceAtLeast(ShahanshahiCalendar.PICKER_MIN_SHAHANSHAHI_YEAR),
            yearsCount = 10,
            leapDayPolicy = LeapDayPolicy.BEFORE_DAY
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgDeep),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "calendar-system-toggle") {
            CalendarSystemSegmentedToggle(
                selectedSystem = calSystem,
                onSelectSystem = onSelectCalendarSystem
            )
        }

        item(key = "converter-card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "تبدیل دوطرفه تاریخ",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${calSystem.shortLabelFa} (${PersianFormat.toPersianDigits(calSystem.displayYear(uiState.todayShahanshahi.year))}) ⟷ میلادی",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textMuted
                            )
                        }
                        TextButton(onClick = onSetToday) {
                            Text(stringResource(R.string.action_today), color = palette.gold, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DirectionButton(
                            text = "☀️ ورود ${calSystem.shortLabelFa}",
                            selected = inputModeShahanshahi,
                            accent = palette.turquoise,
                            container = palette.turquoiseContainer,
                            onClick = { inputModeShahanshahi = true },
                            modifier = Modifier.weight(1f)
                        )
                        DirectionButton(
                            text = "🌍 ورود میلادی",
                            selected = !inputModeShahanshahi,
                            accent = palette.sapphire,
                            container = palette.sapphireContainer,
                            onClick = { inputModeShahanshahi = false },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "آزمایش سریع جابه‌جایی ۲۳ اسفند (۱۳ / ۱۴ مارچ):",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2583, 2584, 2585, 2586).forEach { shYr ->
                            val g = ShahanshahiCalendar.toGregorian(ShahanshahiDate(shYr, 12, 23))
                            val active = selectedShah == ShahanshahiDate(shYr, 12, 23)
                            val displayYr = calSystem.displayYear(shYr)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) palette.goldContainer else palette.bgCardElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) palette.gold else palette.borderSubtle
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        inputModeShahanshahi = true
                                        onUpdateFromShahanshahi(shYr, 12, 23)
                                    }
                            ) {
                                Text(
                                    text = "۲۳ اسفند ${PersianFormat.toPersianDigits(displayYr)} (${PersianFormat.toPersianDigits(g.dayOfMonth)} مارچ)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) palette.gold else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (inputModeShahanshahi) {
                        PersianCalendarDateSelector(
                            title = "تاریخ ${calSystem.shortLabelFa} را وارد کنید",
                            isShahanshahi = true,
                            year = uiState.converterShahYear,
                            month = uiState.converterShahMonth,
                            day = uiState.converterShahDay,
                            minYear = ShahanshahiCalendar.PICKER_MIN_SHAHANSHAHI_YEAR,
                            maxYear = ShahanshahiCalendar.PICKER_MAX_SHAHANSHAHI_YEAR,
                            accentColor = palette.turquoise,
                            accentContainer = palette.turquoiseContainer,
                            calendarSystem = calSystem,
                            onDateChanged = onUpdateFromShahanshahi
                        )
                    } else {
                        PersianCalendarDateSelector(
                            title = "تاریخ میلادی را وارد کنید",
                            isShahanshahi = false,
                            year = uiState.converterGregYear,
                            month = uiState.converterGregMonth,
                            day = uiState.converterGregDay,
                            minYear = ShahanshahiCalendar.PICKER_MIN_GREGORIAN_YEAR,
                            maxYear = ShahanshahiCalendar.PICKER_MAX_GREGORIAN_YEAR,
                            accentColor = palette.sapphire,
                            accentContainer = palette.sapphireContainer,
                            calendarSystem = calSystem,
                            onDateChanged = onUpdateFromGregorian
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.bgCardElevated,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { inputModeShahanshahi = !inputModeShahanshahi }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = stringResource(R.string.cd_swap_direction),
                                    tint = palette.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تغییر جهت تبدیل",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.gold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val otherSystem = if (calSystem == CalendarYearSystem.SHAHANSHAHI) {
                        CalendarYearSystem.SOLAR_HIJRI
                    } else {
                        CalendarYearSystem.SHAHANSHAHI
                    }
                    val outputTitle = if (inputModeShahanshahi) "نتیجه دقیق میلادی" else "نتیجه دقیق ${calSystem.shortLabelFa}"
                    val outputAccent = if (inputModeShahanshahi) palette.sapphire else palette.turquoise
                    val outputContainer = if (inputModeShahanshahi) palette.sapphireContainer else palette.turquoiseContainer
                    val primaryResult = if (inputModeShahanshahi) {
                        PersianFormat.formatGregorianPersian(selectedGreg, includeWeekday = true)
                    } else {
                        PersianFormat.formatShahanshahi(selectedShah, includeWeekday = true, calendarSystem = calSystem)
                    }
                    val secondaryResult = if (inputModeShahanshahi) {
                        "${PersianFormat.formatGregorianEnglishShort(selectedGreg)} • معادل ${otherSystem.shortLabelFa}: ${PersianFormat.formatShahanshahi(selectedShah, calendarSystem = otherSystem)}"
                    } else {
                        "معادل ${otherSystem.shortLabelFa}: ${PersianFormat.formatShahanshahi(selectedShah, calendarSystem = otherSystem)} • ${PersianFormat.formatGregorianEnglishShort(selectedGreg)}"
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = outputContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, outputAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = outputTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = outputAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = primaryResult,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = secondaryResult,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        item(key = "same-day-checker") {
            SameDayComparisonCard(
                uiState = uiState,
                onUpdateCompareA = onUpdateCompareA,
                onUpdateCompareB = onUpdateCompareB,
                onSyncCompareBToA = onSyncCompareBToA
            )
        }

        item(key = "multi-year-shift") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "جدول تغییرات کبیسه برای ${PersianFormat.formatShahanshahiDayMonth(selectedShah.month, selectedShah.day)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ببینید چرا مثلاً ۲۳ اسفند در سالی روی ۱۳ مارچ و در سال دیگری روی ۱۴ مارچ می‌افتد:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    shiftForecast.forEach { point ->
                        val isCurrentFocus = point.shahanshahiYear == selectedShah.year
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrentFocus) palette.goldContainer.copy(alpha = 0.5f) else palette.bgCardElevated,
                            border = if (isCurrentFocus) BorderStroke(1.dp, palette.gold.copy(alpha = 0.55f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(
                                        text = PersianFormat.formatShahanshahi(point.solarBirthday, calendarSystem = calSystem),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrentFocus) FontWeight.Bold else FontWeight.Medium,
                                        color = palette.textPrimary
                                    )
                                    val leapNotes = buildList {
                                        if (point.isShahanshahiYearLeap) add("کبیسه شمسی (۳۰ اسفند)")
                                        if (point.isGregorianYearLeap) add("کبیسه میلادی (۲۹ فوریه)")
                                    }
                                    if (leapNotes.isNotEmpty()) {
                                        Text(
                                            text = leapNotes.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.gold
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1.1f),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = PersianFormat.formatGregorianPersian(point.solarFallsOnGregorian),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.sapphire,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val badgeText = if (point.isSameDay) {
                                        "✅ هم‌روز با تاریخ تولد"
                                    } else {
                                        val dir = if (point.shiftDays > 0) "+" else ""
                                        "⚡ ${PersianFormat.toPersianDigits("$dir${point.shiftDays}")} روز اختلاف"
                                    }
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (point.isSameDay) palette.turquoise else palette.amber
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionButton(
    text: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) container else palette.bgCardElevated,
        border = BorderStroke(1.dp, if (selected) accent else palette.borderSubtle),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = if (selected) accent else palette.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SameDayComparisonCard(
    uiState: ZadroozUiState,
    onUpdateCompareA: (year: Int, month: Int, day: Int) -> Unit,
    onUpdateCompareB: (year: Int, month: Int, day: Int) -> Unit,
    onSyncCompareBToA: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    val calSystem = uiState.calendarSystem
    val dateA = uiState.compareADate
    val dateB = uiState.compareBDate
    val diff = uiState.compareDayDifference
    val isSameDay = diff == 0L

    val matchingPeople = remember(uiState.people, dateA, dateB) {
        val shA = ShahanshahiCalendar.fromGregorian(dateA)
        uiState.people.filter { person ->
            val pSh = person.birthShahanshahi
            person.birthGregorian == dateA ||
                person.birthGregorian == dateB ||
                (pSh.month == shA.month && pSh.day == shA.day) ||
                (person.birthGregorian.monthValue == dateB.monthValue && person.birthGregorian.dayOfMonth == dateB.dayOfMonth)
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.bgCard,
        border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                    contentDescription = null,
                    tint = palette.gold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "بررسی هم‌روزی دو تاریخ (تطبیق شمسی و میلادی)",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "تشخیص می‌دهد دو تاریخ واردشده دقیقاً یک روز هستند یا نه",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PersianCalendarDateSelector(
                title = "تاریخ اول (${calSystem.shortLabelFa})",
                isShahanshahi = true,
                year = uiState.compareAShahYear,
                month = uiState.compareAShahMonth,
                day = uiState.compareAShahDay,
                minYear = ShahanshahiCalendar.PICKER_MIN_SHAHANSHAHI_YEAR,
                maxYear = ShahanshahiCalendar.PICKER_MAX_SHAHANSHAHI_YEAR,
                accentColor = palette.turquoise,
                accentContainer = palette.turquoiseContainer,
                calendarSystem = calSystem,
                onDateChanged = onUpdateCompareA
            )

            Spacer(modifier = Modifier.height(10.dp))

            PersianCalendarDateSelector(
                title = "تاریخ دوم (میلادی)",
                isShahanshahi = false,
                year = uiState.compareBGregYear,
                month = uiState.compareBGregMonth,
                day = uiState.compareBGregDay,
                minYear = ShahanshahiCalendar.PICKER_MIN_GREGORIAN_YEAR,
                maxYear = ShahanshahiCalendar.PICKER_MAX_GREGORIAN_YEAR,
                accentColor = palette.sapphire,
                accentContainer = palette.sapphireContainer,
                calendarSystem = calSystem,
                onDateChanged = onUpdateCompareB
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSameDay) palette.turquoiseContainer else palette.amberContainer,
                border = BorderStroke(
                    1.dp,
                    if (isSameDay) palette.turquoise.copy(alpha = 0.55f) else palette.amber.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isSameDay) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.turquoise,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (isSameDay) {
                                "این دو تاریخ دقیقاً در یک روز هستند و یکی حساب می‌شوند!"
                            } else {
                                "این دو تاریخ با هم ${PersianFormat.toPersianDigits(abs(diff))} روز اختلاف دارند"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSameDay) palette.turquoise else palette.amber
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val shA = ShahanshahiDate(uiState.compareAShahYear, uiState.compareAShahMonth, uiState.compareAShahDay)
                    val shB = ShahanshahiCalendar.fromGregorian(dateB)
                    Text(
                        text = "• ${PersianFormat.formatShahanshahi(shA, calendarSystem = calSystem)} دقیقاً برابر با ${PersianFormat.formatGregorianPersian(dateA)} است.\n" +
                            "• ${PersianFormat.formatGregorianPersian(dateB)} دقیقاً برابر با ${PersianFormat.formatShahanshahi(shB, calendarSystem = calSystem)} است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    if (!isSameDay) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onSyncCompareBToA,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.gold,
                                contentColor = Color(0xFF0B1020)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("هم‌تراز کردن تاریخ دوم با معادل دقیق", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (matchingPeople.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = palette.borderSubtle
                        )
                        Text(
                            text = "افراد مرتبط با این روز:",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        matchingPeople.forEach { p ->
                            StatusPill(
                                text = "${p.relation.emoji} ${p.name} (${PersianFormat.formatShahanshahiDayMonth(p.birthShahanshahi.month, p.birthShahanshahi.day)})",
                                containerColor = palette.bgCard,
                                contentColor = palette.textPrimary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
