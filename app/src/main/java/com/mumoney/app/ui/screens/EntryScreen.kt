package com.mumoney.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Clear
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Months
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.ExpenseRed
import com.mumoney.app.ui.theme.IncomeGreen
import com.mumoney.app.ui.theme.onSurfaceVariant
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.mumoney.app.data.Category
import com.mumoney.app.data.CategoryTintColors
import com.mumoney.app.data.Entry
import com.mumoney.app.data.EntryType
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.MoneyInputRules
import com.mumoney.app.ui.components.ActionButtonStyle
import com.mumoney.app.ui.components.ActionTextButton
import com.mumoney.app.ui.components.AppDialog
import com.mumoney.app.ui.components.AppTextField
import com.mumoney.app.ui.components.MiuixDatePickerDialog
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference

data class EntryPrefill(
    val type: EntryType,
    val amountCents: Long,
    val categoryId: Long,
    val note: String,
)

@Composable
fun EntryScreen(
    initial: Entry?,
    ledger: Ledger,
    ledgers: List<Ledger>,
    categories: List<Category>,
    defaultDate: LocalDate? = null,
    prefill: EntryPrefill? = null,
    onDismiss: () -> Unit,
    onSave: (Long, EntryType, Long, Long, String, Long, (Boolean) -> Unit) -> Unit,
    onDelete: (Long, (Boolean) -> Unit) -> Unit,
    onAddCategory: (String, EntryType, String, Int, (Category?) -> Unit) -> Unit,
) {
    val decimals = ledger.currency.decimals
    val initialAmountRaw = initial?.let { MoneyInputRules.fromCents(it.amountCents, decimals) }
    val ledgerOptions = if (initial == null) emptyList() else ledgers.filter { it.currency == ledger.currency }
    var destinationLedger by remember(ledger.id) { mutableStateOf<Ledger?>(null) }
    val selectedLedger = destinationLedger ?: ledger
    val canChooseLedger = ledgerOptions.size > 1 || destinationLedger != null
    var type by remember { mutableStateOf(initial?.type ?: prefill?.type ?: EntryType.EXPENSE) }
    var amountRaw by remember {
        mutableStateOf(
            initialAmountRaw
                ?: prefill?.let { MoneyInputRules.fromCents(it.amountCents, decimals) }
                ?: "",
        )
    }
    var expenseCategoryId by remember {
        mutableStateOf(
            if (initial?.type == EntryType.EXPENSE) initial.categoryId
            else if (prefill?.type == EntryType.EXPENSE) prefill.categoryId
            else categories.firstOrNull { it.type == EntryType.EXPENSE }?.id ?: 0L,
        )
    }
    var incomeCategoryId by remember {
        mutableStateOf(
            if (initial?.type == EntryType.INCOME) initial.categoryId
            else if (prefill?.type == EntryType.INCOME) prefill.categoryId
            else categories.firstOrNull { it.type == EntryType.INCOME }?.id ?: 0L,
        )
    }
    var note by remember { mutableStateOf(initial?.note ?: prefill?.note.orEmpty()) }
    var occurredAt by remember {
        mutableStateOf(
            initial?.occurredAt
                ?: defaultDate?.let { combineDateWithTime(it, System.currentTimeMillis()) }
                ?: System.currentTimeMillis(),
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showLedgerPicker by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    LaunchedEffect(categories, type) {
        val matching = categories.filter { it.type == type }
        if (type == EntryType.EXPENSE && matching.none { it.id == expenseCategoryId }) {
            expenseCategoryId = matching.firstOrNull()?.id ?: 0L
        }
        if (type == EntryType.INCOME && matching.none { it.id == incomeCategoryId }) {
            incomeCategoryId = matching.firstOrNull()?.id ?: 0L
        }
    }

    val visibleCategories = remember(categories, type) { categories.filter { it.type == type } }
    val selectedCategoryId = if (type == EntryType.EXPENSE) expenseCategoryId else incomeCategoryId
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val amountCents = if (initial != null && amountRaw == initialAmountRaw) {
        initial.amountCents
    } else {
        MoneyInputRules.toCents(amountRaw, decimals)
    }
    val canSave = amountCents != null && amountCents > 0L && selectedCategoryId > 0L && !saving && !deleting
    val haptics = LocalHapticFeedback.current
    val lightSystemBars = AppTheme.colorScheme.background.luminance() >= 0.5f

    fun keyPress(token: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        amountRaw = MoneyInputRules.append(amountRaw, token, decimals)
    }

    Dialog(
        onDismissRequest = { if (!saving && !deleting) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.getInsetsController(window, dialogView).apply {
                    isAppearanceLightStatusBars = lightSystemBars
                    isAppearanceLightNavigationBars = lightSystemBars
                }
            }
        }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = AppTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                SmallTopAppBar(
                    title = if (initial == null) "记一笔" else "编辑账目",
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            enabled = !saving && !deleting,
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Close,
                                contentDescription = "关闭",
                                tint = AppTheme.colorScheme.onSurface,
                            )
                        }
                    },
                    actions = {
                        if (initial != null) {
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                enabled = !saving && !deleting,
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Delete,
                                    contentDescription = "删除账目",
                                    tint = AppTheme.colorScheme.error,
                                )
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
            ) {
                Spacer(Modifier.height(6.dp))
                EntryTypeSwitch(
                    selected = type,
                    onSelected = { type = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(10.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    insideMargin = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EntryLedgerLabel(
                            ledger = selectedLedger,
                            modifier = Modifier.weight(1f),
                            onClick = if (canChooseLedger) ({ showLedgerPicker = true }) else null,
                            enabled = !saving && !deleting,
                        )
                        if (selectedCategory != null) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = Color(selectedCategory.tintArgb).copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "${selectedCategory.displayIcon} ${selectedCategory.name}",
                                    style = AppTheme.typography.labelSmall,
                                    color = AppTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = "金额 ${MoneyInputRules.display(amountRaw)} ${ledger.currency.displayName}"
                            },
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        val amountColor = if (type == EntryType.EXPENSE) ExpenseRed else IncomeGreen
                        val displayColor = if (amountRaw.isEmpty()) amountColor.copy(alpha = 0.42f) else amountColor
                        Text(
                            text = ledger.currency.symbol,
                            style = TextStyle(
                                color = displayColor.copy(alpha = if (amountRaw.isEmpty()) 0.42f else 0.82f),
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 24.sp,
                                lineHeight = 46.sp,
                            ),
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = MoneyInputRules.display(amountRaw),
                            style = TextStyle(
                                color = displayColor,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 40.sp,
                                lineHeight = 46.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "分类",
                            style = AppTheme.typography.titleSmall,
                            color = AppTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    val tiles: List<Category?> = visibleCategories + listOf(null)
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        tiles.chunked(5).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                rowItems.forEach { category ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (category == null) {
                                            AddCategoryTile(onClick = { showCategoryDialog = true })
                                        } else {
                                            CategoryTile(
                                                category = category,
                                                selected = category.id == selectedCategoryId,
                                                onClick = {
                                                    if (type == EntryType.EXPENSE) {
                                                        expenseCategoryId = category.id
                                                    } else {
                                                        incomeCategoryId = category.id
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                                repeat(5 - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetaButton(
                            icon = MiuixIcons.Months,
                            text = entryDateLabel(occurredAt),
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1f),
                        )
                        MetaButton(
                            icon = MiuixIcons.Notes,
                            text = note.ifBlank { "添加备注" },
                            muted = note.isBlank(),
                            onClick = { showNoteDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (saveFailed) {
                    Text(
                        text = "保存失败，请再试一次",
                        color = AppTheme.colorScheme.error,
                        style = AppTheme.typography.bodySmall,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                MoneyKeypad(
                    decimals = decimals,
                    canSave = canSave,
                    saving = saving,
                    onDigit = ::keyPress,
                    onBackspace = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        amountRaw = MoneyInputRules.backspace(amountRaw)
                    },
                    onSave = {
                        val cents = amountCents
                        if (cents != null && cents > 0L && selectedCategoryId > 0L && !saving && !deleting) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            saving = true
                            saveFailed = false
                            val savedNote = if (note == initial?.note) note else note.trim()
                            onSave(selectedLedger.id, type, cents, selectedCategoryId, savedNote, occurredAt) { success ->
                                saving = false
                                saveFailed = !success
                            }
                        }
                    },
                )
            }

        if (showLedgerPicker && canChooseLedger) {
            EntryLedgerPicker(
                ledgers = ledgerOptions,
                selectedLedgerId = selectedLedger.id,
                onSelect = { chosen ->
                    destinationLedger = chosen.takeUnless { it.id == ledger.id }
                    saveFailed = false
                    showLedgerPicker = false
                },
                onDismiss = { showLedgerPicker = false },
            )
        }

        if (showDatePicker) {
            val currentDate = Instant.ofEpochMilli(occurredAt).atZone(ZoneId.systemDefault()).toLocalDate()
            MiuixDatePickerDialog(
                initialDate = currentDate,
                onDateSelected = { pickedDate ->
                    occurredAt = combineDateWithTime(pickedDate, occurredAt)
                    showDatePicker = false
                },
                onDismissRequest = { showDatePicker = false },
            )
        }

    if (showNoteDialog) {
        NoteDialog(
            initial = note,
            onDismiss = { showNoteDialog = false },
            onConfirm = {
                note = it
                showNoteDialog = false
            },
        )
    }

    if (showCategoryDialog) {
        CategoryDialog(
            type = type,
            categories = categories,
            onDismiss = { showCategoryDialog = false },
            onAdd = { name, emoji, tint, callback ->
                onAddCategory(name, type, emoji, tint) { created ->
                    if (created != null) {
                        if (type == EntryType.EXPENSE) expenseCategoryId = created.id else incomeCategoryId = created.id
                    }
                    callback(created)
                }
            },
        )
    }

    if (showDeleteConfirm && initial != null) {
        AppDialog(
            onDismissRequest = { if (!deleting) showDeleteConfirm = false },
            title = "删除这笔账目？",
            message = "删除后无法恢复，账本汇总和统计也会随之更新。",
            confirmButton = {
                ActionTextButton(
                    text = if (deleting) "正在删除…" else "删除",
                    onClick = {
                        if (deleting) return@ActionTextButton
                        deleting = true
                        onDelete(initial.id) { success ->
                            deleting = false
                            if (!success) showDeleteConfirm = false
                        }
                    },
                    enabled = !deleting,
                    modifier = Modifier.fillMaxWidth(),
                    style = ActionButtonStyle.Destructive,
                )
            },
            dismissButton = {
                ActionTextButton(
                    text = "取消",
                    onClick = { showDeleteConfirm = false },
                    enabled = !deleting,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
    }
        }
    }
}

@Composable
private fun EntryLedgerLabel(
    ledger: Ledger,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    enabled: Boolean,
) {
    val clickableModifier = if (onClick != null) {
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "选择所属账本", onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier.then(clickableModifier).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(Color(ledger.accentArgb), CircleShape))
        Spacer(Modifier.width(7.dp))
        Text(
            text = "${ledger.name} · ${ledger.currency.code}",
            style = AppTheme.typography.labelMedium,
            color = AppTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onClick != null) {
            Icon(
                imageVector = MiuixIcons.ChevronForward,
                contentDescription = null,
                tint = AppTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp).size(16.dp),
            )
        }
    }
}

@Composable
private fun EntryLedgerPicker(
    ledgers: List<Ledger>,
    selectedLedgerId: Long,
    onSelect: (Ledger) -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = true,
        title = "选择所属账本",
        summary = "保存后移至所选账本，仅可选择同币种账本。",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
        ) {
            ledgers.forEach { ledger ->
                RadioButtonPreference(
                    title = ledger.name,
                    selected = ledger.id == selectedLedgerId,
                    onClick = { onSelect(ledger) },
                    radioButtonLocation = RadioButtonLocation.End,
                    startAction = {
                        Box(Modifier.size(10.dp).background(Color(ledger.accentArgb), CircleShape))
                    },
                )
            }
        }
    }
}

@Composable
private fun EntryTypeSwitch(
    selected: EntryType,
    onSelected: (EntryType) -> Unit,
    modifier: Modifier = Modifier,
) {
    TabRowWithContour(
        tabs = EntryType.entries.map { it.label },
        selectedTabIndex = selected.ordinal,
        onTabSelected = { onSelected(EntryType.entries[it]) },
        modifier = modifier,
    )
}

@Composable
private fun CategoryTile(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint = Color(category.tintArgb)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) tint.copy(alpha = 0.22f) else AppTheme.colorScheme.surfaceContainer)
                .then(if (selected) Modifier.border(2.dp, tint, RoundedCornerShape(14.dp)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = category.displayIcon, fontSize = 21.sp, lineHeight = 25.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = category.name,
            style = AppTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) AppTheme.colorScheme.onSurface else AppTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AddCategoryTile(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(AppTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                .border(1.dp, AppTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MiuixIcons.Add,
                contentDescription = null,
                tint = AppTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "自定义",
            style = AppTheme.typography.labelMedium,
            color = AppTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun MetaButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(14.dp),
        color = AppTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (muted) AppTheme.colorScheme.onSurfaceVariant else AppTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = text,
                style = AppTheme.typography.labelMedium,
                color = if (muted) AppTheme.colorScheme.onSurfaceVariant else AppTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MoneyKeypad(
    decimals: Int,
    canSave: Boolean,
    saving: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSave: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        insideMargin = PaddingValues(10.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("7", "8", "9").forEach { key ->
                    KeyButton(
                        label = key,
                        onClick = { onDigit(key) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                KeyButton(
                    icon = MiuixIcons.Clear,
                    contentDescription = "退格",
                    onClick = onBackspace,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.weight(3f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(listOf("4", "5", "6"), listOf("1", "2", "3")).forEach { keyRow ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            keyRow.forEach { key ->
                                KeyButton(
                                    label = key,
                                    onClick = { onDigit(key) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KeyButton(
                            label = "00",
                            onClick = { onDigit("00") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        KeyButton(
                            label = "0",
                            onClick = { onDigit("0") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        KeyButton(
                            label = ".",
                            onClick = { onDigit(".") },
                            enabled = decimals > 0,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
                Surface(
                    onClick = onSave,
                    enabled = canSave && !saving,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (canSave && !saving) AppTheme.colorScheme.primary else AppTheme.colorScheme.disabledPrimaryButton,
                    contentColor = if (canSave && !saving) AppTheme.colorScheme.onPrimary else AppTheme.colorScheme.disabledOnPrimaryButton,
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (saving) {
                            InfiniteProgressIndicator(
                                color = AppTheme.colorScheme.onPrimary,
                                size = 22.dp,
                            )
                        } else {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.height(5.dp))
                            Text("保存", style = AppTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyButton(
    modifier: Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) AppTheme.colorScheme.secondaryContainer else AppTheme.colorScheme.disabledSecondaryVariant,
        contentColor = AppTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) AppTheme.colorScheme.onSurface else AppTheme.colorScheme.disabledOnSurface,
                    modifier = Modifier.size(23.dp),
                )
            } else {
                Text(
                    text = label.orEmpty(),
                    style = TextStyle(
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (enabled) AppTheme.colorScheme.onSurface else AppTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                )
            }
        }
    }
}

@Composable
private fun NoteDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(160)
        focusRequester.requestFocus()
        keyboard?.show()
    }
    AppDialog(
        onDismissRequest = onDismiss,
        title = if (initial.isBlank()) "添加备注" else "编辑备注",
        confirmButton = {
            ActionTextButton(
                text = "完成",
                onClick = { onConfirm(value.trim()) },
                modifier = Modifier.fillMaxWidth(),
                style = ActionButtonStyle.Primary,
            )
        },
        dismissButton = {
            ActionTextButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        AppTextField(
            value = value,
            onValueChange = { value = it.take(80) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = "例如：和同事的午餐",
            minLines = 3,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
        )
    }
}

@Composable
private fun CategoryDialog(
    type: EntryType,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onAdd: (String, String, Int, (Category?) -> Unit) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var iconMode by remember { mutableStateOf(CategoryIconMode.INITIAL) }
    var customEmoji by remember { mutableStateOf("") }
    var tintIndex by remember { mutableStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val cleanName = name.trim()
    val duplicate = cleanName.isNotEmpty() && categories.any {
        it.type == type && it.name.equals(cleanName, ignoreCase = true)
    }
    val cleanEmoji = customEmoji.trim()
    val hasIcon = iconMode == CategoryIconMode.INITIAL || cleanEmoji.isNotEmpty()
    val previewIcon = when {
        iconMode == CategoryIconMode.INITIAL -> firstIconCharacter(cleanName)
        cleanEmoji.isEmpty() -> "?"
        else -> cleanEmoji
    }
    val canSubmit = cleanName.isNotEmpty() && !duplicate && hasIcon && !adding

    AppDialog(
        onDismissRequest = { if (!adding) onDismiss() },
        title = "新建${type.label}分类",
        content = {
            Column {
                AppTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(8)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "分类名称",
                    singleLine = true,
                    isError = duplicate,
                    supportingText = when {
                        duplicate -> "这个分类已经存在"
                        error != null -> error
                        else -> null
                    },
                )
                Spacer(Modifier.height(15.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "分类图标",
                        style = AppTheme.typography.labelLarge,
                        color = AppTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color(CategoryTintColors[tintIndex]).copy(alpha = 0.17f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = previewIcon,
                            fontSize = if (previewIcon.codePointCount(0, previewIcon.length) > 2) 15.sp else 20.sp,
                            lineHeight = 24.sp,
                            fontWeight = if (iconMode == CategoryIconMode.INITIAL) FontWeight.SemiBold else FontWeight.Normal,
                            color = AppTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CategoryIconMode.entries.forEach { mode ->
                        val selected = mode == iconMode
                        Surface(
                            onClick = { iconMode = mode },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            shape = RoundedCornerShape(13.dp),
                            color = if (selected) AppTheme.colorScheme.primary else AppTheme.colorScheme.secondaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = AppTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) AppTheme.colorScheme.onPrimary else AppTheme.colorScheme.onSurfaceSecondary,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (iconMode == CategoryIconMode.INITIAL) {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = AppTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "不指定 emoji，会自动使用分类名称的第一个字。",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        )
                    }
                } else {
                    AppTextField(
                        value = customEmoji,
                        onValueChange = { value ->
                            if (value.none { it == '\n' } && value.codePointCount(0, value.length) <= 8) {
                                customEmoji = value
                                error = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "输入任意 emoji，如 🐶",
                        singleLine = true,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "选择颜色",
                    style = AppTheme.typography.labelLarge,
                    color = AppTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryTintColors.forEachIndexed { index, argb ->
                        val selected = index == tintIndex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .then(if (selected) Modifier.border(2.dp, Color(argb), CircleShape) else Modifier)
                                .padding(if (selected) 4.dp else 2.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .clickable { tintIndex = index },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = MiuixIcons.Ok,
                                    contentDescription = "已选择颜色",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            ActionTextButton(
                text = if (adding) "正在添加…" else "添加",
                onClick = {
                    if (!canSubmit) return@ActionTextButton
                    adding = true
                    error = null
                    onAdd(
                        cleanName,
                        if (iconMode == CategoryIconMode.INITIAL) "" else cleanEmoji,
                        tintIndex,
                    ) { created ->
                        adding = false
                        if (created == null) {
                            error = "添加失败，请换个名称再试"
                        } else {
                            onDismiss()
                        }
                    }
                },
                enabled = canSubmit,
                modifier = Modifier.fillMaxWidth(),
                style = ActionButtonStyle.Primary,
            )
        },
        dismissButton = {
            ActionTextButton(
                text = "取消",
                onClick = onDismiss,
                enabled = !adding,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

private val entryDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日")
private val weekNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

private enum class CategoryIconMode(val label: String) {
    INITIAL("名称首字"),
    EMOJI("自定义 Emoji"),
}

private fun firstIconCharacter(name: String): String {
    val cleanName = name.trim()
    return when {
        cleanName.isEmpty() -> "字"
        else -> String(Character.toChars(cleanName.codePointAt(0)))
    }
}

private fun entryDateLabel(occurredAt: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val date = Instant.ofEpochMilli(occurredAt).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    return when (date) {
        today -> "今天 · ${date.format(entryDateFormatter)}"
        today.minusDays(1) -> "昨天 · ${date.format(entryDateFormatter)}"
        else -> {
            val year = if (date.year == today.year) "" else "${date.year}年"
            "$year${date.format(entryDateFormatter)} ${weekNames[date.dayOfWeek.value - 1]}"
        }
    }
}

private fun combineDateWithTime(
    date: LocalDate,
    referenceMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): Long {
    val time = Instant.ofEpochMilli(referenceMillis).atZone(zone).toLocalTime()
    return LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
}
