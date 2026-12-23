package ir.zadrooz.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.zadrooz.app.R
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.PersianFormat
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.ui.theme.LocalZadroozPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ShamsehOrnamentCanvas(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.14f
        val cy = size.height * 0.45f
        val outerR = size.minDimension * 0.62f
        val innerR = outerR * 0.46f
        val rays = 12
        val path = Path()
        for (i in 0 until rays * 2) {
            val angle = i * PI / rays
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            color = accentColor.copy(alpha = 0.10f)
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.14f),
            radius = innerR * 0.85f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.06f),
            radius = outerR * 1.15f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color = contentColor.copy(alpha = 0.25f)
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CalendarSystemSegmentedToggle(
    selectedSystem: CalendarYearSystem,
    onSelectSystem: (CalendarYearSystem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.bgCardElevated,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CalendarYearSystem.entries.forEach { system ->
                val selected = system == selectedSystem
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.goldContainer else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, palette.gold.copy(alpha = 0.7f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectSystem(system) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = system.shortLabelFa,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.gold else palette.textSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = system.exampleRangeFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) palette.gold.copy(alpha = 0.85f) else palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersonAvatar(
    name: String,
    colorIndex: Int,
    badgeEmoji: String? = null,
    sizeDp: Int = 52
) {
    val palette = LocalZadroozPalette.current
    val (start, end) = palette.avatarGradients[colorIndex % palette.avatarGradients.size]
    val initial = name.trim().firstOrNull()?.toString() ?: "ز"

    Box(contentAlignment = Alignment.BottomStart) {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(start, end)))
                .border(1.5.dp, palette.gold.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        if (badgeEmoji != null) {
            Surface(
                shape = CircleShape,
                color = palette.bgCard,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = badgeEmoji,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

/**
 * Ergonomic interactive date picker supporting Shahanshahi (2585), Solar Hijri (1405),
 * and Gregorian dates with +/- steppers and 1-tap grid pickers.
 */
@Composable
fun PersianCalendarDateSelector(
    title: String,
    isShahanshahi: Boolean,
    year: Int,
    month: Int,
    day: Int,
    minYear: Int,
    maxYear: Int,
    accentColor: Color,
    accentContainer: Color,
    calendarSystem: CalendarYearSystem = CalendarYearSystem.SHAHANSHAHI,
    onDateChanged: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    var showYearDialog by rememberSaveable(title) { mutableStateOf(false) }
    var showMonthDialog by rememberSaveable(title) { mutableStateOf(false) }
    var showDayDialog by rememberSaveable(title) { mutableStateOf(false) }

    val maxDays = if (isShahanshahi) {
        ShahanshahiCalendar.daysInShahanshahiMonth(year, month)
    } else {
        ShahanshahiCalendar.daysInGregorianMonth(year, month)
    }
    val safeDay = day.coerceIn(1, maxDays)

    val monthName = if (isShahanshahi) {
        PersianFormat.shahanshahiMonthName(month)
    } else {
        PersianFormat.gregorianMonthNameFa(month)
    }

    val isLeap = if (isShahanshahi) {
        ShahanshahiCalendar.isShahanshahiLeapYear(year)
    } else {
        ShahanshahiCalendar.isGregorianLeapYear(year)
    }

    val displayedYear = if (isShahanshahi) calendarSystem.displayYear(year) else year
    val yearLabel = if (isShahanshahi) calendarSystem.yearFieldLabel() else "سال میلادی"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.bgCardElevated,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = if (isLeap) "سال کبیسه" else "سال عادی",
                    containerColor = accentContainer,
                    contentColor = accentColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFieldBox(
                    label = "روز",
                    valueText = PersianFormat.toPersianDigits(safeDay),
                    accentColor = accentColor,
                    onClick = { showDayDialog = true },
                    modifier = Modifier.weight(0.85f)
                )
                DateFieldBox(
                    label = "ماه",
                    valueText = monthName,
                    accentColor = accentColor,
                    onClick = { showMonthDialog = true },
                    modifier = Modifier.weight(1.3f)
                )
                DateFieldBox(
                    label = yearLabel,
                    valueText = PersianFormat.toPersianDigits(displayedYear),
                    accentColor = accentColor,
                    onClick = { showYearDialog = true },
                    modifier = Modifier.weight(1.2f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepperMiniControl(
                    label = "روز",
                    onDecrement = {
                        val nextDay = if (safeDay <= 1) maxDays else safeDay - 1
                        onDateChanged(year, month, nextDay)
                    },
                    onIncrement = {
                        val nextDay = if (safeDay >= maxDays) 1 else safeDay + 1
                        onDateChanged(year, month, nextDay)
                    }
                )
                StepperMiniControl(
                    label = "سال",
                    onDecrement = {
                        val nextYear = (year - 1).coerceIn(minYear, maxYear)
                        val cap = if (isShahanshahi) {
                            ShahanshahiCalendar.daysInShahanshahiMonth(nextYear, month)
                        } else {
                            ShahanshahiCalendar.daysInGregorianMonth(nextYear, month)
                        }
                        onDateChanged(nextYear, month, safeDay.coerceAtMost(cap))
                    },
                    onIncrement = {
                        val nextYear = (year + 1).coerceIn(minYear, maxYear)
                        val cap = if (isShahanshahi) {
                            ShahanshahiCalendar.daysInShahanshahiMonth(nextYear, month)
                        } else {
                            ShahanshahiCalendar.daysInGregorianMonth(nextYear, month)
                        }
                        onDateChanged(nextYear, month, safeDay.coerceAtMost(cap))
                    }
                )
            }
        }
    }

    if (showYearDialog) {
        YearGridDialog(
            title = "انتخاب $yearLabel",
            years = (maxYear downTo minYear).toList(),
            selectedYear = year,
            formatYear = { yr ->
                PersianFormat.toPersianDigits(if (isShahanshahi) calendarSystem.displayYear(yr) else yr)
            },
            accentColor = accentColor,
            onDismiss = { showYearDialog = false },
            onSelect = { chosen ->
                val cap = if (isShahanshahi) {
                    ShahanshahiCalendar.daysInShahanshahiMonth(chosen, month)
                } else {
                    ShahanshahiCalendar.daysInGregorianMonth(chosen, month)
                }
                onDateChanged(chosen, month, safeDay.coerceAtMost(cap))
                showYearDialog = false
            }
        )
    }

    if (showMonthDialog) {
        MonthGridDialog(
            title = if (isShahanshahi) "انتخاب ماه شمسی" else "انتخاب ماه میلادی",
            months = if (isShahanshahi) PersianFormat.shahanshahiMonths else PersianFormat.gregorianMonthsPersian,
            selectedMonth = month,
            accentColor = accentColor,
            onDismiss = { showMonthDialog = false },
            onSelect = { chosenMonth ->
                val cap = if (isShahanshahi) {
                    ShahanshahiCalendar.daysInShahanshahiMonth(year, chosenMonth)
                } else {
                    ShahanshahiCalendar.daysInGregorianMonth(year, chosenMonth)
                }
                onDateChanged(year, chosenMonth, safeDay.coerceAtMost(cap))
                showMonthDialog = false
            }
        )
    }

    if (showDayDialog) {
        DayGridDialog(
            title = "انتخاب روز ($monthName)",
            maxDays = maxDays,
            selectedDay = safeDay,
            accentColor = accentColor,
            onDismiss = { showDayDialog = false },
            onSelect = { chosenDay ->
                onDateChanged(year, month, chosenDay)
                showDayDialog = false
            }
        )
    }
}

@Composable
private fun DateFieldBox(
    label: String,
    valueText: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalZadroozPalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = palette.bgCard,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StepperMiniControl(
    label: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val palette = LocalZadroozPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textMuted
        )
        IconButton(
            onClick = onDecrement,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "کم کردن $label",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onIncrement,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "افزودن $label",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun YearGridDialog(
    title: String,
    years: List<Int>,
    selectedYear: Int,
    formatYear: (Int) -> String,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val palette = LocalZadroozPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgCard,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.heightIn(max = 320.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(years) { yr ->
                    val selected = yr == selectedYear
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accentColor else palette.bgCardElevated,
                        border = BorderStroke(1.dp, if (selected) accentColor else palette.borderSubtle),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(yr) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = formatYear(yr),
                                color = if (selected) Color(0xFF081018) else palette.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = accentColor)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthGridDialog(
    title: String,
    months: List<String>,
    selectedMonth: Int,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val palette = LocalZadroozPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgCard,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 3
            ) {
                months.forEachIndexed { idx, name ->
                    val m = idx + 1
                    val selected = m == selectedMonth
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accentColor else palette.bgCardElevated,
                        border = BorderStroke(1.dp, if (selected) accentColor else palette.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth(0.30f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(m) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = name,
                                color = if (selected) Color(0xFF081018) else palette.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = accentColor)
            }
        }
    )
}

@Composable
private fun DayGridDialog(
    title: String,
    maxDays: Int,
    selectedDay: Int,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val palette = LocalZadroozPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgCard,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.heightIn(max = 280.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items((1..maxDays).toList()) { d ->
                    val selected = d == selectedDay
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accentColor else palette.bgCardElevated,
                        border = BorderStroke(1.dp, if (selected) accentColor else palette.borderSubtle),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(d) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = PersianFormat.toPersianDigits(d),
                                color = if (selected) Color(0xFF081018) else palette.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = accentColor)
            }
        }
    )
}
