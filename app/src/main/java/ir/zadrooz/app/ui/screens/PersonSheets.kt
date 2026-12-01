package ir.zadrooz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.zadrooz.app.calendar.BirthdayCalculator
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import ir.zadrooz.app.ui.components.PersianCalendarDateSelector
import ir.zadrooz.app.ui.components.PersonAvatar
import ir.zadrooz.app.ui.components.StatusPill
import ir.zadrooz.app.ui.theme.LocalZadroozPalette
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPersonSheet(
    editingPerson: BirthdayPerson?,
    allPeople: List<BirthdayPerson>,
    todayGregorian: LocalDate,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        birthGregorian: LocalDate,
        preferredCalendar: BirthdayCalendarBasis,
        leapDayPolicy: LeapDayPolicy,
        relation: RelationCategory,
        notes: String,
        avatarColorIndex: Int
    ) -> Unit
) {
    val palette = LocalZadroozPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialGreg = editingPerson?.birthGregorian ?: LocalDate.of(2000, 3, 13)
    val initialShah = ShahanshahiCalendar.fromGregorian(initialGreg)

    var name by remember(editingPerson) { mutableStateOf(editingPerson?.name.orEmpty()) }
    var notes by remember(editingPerson) { mutableStateOf(editingPerson?.notes.orEmpty()) }
    var relation by remember(editingPerson) { mutableStateOf(editingPerson?.relation ?: RelationCategory.FRIEND) }
    var preferredCal by remember(editingPerson) {
        mutableStateOf(editingPerson?.preferredCalendar ?: BirthdayCalendarBasis.SHAHANSHAHI)
    }
    var leapPolicy by remember(editingPerson) {
        mutableStateOf(editingPerson?.leapDayPolicy ?: LeapDayPolicy.BEFORE_DAY)
    }
    var avatarColorIndex by remember(editingPerson) {
        mutableIntStateOf(editingPerson?.avatarColorIndex ?: (allPeople.size % palette.avatarGradients.size))
    }

    var inputByShahanshahi by remember {
        mutableStateOf(editingPerson?.preferredCalendar != BirthdayCalendarBasis.GREGORIAN)
    }
    var shahYear by remember(editingPerson) { mutableIntStateOf(initialShah.year) }
    var shahMonth by remember(editingPerson) { mutableIntStateOf(initialShah.month) }
    var shahDay by remember(editingPerson) { mutableIntStateOf(initialShah.day) }

    var gregYear by remember(editingPerson) { mutableIntStateOf(initialGreg.year) }
    var gregMonth by remember(editingPerson) { mutableIntStateOf(initialGreg.monthValue) }
    var gregDay by remember(editingPerson) { mutableIntStateOf(initialGreg.dayOfMonth) }

    val currentShah = ShahanshahiDate(shahYear, shahMonth, shahDay)
    val currentGreg = LocalDate.of(gregYear, gregMonth, gregDay)

    val sameDayPeers = remember(currentGreg, allPeople, editingPerson) {
        allPeople.filter { p ->
            p.id != editingPerson?.id && (
                p.birthGregorian == currentGreg ||
                    (p.birthShahanshahi.month == currentShah.month && p.birthShahanshahi.day == currentShah.day) ||
                    (p.birthGregorian.monthValue == currentGreg.monthValue && p.birthGregorian.dayOfMonth == currentGreg.dayOfMonth)
                )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingPerson == null) "افزودن تولد جدید" else "ویرایش اطلاعات تولد",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("نام شخص") },
                placeholder = { Text("مثلاً سارا یا کیان") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.turquoise,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Avatar Color Dots + Relation Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("رنگ آواتار:", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    palette.avatarGradients.forEachIndexed { idx, (start, end) ->
                        val selected = idx == avatarColorIndex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(start, end)))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) palette.gold else palette.borderSubtle,
                                    shape = CircleShape
                                )
                                .clickable { avatarColorIndex = idx }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RelationCategory.entries.forEach { cat ->
                    val selected = cat == relation
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) palette.goldContainer else palette.bgCardElevated,
                        border = BorderStroke(1.dp, if (selected) palette.gold else palette.borderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { relation = cat }
                    ) {
                        Text(
                            text = "${cat.emoji} ${cat.labelFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.gold else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Input Calendar Mode Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToggleChoiceBox(
                    text = "☀️ ورود تاریخ به شمسی شاهنشاهی",
                    selected = inputByShahanshahi,
                    accent = palette.turquoise,
                    container = palette.turquoiseContainer,
                    onClick = { inputByShahanshahi = true },
                    modifier = Modifier.weight(1f)
                )
                ToggleChoiceBox(
                    text = "🌍 ورود تاریخ به میلادی",
                    selected = !inputByShahanshahi,
                    accent = palette.sapphire,
                    container = palette.sapphireContainer,
                    onClick = { inputByShahanshahi = false },
                    modifier = Modifier.weight(1f)
                )
            }

            if (inputByShahanshahi) {
                PersianCalendarDateSelector(
                    title = "تاریخ تولد شمسی شاهنشاهی",
                    isShahanshahi = true,
                    year = shahYear,
                    month = shahMonth,
                    day = shahDay,
                    minYear = 2480,
                    maxYear = ShahanshahiCalendar.fromGregorian(todayGregorian).year,
                    accentColor = palette.turquoise,
                    accentContainer = palette.turquoiseContainer,
                    onDateChanged = { y, m, d ->
                        shahYear = y
                        shahMonth = m
                        shahDay = d
                        val g = ShahanshahiCalendar.toGregorian(ShahanshahiDate(y, m, d))
                        gregYear = g.year
                        gregMonth = g.monthValue
                        gregDay = g.dayOfMonth
                    }
                )
            } else {
                PersianCalendarDateSelector(
                    title = "تاریخ تولد میلادی",
                    isShahanshahi = false,
                    year = gregYear,
                    month = gregMonth,
                    day = gregDay,
                    minYear = 1900,
                    maxYear = todayGregorian.year,
                    accentColor = palette.sapphire,
                    accentContainer = palette.sapphireContainer,
                    onDateChanged = { y, m, d ->
                        gregYear = y
                        gregMonth = m
                        gregDay = d
                        val s = ShahanshahiCalendar.fromGregorian(LocalDate.of(y, m, d))
                        shahYear = s.year
                        shahMonth = s.month
                        shahDay = s.day
                    }
                )
            }

            // Live Twin Preview Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgCardElevated,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "هر دو معادل با هم ذخیره می‌شوند:",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.gold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "☀️ ${PersianFormat.formatShahanshahi(currentShah, includeWeekday = true)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.turquoise
                    )
                    Text(
                        text = "🌍 ${PersianFormat.formatGregorianPersian(currentGreg)} (${PersianFormat.formatGregorianEnglishShort(currentGreg)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.sapphire
                    )
                    if (sameDayPeers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(
                            text = "✨ هم‌روز با: ${sameDayPeers.joinToString("، ") { it.name }}",
                            containerColor = palette.goldContainer,
                            contentColor = palette.gold
                        )
                    }
                }
            }

            // Preferred Calendar Basis
            Text(
                text = "مبنای اصلی یادآوری و شمارش معکوس:",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BirthdayCalendarBasis.entries.forEach { basis ->
                    ToggleChoiceBox(
                        text = basis.shortLabelFa,
                        selected = preferredCal == basis,
                        accent = palette.gold,
                        container = palette.goldContainer,
                        onClick = { preferredCal = basis },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Leap-Day Policy (shown prominently if born on 30 Esfand or 29 Feb)
            if ((shahMonth == 12 && shahDay == 30) || (gregMonth == 2 && gregDay == 29)) {
                Text(
                    text = "تولد در روز کبیسه (۳۰ اسفند / ۲۹ فوریه) — در سال غیرکبیسه:",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.amber
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LeapDayPolicy.entries.forEach { policy ->
                        ToggleChoiceBox(
                            text = policy.labelFa,
                            selected = leapPolicy == policy,
                            accent = palette.amber,
                            container = palette.amberContainer,
                            onClick = { leapPolicy = policy },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("یادداشت (اختیاری)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.turquoise,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("انصراف", color = palette.textMuted)
                }
                Button(
                    onClick = {
                        onSave(
                            editingPerson?.id,
                            name,
                            currentGreg,
                            preferredCal,
                            leapPolicy,
                            relation,
                            notes,
                            avatarColorIndex
                        )
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.turquoise,
                        contentColor = Color(0xFF061B1A)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(
                        text = if (editingPerson == null) "ذخیره تولد" else "ذخیره تغییرات",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailSheet(
    person: BirthdayPerson,
    allPeople: List<BirthdayPerson>,
    todayGregorian: LocalDate,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val summary = remember(person, todayGregorian) {
        BirthdayCalculator.summarize(person, todayGregorian)
    }
    val daysLived = remember(person, todayGregorian) {
        ChronoUnit.DAYS.between(person.birthGregorian, todayGregorian).coerceAtLeast(0)
    }
    val forecast = remember(person, summary) {
        BirthdayCalculator.forecastMultiYearShifts(
            birthGregorian = person.birthGregorian,
            startShahanshahiYear = summary.nextShahanshahiDate.year,
            yearsCount = 10,
            leapDayPolicy = person.leapDayPolicy
        )
    }
    val allSummaries = remember(allPeople, todayGregorian) {
        allPeople.map { BirthdayCalculator.summarize(it, todayGregorian) }
    }
    val personMatches = remember(allSummaries, person) {
        BirthdayCalculator.findSameDayMatches(allSummaries).filter {
            it.personA.id == person.id || it.personB.id == person.id
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PersonAvatar(
                    name = person.name,
                    colorIndex = person.avatarColorIndex,
                    badgeEmoji = person.relation.emoji,
                    sizeDp = 58
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${person.relation.labelFa} • ${PersianFormat.toPersianDigits(summary.completedYears)} سال و ${PersianFormat.toPersianDigits(daysLived)} روز زندگی",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted
                    )
                }
            }

            // Birth Identity Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.bgCardElevated,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "شناسه یکتای روز تولد",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.gold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "☀️ ${PersianFormat.formatShahanshahi(summary.birthShahanshahi, includeWeekday = true)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.turquoise
                    )
                    Text(
                        text = "🌍 ${PersianFormat.formatGregorianPersian(person.birthGregorian)} (${PersianFormat.formatGregorianEnglishShort(person.birthGregorian)})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.sapphire
                    )
                    Text(
                        text = "این دو تاریخ دقیقاً یک روز یکسان در زمان تولد هستند.",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                }
            }

            // Upcoming Cycle Comparison
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (summary.isSameDayThisCycle) palette.turquoiseContainer else palette.amberContainer,
                border = BorderStroke(
                    1.dp,
                    if (summary.isSameDayThisCycle) palette.turquoise.copy(alpha = 0.5f) else palette.amber.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (summary.isSameDayThisCycle) {
                            "✅ در دوره پیش‌رو هر دو تقویم دقیقاً در یک روز می‌افتند"
                        } else {
                            "⚡ جابه‌جایی کبیسه در دوره پیش‌رو (${PersianFormat.toPersianDigits(kotlin.math.abs(summary.leapShiftDays))} روز اختلاف)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (summary.isSameDayThisCycle) palette.turquoise else palette.amber
                    )
                    Text(
                        text = "• تولد شمسی شاهنشاهی: ${PersianFormat.formatShahanshahi(summary.nextShahanshahiDate)} ← ${PersianFormat.formatGregorianPersian(summary.nextShahanshahiAsGregorian)} (${PersianFormat.formatCountdown(summary.daysUntilShahanshahi)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "• تولد میلادی: ${PersianFormat.formatGregorianPersian(summary.nextGregorianDate)} ← ${PersianFormat.formatShahanshahi(summary.nextGregorianAsShahanshahi)} (${PersianFormat.formatCountdown(summary.daysUntilGregorian)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }

            if (person.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgCardElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "یادداشت: ${person.notes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (personMatches.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.goldContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "👥 هم‌روزهای ${person.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.gold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        personMatches.forEach { m ->
                            Text(
                                text = "• ${m.descriptionFa}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // 10-Year Leap Shift Forecast
            Text(
                text = "پیش‌بینی ۱۰ سال آینده (هم‌زمانی یا جابه‌جایی ۱ روزه):",
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                forecast.forEach { point ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.bgCardElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = PersianFormat.formatShahanshahi(point.solarBirthday),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                if (point.isShahanshahiYearLeap || point.isGregorianYearLeap) {
                                    val note = buildList {
                                        if (point.isShahanshahiYearLeap) add("کبیسه شمسی")
                                        if (point.isGregorianYearLeap) add("کبیسه میلادی")
                                    }.joinToString(" • ")
                                    Text(note, style = MaterialTheme.typography.labelSmall, color = palette.gold)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = PersianFormat.formatGregorianPersian(point.solarFallsOnGregorian),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.sapphire
                                )
                                Text(
                                    text = if (point.isSameDay) "✅ هم‌روز" else "⚡ ${PersianFormat.toPersianDigits(point.shiftDays)} روز اختلاف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (point.isSameDay) palette.turquoise else palette.amber
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.dp, palette.rose),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = palette.rose, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حذف", color = palette.rose)
                }
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.turquoise,
                        contentColor = Color(0xFF061B1A)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ویرایش", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.bgCard,
            title = { Text("حذف تولد ${person.name}؟", color = palette.textPrimary) },
            text = { Text("این مورد از فهرست تولدها حذف خواهد شد.", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("حذف", color = palette.rose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("انصراف", color = palette.textMuted)
                }
            }
        )
    }
}

@Composable
private fun ToggleChoiceBox(
    text: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) container else palette.bgCardElevated,
        border = BorderStroke(1.dp, if (selected) accent else palette.borderSubtle),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = if (selected) accent else palette.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        )
    }
}
