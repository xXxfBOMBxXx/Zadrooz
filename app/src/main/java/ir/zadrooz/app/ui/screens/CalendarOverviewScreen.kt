package ir.zadrooz.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.zadrooz.app.R
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.data.ImportReport
import ir.zadrooz.app.data.ThemeMode
import ir.zadrooz.app.data.ZadroozUiState
import ir.zadrooz.app.notifications.ReminderScheduler
import ir.zadrooz.app.ui.components.CalendarSystemSegmentedToggle
import ir.zadrooz.app.ui.components.StatusPill
import ir.zadrooz.app.ui.theme.LocalZadroozPalette

@Composable
fun CalendarOverviewScreen(
    uiState: ZadroozUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectCalendarSystem: (CalendarYearSystem) -> Unit,
    onSetReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onPersonClick: (BirthdayPerson) -> Unit,
    onExportJson: () -> String,
    onImportJson: (rawJson: String, merge: Boolean, restoreSettings: Boolean) -> Result<ImportReport>,
    onLoadSamples: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val calSystem = uiState.calendarSystem

    var showSolarMonths by rememberSaveable { mutableStateOf(true) }
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingImportJson by rememberSaveable { mutableStateOf("") }
    var statusFeedback by rememberSaveable { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetReminder(true, uiState.reminderHour, uiState.reminderMinute)
            statusFeedback = "یادآور روزانه تولدها فعال شد."
        } else {
            statusFeedback = "مجوز اعلان داده نشد؛ می‌توانید از تنظیمات گوشی آن را فعال کنید."
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val res = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(onExportJson().toByteArray(Charsets.UTF_8))
                } ?: error("نمی‌توان فایل را باز کرد")
            }
            statusFeedback = if (res.isSuccess) {
                "فایل پشتیبان JSON با موفقیت ذخیره شد."
            } else {
                "خطا در ذخیره فایل: ${res.exceptionOrNull()?.message.orEmpty()}"
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("فایل قابل خواندن نیست")
            }
            if (res.isSuccess) {
                pendingImportJson = res.getOrThrow()
                showImportDialog = true
            } else {
                statusFeedback = "خطا در خواندن فایل: ${res.exceptionOrNull()?.message.orEmpty()}"
            }
        }
    }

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Google Sign-In Account Card
        item(key = "google-account") {
            GoogleAccountCard(
                uiState = uiState,
                onSignIn = onSignInGoogle,
                onSignOut = onSignOutGoogle
            )
        }

        // 2. Calendar System Selector (1400 Solar Hijri vs 2580 Shahanshahi)
        item(key = "calendar-system") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "انتخاب مبنای سال شمسی (۱۴۰۰ یا ۲۵۸۰)",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "مشخص کنید سال‌ها به صورت خورشیدی (مثلاً ۱۴۰۵) یا شاهنشاهی (مثلاً ۲۵۸۵) نمایش داده شوند.",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CalendarSystemSegmentedToggle(
                        selectedSystem = calSystem,
                        onSelectSystem = onSelectCalendarSystem
                    )
                }
            }
        }

        // 3. Birthday Reminders Card
        item(key = "reminders-card") {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (uiState.reminderEnabled) palette.turquoise else palette.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "یادآور و اعلان روزانه",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "اعلان خودکار در روز تولد هر فرد",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Switch(
                            checked = uiState.reminderEnabled,
                            onCheckedChange = { wantEnabled ->
                                if (wantEnabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetReminder(true, uiState.reminderHour, uiState.reminderMinute)
                                        statusFeedback = "یادآور روزانه تولدها فعال شد."
                                    }
                                } else {
                                    onSetReminder(false, uiState.reminderHour, uiState.reminderMinute)
                                    statusFeedback = "یادآور روزانه غیرفعال شد."
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF042F2E),
                                checkedTrackColor = palette.turquoise
                            )
                        )
                    }

                    if (uiState.reminderEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.bgCardElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ساعت اعلان:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val h = if (uiState.reminderHour <= 0) 23 else uiState.reminderHour - 1
                                            onSetReminder(true, h, uiState.reminderMinute)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "ساعت قبل", tint = palette.textSecondary)
                                    }
                                    Text(
                                        text = "${PersianFormat.toPersianDigits(uiState.reminderHour.toString().padStart(2, '0'))}:${PersianFormat.toPersianDigits(uiState.reminderMinute.toString().padStart(2, '0'))}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.turquoise,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = {
                                            val h = (uiState.reminderHour + 1) % 24
                                            onSetReminder(true, h, uiState.reminderMinute)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "ساعت بعد", tint = palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Theme Picker Card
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

        // 5. Backup & Restore Card (SAF File Picker + Clipboard Fallback)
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "اطلاعات محلی به‌صورت رمزگذاری‌شده روی گوشی نگهداری می‌شود و در پشتیبان‌گیری ابری خودکار قرار نمی‌گیرد.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                exportFileLauncher.launch("zadrooz-backup-${uiState.todayGregorian}.json")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.turquoise,
                                contentColor = Color(0xFF061B1A)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_export_file), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.sapphire),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, tint = palette.sapphire, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_import_file), color = palette.sapphire, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(onExportJson()))
                                statusFeedback = "فهرست تولدها در حافظه (کلیپ‌بورد) کپی شد."
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.action_copy_json), color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                pendingImportJson = ""
                                showImportDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.action_paste_json), color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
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
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("افزودن نمونه‌ها", color = palette.gold, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.rose),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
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

        // 6. Monthly Overview Card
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
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeChip(
                            text = "ماه‌های ${calSystem.shortLabelFa}",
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
                                            PersianFormat.formatShahanshahi(p.birthShahanshahi, calendarSystem = calSystem)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onPersonClick(p) }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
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

        // 7. Reference Card
        item(key = "shahanshahi-info") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgCardElevated,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "درباره گاه‌شمار خورشیدی و شاهنشاهی زادروز",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.gold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• می‌توانید در هر لحظه بین سال‌های خورشیدی (۱۴۰۵) و شاهنشاهی (۲۵۸۵) جابه‌جا شوید؛ اختلاف دقیق این دو تقویم همیشه ۱۱۸۰ سال است.\n" +
                            "• محاسبه کبیسه بر اساس الگوریتم دقیق نجومی ایران انجام می‌شود (سال ۱۴۰۳/۲۵۸۳ کبیسه با ۳۰ اسفند بوده و سال کبیسه بعدی ۱۴۰۸/۲۵۸۸ است).\n" +
                            "• هر تولد هم‌زمان به هر دو صورت شمسی و میلادی نگهداری می‌شود و جابه‌جایی ۱ روزه در سال‌های کبیسه به‌صورت خودکار محاسبه می‌گردد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }

    if (showImportDialog) {
        var jsonInput by rememberSaveable(pendingImportJson) { mutableStateOf(pendingImportJson) }
        var mergeMode by rememberSaveable { mutableStateOf(true) }
        var restoreSettings by rememberSaveable { mutableStateOf(true) }
        var importError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = palette.bgCard,
            title = { Text("بازیابی از پشتیبان JSON", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = {
                            jsonInput = it
                            importError = null
                        },
                        label = { Text("متن JSON") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeChip(
                            text = "ادغام با فعلی",
                            selected = mergeMode,
                            accent = palette.turquoise,
                            container = palette.turquoiseContainer,
                            onClick = { mergeMode = true },
                            modifier = Modifier.weight(1f)
                        )
                        ModeChip(
                            text = "جایگزینی کامل",
                            selected = !mergeMode,
                            accent = palette.rose,
                            container = palette.roseContainer,
                            onClick = { mergeMode = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "بازیابی تم و مبنای سال",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                        Switch(
                            checked = restoreSettings,
                            onCheckedChange = { restoreSettings = it }
                        )
                    }
                    if (importError != null) {
                        Text(importError!!, color = palette.rose, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val result = onImportJson(jsonInput, mergeMode, restoreSettings)
                    if (result.isSuccess) {
                        val report = result.getOrThrow()
                        val modeLabel = if (report.merged) "ادغام" else "بازیابی"
                        val skippedNote = if (report.skippedCount > 0) {
                            " (${PersianFormat.toPersianDigits(report.skippedCount)} رکورد نامعتبر رد شد)"
                        } else {
                            ""
                        }
                        statusFeedback = "${PersianFormat.toPersianDigits(report.importedCount)} تولد با موفقیت $modeLabel شد$skippedNote."
                        showImportDialog = false
                    } else {
                        importError = "ساختار JSON معتبر نیست: ${result.exceptionOrNull()?.message.orEmpty()}"
                    }
                }) {
                    Text(if (mergeMode) "ادغام" else "جایگزینی", color = palette.turquoise, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.textMuted)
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
                    Text(stringResource(R.string.action_cancel), color = palette.textMuted)
                }
            }
        )
    }
}

@Composable
private fun GoogleAccountCard(
    uiState: ZadroozUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    val account = uiState.googleAccount

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.bgCard,
        border = BorderStroke(
            1.dp,
            if (account != null) palette.turquoise.copy(alpha = 0.45f) else palette.borderSubtle
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (account != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.turquoiseContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = account.displayName.trim().firstOrNull()?.toString() ?: "G",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.turquoise,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = account.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.turquoise,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = account.email,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textMuted
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.rose.copy(alpha = 0.6f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.action_sign_out),
                            tint = palette.rose,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("خروج", color = palette.rose, style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = palette.gold,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حساب کاربری گوگل",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "برای اتصال حساب و شخصی‌سازی زادروز با گوگل وارد شوید",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onSignIn,
                    enabled = !uiState.googleSignInLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.bgCardElevated,
                        contentColor = palette.textPrimary
                    ),
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    if (uiState.googleSignInLoading) {
                        CircularProgressIndicator(
                            color = palette.turquoise,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("در حال اتصال به گوگل...")
                    } else {
                        Text(
                            text = "G  ",
                            color = palette.gold,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.action_sign_in_google),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (uiState.googleSignInError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.googleSignInError,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.rose
                )
            }
        }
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
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
            )
        }
    }
}
