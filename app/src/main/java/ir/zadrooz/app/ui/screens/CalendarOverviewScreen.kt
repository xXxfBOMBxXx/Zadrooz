package ir.zadrooz.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.data.ThemeMode
import ir.zadrooz.app.data.ZadroozUiState
import ir.zadrooz.app.ui.components.StatusPill
import ir.zadrooz.app.ui.theme.LocalZadroozPalette

@Composable
fun CalendarOverviewScreen(
    uiState: ZadroozUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onPersonClick: (BirthdayPerson) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Result<Int>,
    onLoadSamples: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    val clipboard = LocalClipboardManager.current
    var showSolarMonths by remember { mutableStateOf(true) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }

    val groupedByMonth = remember(uiState.people, showSolarMonths) {
        (1..12).map { monthIdx ->
            val monthName = if (showSolarMonths) {
                PersianFormat.shahanshahiMonthName(monthIdx)
            } else {
                PersianFormat.gregorianMonthNameFa(monthIdx)
            }
            val peopleInMonth = uiState.people.filter { person ->
                if (showSolarMonths) person.birthShahanshahi.month == monthIdx
                else person.birthGregorian.monthValue == monthIdx
            }.sortedBy { person ->
                if (showSolarMonths) person.birthShahanshahi.day
                else person.birthGregorian.dayOfMonth
            }
            Triple(monthIdx, monthName, peopleInMonth)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgDeep),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Monthly Overview Card
        item(key = "monthly-overview") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "نمای ماهانه تولدها",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeChip(
                            text = "ماههای شاهنشاهی",
                            selected = showSolarMonths,
                            accent = palette.turquoise,
                            container = palette.turquoiseContainer,
                            onClick = { showSolarMonths = true },
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            text = "ماه‌های میلادی",
                            selected = !showSolarMonths,
                            accent = palette.sapphire,
                            container = palette.sapphireContainer,
                            onClick = { showSolarMonths = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    groupedByMonth.forEach { (monthIdx, monthName, peopleInMonth) ->
                        val isCurrentMonth = if (showSolarMonths) {
                            monthIdx == uiState.todayShahanshahi.month
                        } else {
                            monthIdx == uiState.todayGregorian.monthValue
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrentMonth) palette.goldContainer.copy(alpha = 0.45f) else palette.bgCardElevated,
                            border = if (isCurrentMonth) BorderStroke(1.dp, palette.gold.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isCurrentMonth) "$monthName (ماه جاری)" else monthName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrentMonth) palette.gold else palette.textPrimary
                                    )
                                    StatusPill(
                                        text = if (peopleInMonth.isEmpty()) "بدون تولد" else "${PersianFormat.toPersianDigits(peopleInMonth.size)} نفر",
                                        containerColor = if (peopleInMonth.isEmpty()) palette.bgCard else palette.turquoiseContainer,
                                        contentColor = if (peopleInMonth.isEmpty()) palette.textMuted else palette.turquoise
                                    )
                                }
                                if (peopleInMonth.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    peopleInMonth.forEach { p ->
                                        val dayNum = if (showSolarMonths) p.birthShahanshahi.day else p.birthGregorian.dayOfMonth
                                        val twin = if (showSolarMonths) {
                                            PersianFormat.formatGregorianPersian(p.birthGregorian)
                                        } else {
                                            PersianFormat.formatShahanshahi(p.birthShahanshahi)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onPersonClick(p) }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${p.relation.emoji} ${PersianFormat.toPersianDigits(dayNum)} $monthName — ${p.name}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = twin,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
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

        // Theme Picker Card
        item(key = "theme-settings") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "تم و ظاهر برنامه",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            ModeChip(
                                text = mode.labelFa,
                                selected = uiState.themeMode == mode,
                                accent = palette.gold,
                                container = palette.goldContainer,
                                onClick = { onSelectTheme(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Backup & Data Card
        item(key = "backup-data") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "پشتیبان‌گیری و مدیریت داده‌ها",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(onExportJson()))
                                statusFeedback = "فهرست تولدها در حافظه (کلیپ‌بورد) کپی شد."
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.turquoise,
                                contentColor = Color(0xFF061B1A)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("کپی پشتیبان JSON", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.sapphire),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("بازیابی JSON", color = palette.sapphire, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onLoadSamples()
                                statusFeedback = "نمونه‌های آموزشی اضافه شدند."
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.gold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("افزودن نمونه‌ها", color = palette.gold, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.rose),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("حذف همه تولدها", color = palette.rose, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (statusFeedback != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusFeedback!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.turquoise
                        )
                    }
                }
            }
        }

        // Shahanshahi Calendar Reference Card
        item(key = "shahanshahi-info") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCardElevated,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "درباره گاه‌شمار خورشیدی شاهنشاهی زادروز",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.gold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• سال شاهنشاهی همیشه ۱۱۸۰ سال از سال خورشیدی رایج جلوتر است (مثلاً ۱۴۰۵ برابر ۲۵۸۵ شاهنشاهی).\n" +
                            "• محاسبه کبیسه بر اساس الگوریتم دقیق نجومی ایران انجام می‌شود (سال ۲۵۸۳ کبیسه با ۳۰ اسفند بوده و سال کبیسه بعدی ۲۵۸۸ است).\n" +
                            "• هر تولد هم‌زمان به هر دو صورت شاهنشاهی و میلادی نگهداری می‌شود و جابه‌جایی ۱ روزه در سال‌های کبیسه (مثل ۲۳ اسفند بین ۱۳ و ۱۴ مارچ) به‌صورت خودکار محاسبه می‌گردد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        var importError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = palette.bgCard,
            title = { Text("بازیابی از پشتیبان JSON", color = palette.textPrimary) },
            text = {
                Column {
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = {
                            jsonInput = it
                            importError = null
                        },
                        label = { Text("متن JSON را اینجا جای‌گذاری کنید") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (importError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(importError!!, color = palette.rose, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val result = onImportJson(jsonInput)
                    if (result.isSuccess) {
                        statusFeedback = "${PersianFormat.toPersianDigits(result.getOrDefault(0))} تولد با موفقیت بازیابی شد."
                        showImportDialog = false
                    } else {
                        importError = "ساختار JSON معتبر نیست."
                    }
                }) {
                    Text("بازیابی", color = palette.turquoise)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("انصراف", color = palette.textMuted)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.bgCard,
            title = { Text("حذف تمام تولدها؟", color = palette.textPrimary) },
            text = { Text("تمام نام‌ها و تاریخ‌های تولد ذخیره‌شده پاک می‌شوند.", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    statusFeedback = "تمام تولدها پاک شدند."
                    showClearConfirm = false
                }) {
                    Text("حذف کامل", color = palette.rose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("انصراف", color = palette.textMuted)
                }
            }
        )
    }
}

@Composable
private fun ModeChip(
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
