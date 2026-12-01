package ir.zadrooz.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.data.ZadroozViewModel
import ir.zadrooz.app.ui.screens.AddEditPersonSheet
import ir.zadrooz.app.ui.screens.BirthdaysScreen
import ir.zadrooz.app.ui.screens.CalendarOverviewScreen
import ir.zadrooz.app.ui.screens.ConverterScreen
import ir.zadrooz.app.ui.screens.PersonDetailSheet
import ir.zadrooz.app.ui.theme.LocalZadroozPalette
import ir.zadrooz.app.ui.theme.ZadroozTheme

private data class ZadroozTab(
    val title: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ZadroozViewModel = viewModel()
            ZadroozApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZadroozApp(viewModel: ZadroozViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTodayIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ZadroozTheme(themeMode = uiState.themeMode) {
            val palette = LocalZadroozPalette.current
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            var showAddEditSheet by remember { mutableStateOf(false) }
            var editingPerson by remember { mutableStateOf<BirthdayPerson?>(null) }
            var detailPersonId by remember { mutableStateOf<String?>(null) }

            val detailPerson = remember(uiState.people, detailPersonId) {
                detailPersonId?.let { id -> uiState.people.firstOrNull { it.id == id } }
            }

            val tabs = remember {
                listOf(
                    ZadroozTab("تولدها", Icons.Rounded.Cake),
                    ZadroozTab("تبدیل و هم‌روزی", Icons.AutoMirrored.Rounded.CompareArrows),
                    ZadroozTab("تقویم و تنظیمات", Icons.Rounded.CalendarMonth)
                )
            }

            Scaffold(
                containerColor = palette.bgDeep,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = when (selectedTab) {
                                    0 -> "زادروز • تقویم تولد شاهنشاهی"
                                    1 -> "تبدیل تاریخ و هم‌روزی کبیسه"
                                    else -> "نمای سال و تنظیمات"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = palette.bgDeep
                        )
                    )
                },
                floatingActionButton = {
                    if (selectedTab == 0) {
                        FloatingActionButton(
                            onClick = {
                                editingPerson = null
                                showAddEditSheet = true
                            },
                            containerColor = palette.gold,
                            contentColor = Color(0xFF0A101E)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "افزودن تولد")
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = palette.bgCard) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.turquoise,
                                    selectedTextColor = palette.turquoise,
                                    indicatorColor = palette.turquoiseContainer,
                                    unselectedIconColor = palette.textMuted,
                                    unselectedTextColor = palette.textMuted
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val contentModifier = Modifier.padding(innerPadding)
                when (selectedTab) {
                    0 -> BirthdaysScreen(
                        uiState = uiState,
                        onSearchChange = viewModel::setSearchQuery,
                        onFilterChange = viewModel::setFilter,
                        onSortChange = viewModel::setSort,
                        onDismissBanner = viewModel::dismissSampleBanner,
                        onPersonClick = { detailPersonId = it.id },
                        onAddClick = {
                            editingPerson = null
                            showAddEditSheet = true
                        },
                        modifier = contentModifier
                    )

                    1 -> ConverterScreen(
                        uiState = uiState,
                        onUpdateFromShahanshahi = viewModel::updateConverterFromShahanshahi,
                        onUpdateFromGregorian = viewModel::updateConverterFromGregorian,
                        onSetToday = viewModel::setConverterToToday,
                        onUpdateCompareA = viewModel::updateCompareAShahanshahi,
                        onUpdateCompareB = viewModel::updateCompareBGregorian,
                        onSyncCompareBToA = viewModel::syncCompareBToA,
                        modifier = contentModifier
                    )

                    else -> CalendarOverviewScreen(
                        uiState = uiState,
                        onSelectTheme = viewModel::setThemeMode,
                        onPersonClick = { detailPersonId = it.id },
                        onExportJson = viewModel::exportJson,
                        onImportJson = viewModel::importJson,
                        onLoadSamples = viewModel::loadSamplePeople,
                        onClearAll = viewModel::clearSampleOrAllPeople,
                        modifier = contentModifier
                    )
                }
            }

            if (detailPerson != null) {
                PersonDetailSheet(
                    person = detailPerson,
                    allPeople = uiState.people,
                    todayGregorian = uiState.todayGregorian,
                    onDismiss = { detailPersonId = null },
                    onEdit = {
                        editingPerson = detailPerson
                        detailPersonId = null
                        showAddEditSheet = true
                    },
                    onDelete = {
                        viewModel.deletePerson(detailPerson.id)
                        detailPersonId = null
                    }
                )
            }

            if (showAddEditSheet) {
                AddEditPersonSheet(
                    editingPerson = editingPerson,
                    allPeople = uiState.people,
                    todayGregorian = uiState.todayGregorian,
                    onDismiss = {
                        showAddEditSheet = false
                        editingPerson = null
                    },
                    onSave = { existingId, name, birthGreg, prefCal, leapPolicy, relation, notes, colorIdx ->
                        viewModel.upsertPerson(
                            existingId = existingId,
                            name = name,
                            birthGregorian = birthGreg,
                            preferredCalendar = prefCal,
                            leapDayPolicy = leapPolicy,
                            relation = relation,
                            notes = notes,
                            avatarColorIndex = colorIdx
                        )
                        showAddEditSheet = false
                        editingPerson = null
                    }
                )
            }
        }
    }
}
