package com.mumoney.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mumoney.app.data.DetailMode
import com.mumoney.app.data.Entry
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.TransactionTemplate
import com.mumoney.app.ui.components.LedgerSwitcherSheet
import com.mumoney.app.ui.screens.EntryScreen
import com.mumoney.app.ui.screens.EntryPrefill
import com.mumoney.app.ui.screens.HomeScreen
import com.mumoney.app.ui.screens.LedgerEditorSheet
import com.mumoney.app.ui.screens.LedgersScreen
import com.mumoney.app.ui.screens.SettingsScreen
import com.mumoney.app.ui.screens.StatsScreen
import com.mumoney.app.ui.screens.TemplatesDialog
import java.time.LocalDate

private enum class MainTab(val label: String, val icon: ImageVector) {
    DETAILS("明细", Icons.Rounded.ReceiptLong),
    STATS("统计", Icons.Rounded.PieChart),
    LEDGERS("账本", Icons.Rounded.AccountBalanceWallet),
    SETTINGS("设置", Icons.Rounded.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuMoneyApp(viewModel: AppViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showEntry by rememberSaveable { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<Entry?>(null) }
    var entryDefaultDate by remember { mutableStateOf<LocalDate?>(null) }
    var entryPrefill by remember { mutableStateOf<EntryPrefill?>(null) }
    var entryLedgerId by remember { mutableStateOf<Long?>(null) }
    var showTemplateManager by rememberSaveable { mutableStateOf(false) }
    var showLedgerSwitcher by rememberSaveable { mutableStateOf(false) }
    var showLedgerEditor by rememberSaveable { mutableStateOf(false) }
    var editingLedgerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingLedger by remember { mutableStateOf<Ledger?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshDueTemplates()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (state.loading && state.ledgers.isEmpty()) {
        LoadingScreen()
        return
    }

    val selectedTab = MainTab.entries[selectedTabIndex.coerceIn(0, MainTab.entries.lastIndex)]
    val activeLedger = state.activeLedger

    fun openTemplateEntry(template: TransactionTemplate) {
        val contextualDate = LocalDate.now()
        editingEntry = null
        entryDefaultDate = if (selectedTab == MainTab.DETAILS && state.detailMode != DetailMode.MONTH) {
            state.selectedDate
        } else {
            contextualDate
        }
        entryPrefill = EntryPrefill(
            type = template.type,
            amountCents = template.amountCents,
            categoryId = template.categoryId,
            note = template.note.ifBlank { template.name },
        )
        entryLedgerId = template.ledgerId
        viewModel.selectLedger(template.ledgerId)
        showEntry = true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            MainBottomBar(
                selected = selectedTab,
                onSelected = { selectedTabIndex = it.ordinal },
            )
        },
        floatingActionButton = {
            if (activeLedger != null && selectedTab != MainTab.SETTINGS) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingEntry = null
                        entryPrefill = null
                        entryLedgerId = null
                        entryDefaultDate = if (selectedTab == MainTab.DETAILS && state.detailMode != DetailMode.MONTH) {
                            state.selectedDate
                        } else {
                            null
                        }
                        showEntry = true
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(21.dp),
                        )
                    },
                    text = { Text("记一笔") },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        when (selectedTab) {
            MainTab.DETAILS -> HomeScreen(
                state = state,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onModeSelected = viewModel::setDetailMode,
                onPreviousDay = viewModel::previousDay,
                onNextDay = viewModel::nextDay,
                onPreviousWeek = viewModel::previousWeek,
                onNextWeek = viewModel::nextWeek,
                onDateSelected = { date -> viewModel.selectDate(date) },
                onWeekDateSelected = { date -> viewModel.selectDate(date, DetailMode.WEEK) },
                onLedgerClick = { showLedgerSwitcher = true },
                onEntryClick = { entry ->
                    editingEntry = entry
                    entryPrefill = null
                    entryLedgerId = null
                    entryDefaultDate = null
                    showEntry = true
                },
                onAddClick = {
                    editingEntry = null
                    entryPrefill = null
                    entryLedgerId = null
                    entryDefaultDate = if (state.detailMode != DetailMode.MONTH) state.selectedDate else null
                    showEntry = true
                },
                onManageTemplates = {
                    showTemplateManager = true
                },
                modifier = Modifier.padding(innerPadding),
            )

            MainTab.STATS -> StatsScreen(
                state = state,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onLedgerClick = { showLedgerSwitcher = true },
                modifier = Modifier.padding(innerPadding),
            )

            MainTab.LEDGERS -> LedgersScreen(
                state = state,
                onOpenLedger = { ledger ->
                    viewModel.selectLedger(ledger.id)
                    selectedTabIndex = MainTab.DETAILS.ordinal
                },
                onAddLedger = {
                    editingLedgerId = null
                    showLedgerEditor = true
                },
                onEditLedger = { ledger ->
                    editingLedgerId = ledger.id
                    showLedgerEditor = true
                },
                onDeleteLedger = { ledger -> deletingLedger = ledger },
                modifier = Modifier.padding(innerPadding),
            )

            MainTab.SETTINGS -> SettingsScreen(
                state = state,
                onAppearanceSelected = viewModel::setAppearanceMode,
                onExportBackup = viewModel::exportBackup,
                onInspectBackup = viewModel::inspectBackup,
                onUnlockImport = viewModel::unlockPendingImport,
                onConfirmImport = viewModel::confirmPendingImport,
                onCancelImport = viewModel::cancelPendingImport,
                onManageTemplates = {
                    showTemplateManager = true
                },
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (showLedgerSwitcher) {
        LedgerSwitcherSheet(
            ledgers = state.ledgers,
            activeLedgerId = state.activeLedgerId,
            onSelect = { ledger ->
                viewModel.selectLedger(ledger.id)
                showLedgerSwitcher = false
            },
            onManage = {
                showLedgerSwitcher = false
                selectedTabIndex = MainTab.LEDGERS.ordinal
            },
            onDismiss = { showLedgerSwitcher = false },
        )
    }

    if (showLedgerEditor) {
        val target = editingLedgerId?.let(state::ledger)
        LedgerEditorSheet(
            existing = target,
            onDismiss = {
                showLedgerEditor = false
                editingLedgerId = null
            },
            onSave = { name, currency, colorIndex, callback ->
                if (target == null) {
                    viewModel.addLedger(name, currency, colorIndex, callback)
                } else {
                    viewModel.updateLedger(target.id, name, target.currency, colorIndex, callback)
                }
            },
        )
    }

    deletingLedger?.let { ledger ->
        AlertDialog(
            onDismissRequest = { deletingLedger = null },
            title = { Text("删除「${ledger.name}」？") },
            text = { Text("这本账里的所有账目和记账模板会一并删除，且无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = ledger.name
                        deletingLedger = null
                        viewModel.deleteLedger(ledger.id) { success ->
                            if (success) viewModel.showMessage("已删除「$name」")
                        }
                    },
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingLedger = null }) {
                    Text("取消")
                }
            },
        )
    }

    if (showTemplateManager) {
        TemplatesDialog(
            templates = state.templates,
            ledgers = state.ledgers,
            categories = state.categories,
            onDismiss = { showTemplateManager = false },
            onUseTemplate = { template ->
                showTemplateManager = false
                openTemplateEntry(template)
            },
            onSaveTemplate = { id, name, ledgerId, type, amount, categoryId, note, frequency, startDate, callback ->
                viewModel.saveTemplate(
                    id = id,
                    name = name,
                    ledgerId = ledgerId,
                    type = type,
                    amountCents = amount,
                    categoryId = categoryId,
                    note = note,
                    frequency = frequency,
                    startDate = startDate,
                    onResult = callback,
                )
            },
            onDeleteTemplate = { id, callback -> viewModel.deleteTemplate(id, callback) },
        )
    }

    val entryLedger = entryLedgerId?.let(state::ledger) ?: activeLedger
    if (showEntry && entryLedger != null) {
        val editing = editingEntry
        EntryScreen(
            initial = editing,
            ledger = entryLedger,
            categories = state.categories,
            onDismiss = {
                showEntry = false
                editingEntry = null
                entryDefaultDate = null
                entryPrefill = null
                entryLedgerId = null
            },
            onSave = { type, amountCents, categoryId, note, occurredAt, callback ->
                viewModel.saveEntry(
                    id = editing?.id,
                    ledgerId = entryLedger.id,
                    type = type,
                    amountCents = amountCents,
                    categoryId = categoryId,
                    note = note,
                    occurredAt = occurredAt,
                ) { success ->
                    if (success) {
                        showEntry = false
                        editingEntry = null
                        entryDefaultDate = null
                        entryPrefill = null
                        entryLedgerId = null
                        if (selectedTab == MainTab.LEDGERS) {
                            selectedTabIndex = MainTab.DETAILS.ordinal
                        }
                    }
                    callback(success)
                }
            },
            onDelete = { id, callback ->
                viewModel.deleteEntry(id) { success ->
                    if (success) {
                        showEntry = false
                        editingEntry = null
                        entryDefaultDate = null
                        entryPrefill = null
                        entryLedgerId = null
                    }
                    callback(success)
                }
            },
            onAddCategory = { name, type, emoji, tint, callback ->
                viewModel.addCategory(name, type, emoji, tint, callback)
            },
            defaultDate = entryDefaultDate,
            prefill = entryPrefill,
        )
    }
}

@Composable
private fun MainBottomBar(selected: MainTab, onSelected: (MainTab) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        MainTab.entries.forEach { tab ->
            val active = tab == selected
            NavigationBarItem(
                selected = active,
                onClick = { onSelected(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        modifier = Modifier.size(23.dp),
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(Color(0xFF145F53), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "M",
                    color = Color(0xFFFFF8E9),
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                )
            }
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
