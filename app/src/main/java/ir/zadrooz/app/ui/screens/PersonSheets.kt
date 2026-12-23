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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.zadrooz.app.R
import ir.zadrooz.app.calendar.BirthdayCalculator
import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.CalendarYearSystem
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
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPersonSheet(
    editingPerson: BirthdayPerson?,
    allPeople: List<BirthdayPerson>,
    todayGregorian: LocalDate,
    calendarSystem: CalendarYearSystem,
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
    val personKey = editingPerson?.id ?: "new"

    val initialGreg = editingPerson?.birthGregorian ?: LocalDate.of(2000, 3, 13)
    val initialShah = ShahanshahiCalendar.fromGregorian(initialGreg)
    val todayShah = remember(todayGregorian) { ShahanshahiCalendar.fromGregorian(todayGregorian) }

    var name by rememberSaveable(personKey) { mutableStateOf(editingPerson?.name.orEmpty()) }
    var notes by rememberSaveable(personKey) { mutableStateOf(editingPerson?.notes.orEmpty()) }
    var relationName by rememberSaveable(personKey) {
        mutableStateOf((editingPerson?.relation ?: RelationCategory.FRIEND).name)
    }
    var preferredCalName by rememberSaveable(personKey) {
        mutableStateOf((editingPerson?.preferredCalendar ?: BirthdayCalendarBasis.SHAHANSHAHI).name)
    }
    var leapPolicyName by rememberSaveable(personKey) {
        mutableStateOf((editingPerson?.leapDayPolicy ?: LeapDayPolicy.BEFORE_DAY).name)
    }
    var avatarColorIndex by rememberSaveable(personKey) {
        mutableIntStateOf(editingPerson?.avatarColorIndex ?: (allPeople.size % palette.avatarGradients.size))
    }

    var inputByShahanshahi by rememberSaveable(personKey) {
        mutableStateOf(editingPerson?.preferredCalendar != BirthdayCalendarBasis.GREGORIAN)
    }
    var shahYear by rememberSaveable(personKey) { mutableIntStateOf(initialShah.year) }
    var shahMonth by rememberSaveable(personKey) { mutableIntStateOf(initialShah.month) }
    var shahDay by rememberSaveable(personKey) { mutableIntStateOf(initialShah.day) }

    var gregYear by rememberSaveable(personKey) { mutableIntStateOf(initialGreg.year) }
    var gregMonth by rememberSaveable(personKey) { mutableIntStateOf(initialGreg.monthValue) }
    var gregDay by rememberSaveable(personKey) { mutableIntStateOf(initialGreg.dayOfMonth) }

    val relation = RelationCategory.entries.firstOrNull { it.name == relationName } ?: RelationCategory.FRIEND
    val preferredCal = BirthdayCalendarBasis.entries.firstOrNull { it.name == preferredCalName } ?: BirthdayCalendarBasis.SHAHANSHAHI
    val leapPolicy = LeapDayPolicy.entries.firstOrNull { it.name == leapPolicyName } ?: LeapDayPolicy.BEFORE_DAY

    val currentShah = ShahanshahiDate(shahYear, shahMonth, shahDay)
    val currentGreg = LocalDate.of(gregYear, gregMonth, gregDay)
    val isFutureDate = currentGreg.isAfter(todayGregorian)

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
                .imePadding()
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
                                .size(34.dp)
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
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { relationName = cat.name }
                    ) {
                        Text(
                            text = "${cat.emoji} ${cat.labelFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.gold else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToggleChoiceBox(
                    text = "☀️ ورود به ${calendarSystem.shortLabelFa}",
                    selected = inputByShahanshahi,
                    accent = palette.turquoise,
                    container = palette.turquoiseContainer,
                    onClick = { inputByShahanshahi = true },
                    modifier = Modifier.weight(1f)
                )
                ToggleChoiceBox(
                    text = "🌍 ورود به میلادی",
                    selected = !inputByShahanshahi,
                    accent = palette.sapphire,
                    container = palette.sapphireContainer,
                    onClick = { inputByShahanshahi = false },
                    modifier = Modifier.weight(1f)
                )
            }

            if (inputByShahanshahi) {
                PersianCalendarDateSelector(
                    title = "تاریخ تولد ${calendarSystem.shortLabelFa}",
                    isShahanshahi = true,
                    year = shahYear,
                    month = shahMonth,
                    day = shahDay,
                    minYear = ShahanshahiCalendar.PICKER_MIN_SHAHANSHAHI_YEAR,
                    maxYear = todayShah.year,
                    accentColor = palette.turquoise,
                    accentContainer = palette.turquoiseContainer,
                    calendarSystem = calendarSystem,
                    onDateChanged = { y, m, d ->
                        val g = ShahanshahiCalendar.toGregorian(ShahanshahiDate(y, m, d))
                        val clampedG = if (g.isAfter(todayGregorian)) todayGregorian else g
                        val clampedS = ShahanshahiCalendar.fromGregorian(clampedG)
                        shahYear = clampedS.year
                        shahMonth = clampedS.month
                        shahDay = clampedS.day
                        gregYear = clampedG.year
                        gregMonth = clampedG.monthValue
                        gregDay = clampedG.dayOfMonth
                    }
                )
            } else {
                PersianCalendarDateSelector(
                    title = "تاریخ تولد میلادی",
                    isShahanshahi = false,
                    year = gregYear,
                    month = gregMonth,
                    day = gregDay,
                    minYear = ShahanshahiCalendar.PICKER_MIN_GREGORIAN_YEAR,
                    maxYear = todayGregorian.year,
                    accentColor = palette.sapphire,
                    accentContainer = palette.sapphireContainer,
                    calendarSystem = calendarSystem,
                    onDateChanged = { y, m, d ->
                        val g = LocalDate.of(y, m, d)
                        val clampedG = if (g.isAfter(todayGregorian)) todayGregorian else g
                        val s = ShahanshahiCalendar.fromGregorian(clampedG)
                        gregYear = clampedG.year
                        gregMonth = clampedG.monthValue
                        gregDay = clampedG.dayOfMonth
                        shahYear = s.year
                        shahMonth = s.month
                        shahDay = s.day
                    }
                )
            }

            if (isFutureDate) {
                Text(
                    text = "تاریخ تولد نمی‌تواند در آینده باشد.",
                    color = palette.rose,
                    style = MaterialTheme.typography.labelMedium
                )
            }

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
                        text = "☀️ ${PersianFormat.formatShahanshahi(currentShah, includeWeekday = true, calendarSystem = calendarSystem)}",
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
                    val label = if (basis == BirthdayCalendarBasis.SHAHANSHAHI) calendarSystem.shortLabelFa else basis.shortLabelFa
                    ToggleChoiceBox(
                        text = label,
                        selected = preferredCal == basis,
                        accent = palette.gold,
                        container = palette.goldContainer,
                        onClick = { preferredCalName = basis.name },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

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
                            onClick = { leapPolicyName = policy.name },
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
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel), color = palette.textMuted)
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
                    enabled = name.isNotBlank() && !isFutureDate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.turquoise,
                        contentColor = Color(0xFF061B1A)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (editingPerson == null) stringResource(R.string.action_save) else stringResource(R.string.action_save_changes),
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
    calendarSystem: CalendarYearSystem,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by rememberSaveable(person.id) { mutableStateOf(false) }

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
    val personMatches = remember(allSummaries, person, calendarSystem) {
        BirthdayCalculator.findSameDayMatches(allSummaries, calendarSystem).filter {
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
                        text = "☀️ ${PersianFormat.formatShahanshahi(summary.birthShahanshahi, includeWeekday = true, calendarSystem = calendarSystem)}",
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
                            "⚡ جابه‌جایی کبیسه در دوره پیش‌رو (${PersianFormat.toPersianDigits(abs(summary.leapShiftDays))} روز اختلاف)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (summary.isSameDayThisCycle) palette.turquoise else palette.amber
                    )
                    Text(
                        text = "• تولد ${calendarSystem.shortLabelFa}: ${PersianFormat.formatShahanshahi(summary.nextShahanshahiDate, calendarSystem = calendarSystem)} ← ${PersianFormat.formatGregorianPersian(summary.nextShahanshahiAsGregorian)} (${PersianFormat.formatCountdown(summary.daysUntilShahanshahi)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "• تولد میلادی: ${PersianFormat.formatGregorianPersian(summary.nextGregorianDate)} ← ${PersianFormat.formatShahanshahi(summary.nextGregorianAsShahanshahi, calendarSystem = calendarSystem)} (${PersianFormat.formatCountdown(summary.daysUntilGregorian)})",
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
                                    text = PersianFormat.formatShahanshahi(point.solarBirthday, calendarSystem = calendarSystem),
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
                    .padding(top = 6.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.dp, palette.rose),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = palette.rose, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_delete), color = palette.rose)
                }
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.turquoise,
                        contentColor = Color(0xFF061B1A)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_edit), fontWeight = FontWeight.Bold)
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
                    Text(stringResource(R.string.action_delete), color = palette.rose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textMuted)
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
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = if (selected) accent else palette.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
            )
        }
    }
}
