package ir.zadrooz.app

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.zadrooz.app.data.GoogleSignInManager
import ir.zadrooz.app.data.ZadroozViewModel
import ir.zadrooz.app.ui.screens.AddEditPersonSheet
import ir.zadrooz.app.ui.screens.BirthdaysScreen
import ir.zadrooz.app.ui.screens.CalendarOverviewScreen
import ir.zadrooz.app.ui.screens.ConverterScreen
import ir.zadrooz.app.ui.screens.PersonDetailSheet
import ir.zadrooz.app.ui.theme.LocalZadroozPalette
import ir.zadrooz.app.ui.theme.ZadroozTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime

private data class ZadroozTab(
    val titleRes: Int,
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTodayIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Automatically refresh "today" shortly after midnight if the app stays open overnight
    LaunchedEffect(uiState.todayGregorian) {
        while (true) {
            val now = LocalDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay().plusSeconds(2)
            val delayMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1000L)
            delay(delayMillis)
            viewModel.refreshTodayIfNeeded()
        }
    }

    val startGoogleSignIn: () -> Unit = {
        val activity = context as? Activity
        if (activity != null) {
            viewModel.setGoogleSignInLoading(true)
            scope.launch {
                val result = GoogleSignInManager.signIn(activity)
                viewModel.handleGoogleSignInResult(result)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ZadroozTheme(themeMode = uiState.themeMode) {
            val palette = LocalZadroozPalette.current
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            var showAddEditSheet by rememberSaveable { mutableStateOf(false) }
            var editingPersonId by rememberSaveable { mutableStateOf<String?>(null) }
            var detailPersonId by rememberSaveable { mutableStateOf<String?>(null) }

            val editingPerson = remember(uiState.people, editingPersonId) {
                editingPersonId?.let { id -> uiState.people.firstOrNull { it.id == id } }
            }
            val detailPerson = remember(uiState.people, detailPersonId) {
                detailPersonId?.let { id -> uiState.people.firstOrNull { it.id == id } }
            }

            val tabs = remember {
                listOf(
                    ZadroozTab(R.string.tab_birthdays, Icons.Rounded.Cake),
                    ZadroozTab(R.string.tab_converter, Icons.AutoMirrored.Rounded.CompareArrows),
                    ZadroozTab(R.string.tab_calendar_settings, Icons.Rounded.CalendarMonth)
                )
            }

            Scaffold(
                containerColor = palette.bgDeep,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = when (selectedTab) {
                                        0 -> "${stringResource(R.string.title_birthdays)} • ${uiState.calendarSystem.shortLabelFa}"
                                        1 -> stringResource(R.string.title_converter)
                                        else -> stringResource(R.string.title_calendar_settings)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { selectedTab = 2 },
                                modifier = Modifier.size(48.dp)
                            ) {
                                val account = uiState.googleAccount
                                if (account != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.turquoiseContainer,
                                        border = BorderStroke(1.dp, palette.turquoise),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = account.displayName.trim().firstOrNull()?.toString() ?: "G",
                                                color = palette.turquoise,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = stringResource(R.string.cd_google_account),
                                        tint = palette.gold
                                    )
                                }
                            }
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
                                editingPersonId = null
                                showAddEditSheet = true
                            },
                            containerColor = palette.gold,
                            contentColor = Color(0xFF0A101E)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_birthday)
                            )
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = palette.bgCard) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            val labelText = stringResource(tab.titleRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = labelText) },
                                label = { Text(labelText, style = MaterialTheme.typography.labelSmall) },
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
                Crossfade(targetState = selectedTab, label = "tab-transition") { tab ->
                    when (tab) {
                        0 -> BirthdaysScreen(
                            uiState = uiState,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setFilter,
                            onSortChange = viewModel::setSort,
                            onToggleCalendarSystem = viewModel::toggleCalendarSystem,
                            onDismissBanner = viewModel::dismissSampleBanner,
                            onDismissCorruptedWarning = viewModel::dismissCorruptedWarning,
                            onPersonClick = { detailPersonId = it.id },
                            onAddClick = {
                                editingPersonId = null
                                showAddEditSheet = true
                            },
                            modifier = contentModifier
                        )

                        1 -> ConverterScreen(
                            uiState = uiState,
                            onSelectCalendarSystem = viewModel::setCalendarSystem,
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
                            onSelectCalendarSystem = viewModel::setCalendarSystem,
                            onSetReminder = viewModel::setReminder,
                            onSignInGoogle = startGoogleSignIn,
                            onSignOutGoogle = viewModel::signOutGoogle,
                            onPersonClick = { detailPersonId = it.id },
                            onExportJson = viewModel::exportJson,
                            onImportJson = viewModel::importJson,
                            onLoadSamples = viewModel::loadSamplePeople,
                            onClearAll = viewModel::clearSampleOrAllPeople,
                            modifier = contentModifier
                        )
                    }
                }
            }

            if (detailPerson != null) {
                PersonDetailSheet(
                    person = detailPerson,
                    allPeople = uiState.people,
                    todayGregorian = uiState.todayGregorian,
                    calendarSystem = uiState.calendarSystem,
                    onDismiss = { detailPersonId = null },
                    onEdit = {
                        editingPersonId = detailPerson.id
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
                    calendarSystem = uiState.calendarSystem,
                    onDismiss = {
                        showAddEditSheet = false
                        editingPersonId = null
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
                        editingPersonId = null
                    }
                )
            }

            if (uiState.showGoogleSetupDialog) {
                AlertDialog(
                    onDismissRequest = viewModel::dismissGoogleSetupDialog,
                    containerColor = palette.bgCard,
                    title = {
                        Text(
                            text = stringResource(R.string.google_setup_title),
                            color = palette.textPrimary
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.google_setup_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = viewModel::dismissGoogleSetupDialog) {
                            Text(stringResource(R.string.action_close), color = palette.turquoise)
                        }
                    }
                )
            }
        }
    }
}
