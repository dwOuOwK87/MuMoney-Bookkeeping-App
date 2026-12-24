package com.mumoney.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.mumoney.app.ui.theme.AppTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
import com.mumoney.app.ui.components.ActionButtonStyle
import com.mumoney.app.ui.components.ActionTextButton
import com.mumoney.app.ui.components.AppDialog
import com.mumoney.app.ui.screens.EntryScreen
import com.mumoney.app.ui.screens.EntryPrefill
import com.mumoney.app.ui.screens.HomeScreen
import com.mumoney.app.ui.screens.LedgerEditorSheet
import com.mumoney.app.ui.screens.LedgersScreen
import com.mumoney.app.ui.screens.SettingsScreen
import com.mumoney.app.ui.screens.StatsScreen
import com.mumoney.app.ui.screens.TemplatesDialog
import java.time.LocalDate
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.BankCards
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Settings

private enum class MainTab(val label: String, val icon: ImageVector) {
    DETAILS("明细", MiuixIcons.Notes),
    STATS("统计", MiuixIcons.GridView),
    LEDGERS("账本", MiuixIcons.BankCards),
    SETTINGS("设置", MiuixIcons.Settings),
}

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
        containerColor = AppTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
        bottomBar = {
            MainBottomBar(
                selected = selectedTab,
                onSelected = { selectedTabIndex = it.ordinal },
                canAdd = activeLedger != null,
                onQuickAdd = {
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
            )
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
            AppDialog(
                onDismissRequest = { deletingLedger = null },
                title = "删除「${ledger.name}」？",
                message = "这本账里的所有账目和记账模板会一并删除，且无法恢复。",
                confirmButton = {
                    ActionTextButton(
                        text = "删除",
                        onClick = {
                            val name = ledger.name
                            deletingLedger = null
                            viewModel.deleteLedger(ledger.id) { success ->
                                if (success) viewModel.showMessage("已删除「$name」")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = ActionButtonStyle.Destructive,
                    )
                },
                dismissButton = {
                    ActionTextButton(
                        text = "取消",
                        onClick = { deletingLedger = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }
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

    val editing = editingEntry
    val entryLedger = if (editing != null) {
        state.ledger(editing.ledgerId)
    } else {
        entryLedgerId?.let(state::ledger) ?: activeLedger
    }
    if (showEntry && entryLedger != null) {
        EntryScreen(
            initial = editing,
            ledger = entryLedger,
            ledgers = state.ledgers,
            categories = state.categories,
            onDismiss = {
                showEntry = false
                editingEntry = null
                entryDefaultDate = null
                entryPrefill = null
                entryLedgerId = null
            },
            onSave = { ledgerId, type, amountCents, categoryId, note, occurredAt, callback ->
                viewModel.saveEntry(
                    id = editing?.id,
                    ledgerId = ledgerId,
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
                        if (editing != null && ledgerId != editing.ledgerId) {
                            viewModel.showMessage("账目已移动")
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
private fun MainBottomBar(
    selected: MainTab,
    onSelected: (MainTab) -> Unit,
    canAdd: Boolean,
    onQuickAdd: () -> Unit,
) {
    NavigationBar(
        color = AppTheme.colorScheme.surfaceContainer,
        showDivider = true,
    ) {
        listOf(MainTab.DETAILS, MainTab.STATS).forEach { tab ->
            val active = tab == selected
            NavigationBarItem(
                selected = active,
                onClick = { onSelected(tab) },
                icon = tab.icon,
                label = tab.label,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                onClick = onQuickAdd,
                enabled = canAdd,
                shape = RoundedCornerShape(14.dp),
                color = if (canAdd) AppTheme.colorScheme.primary else AppTheme.colorScheme.disabledPrimaryButton,
                contentColor = if (canAdd) AppTheme.colorScheme.onPrimary else AppTheme.colorScheme.disabledOnPrimaryButton,
                modifier = Modifier
                    .width(50.dp)
                    .height(36.dp)
                    .semantics { contentDescription = "记一笔" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = MiuixIcons.Add,
                        contentDescription = "记一笔",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        listOf(MainTab.LEDGERS, MainTab.SETTINGS).forEach { tab ->
            val active = tab == selected
            NavigationBarItem(
                selected = active,
                onClick = { onSelected(tab) },
                icon = tab.icon,
                label = tab.label,
            )
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "MuMoney",
                style = AppTheme.typography.headlineSmall,
                color = AppTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 3.dp,
            )
        }
    }
}
