package com.mumoney.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalProvidableLocaleList
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.intl.Locale as ComposeLocale
import androidx.compose.ui.text.intl.LocaleList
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
import com.mumoney.app.ui.components.ChineseDatePickerFormatter
import com.mumoney.app.ui.theme.BrandGold
import com.mumoney.app.ui.theme.ExpenseRed
import com.mumoney.app.ui.theme.IncomeGreen
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

data class EntryPrefill(
    val type: EntryType,
    val amountCents: Long,
    val categoryId: Long,
    val note: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    initial: Entry?,
    ledger: Ledger,
    categories: List<Category>,
    defaultDate: LocalDate? = null,
    prefill: EntryPrefill? = null,
    onDismiss: () -> Unit,
    onSave: (EntryType, Long, Long, String, Long, (Boolean) -> Unit) -> Unit,
    onDelete: (Long, (Boolean) -> Unit) -> Unit,
    onAddCategory: (String, EntryType, String, Int, (Category?) -> Unit) -> Unit,
) {
    val decimals = ledger.currency.decimals
    var type by remember { mutableStateOf(initial?.type ?: prefill?.type ?: EntryType.EXPENSE) }
    var amountRaw by remember {
        mutableStateOf(
            initial?.let { MoneyInputRules.fromCents(it.amountCents, decimals) }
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
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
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
    val amountCents = MoneyInputRules.toCents(amountRaw, decimals)
    val canSave = amountCents != null && amountCents > 0L && selectedCategoryId > 0L && !saving
    val typeColor = if (type == EntryType.EXPENSE) ExpenseRed else IncomeGreen
    val haptics = LocalHapticFeedback.current
    val lightSystemBars = MaterialTheme.colorScheme.background.luminance() >= 0.5f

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 30.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 12.dp,
            ) {
                Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            enabled = !saving && !deleting,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "关闭",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (initial == null) "记一笔" else "编辑账目",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 4.dp),
                        )
                        if (initial != null) {
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                enabled = !saving && !deleting,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "删除账目",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            Spacer(Modifier.size(44.dp))
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)),
                        shadowElevation = 1.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .background(Color(ledger.accentArgb), CircleShape),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${ledger.name} · ${ledger.currency.code}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            EntryTypeSwitch(selected = type, onSelected = { type = it })
                            Spacer(Modifier.height(9.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        contentDescription = "金额 ${MoneyInputRules.display(amountRaw)} ${ledger.currency.displayName}"
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Text(
                                    text = ledger.currency.symbol,
                                    style = TextStyle(
                                        color = typeColor.copy(alpha = 0.86f),
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 24.sp,
                                        lineHeight = 46.sp,
                                    ),
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = MoneyInputRules.display(amountRaw),
                                    style = TextStyle(
                                        color = typeColor,
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 42.sp,
                                        lineHeight = 48.sp,
                                        letterSpacing = (-0.4).sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 11.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "选择分类",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.weight(1f))
                            if (selectedCategory != null) {
                                Text(
                                    text = "${selectedCategory.displayIcon} ${selectedCategory.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))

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
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MetaButton(
                                icon = Icons.Rounded.CalendarToday,
                                text = entryDateLabel(occurredAt),
                                onClick = { showDatePicker = true },
                                modifier = Modifier.weight(1f),
                            )
                            MetaButton(
                                icon = Icons.Rounded.Notes,
                                text = note.ifBlank { "添加备注" },
                                muted = note.isBlank(),
                                onClick = { showNoteDialog = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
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
                            if (cents != null && cents > 0L && selectedCategoryId > 0L && !saving) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                saving = true
                                onSave(type, cents, selectedCategoryId, note.trim(), occurredAt) { success ->
                                    saving = false
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        CompositionLocalProvider(
            LocalProvidableLocaleList provides LocaleList(ComposeLocale(Locale.SIMPLIFIED_CHINESE)),
        ) {
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = toDatePickerMillis(occurredAt))
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                occurredAt = combineDateWithTime(fromDatePickerMillis(millis), occurredAt)
                            }
                            showDatePicker = false
                        },
                    ) {
                        Text("确定")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("取消")
                    }
                },
                colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                DatePicker(
                    state = pickerState,
                    dateFormatter = ChineseDatePickerFormatter,
                    title = {
                        Text(
                            text = "选择记账日期",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                        )
                    },
                    colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
            }
        }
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
        AlertDialog(
            onDismissRequest = { if (!deleting) showDeleteConfirm = false },
            title = { Text("删除这笔账目？") },
            text = { Text("删除后无法恢复，账本汇总和统计也会随之更新。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (deleting) return@TextButton
                        deleting = true
                        onDelete(initial.id) { success ->
                            deleting = false
                            if (!success) showDeleteConfirm = false
                        }
                    },
                    enabled = !deleting,
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }, enabled = !deleting) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun EntryTypeSwitch(selected: EntryType, onSelected: (EntryType) -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.66f),
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            EntryType.entries.forEach { item ->
                val active = item == selected
                val activeColor = if (item == EntryType.EXPENSE) ExpenseRed else IncomeGreen
                Surface(
                    onClick = { onSelected(item) },
                    modifier = Modifier
                        .width(94.dp)
                        .height(36.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) activeColor else Color.Transparent,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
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
                .clip(CircleShape)
                .background(tint.copy(alpha = if (selected) 0.24f else 0.125f))
                .then(if (selected) Modifier.border(2.dp, tint, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = category.displayIcon, fontSize = 21.sp, lineHeight = 25.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.62f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "自定义",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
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
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)),
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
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
                    icon = Icons.Rounded.Backspace,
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
                    shape = RoundedCornerShape(22.dp),
                    color = if (canSave && !saving) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (canSave && !saving) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.height(5.dp))
                            Text("保存", style = MaterialTheme.typography.labelLarge)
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
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.68f else 0.30f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.isBlank()) "添加备注" else "编辑备注") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.take(80) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                placeholder = { Text("例如：和同事的午餐") },
                minLines = 3,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim()) }) {
                Text("完成")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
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

    AlertDialog(
        onDismissRequest = { if (!adding) onDismiss() },
        title = { Text("新建${type.label}分类") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(8)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("分类名称") },
                    singleLine = true,
                    isError = duplicate,
                    supportingText = when {
                        duplicate -> { { Text("这个分类已经存在") } }
                        error != null -> { { Text(error.orEmpty()) } }
                        else -> null
                    },
                    shape = RoundedCornerShape(15.dp),
                )
                Spacer(Modifier.height(15.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "分类图标",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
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
                            color = MaterialTheme.colorScheme.onSurface,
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
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (iconMode == CategoryIconMode.INITIAL) {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                    ) {
                        Text(
                            text = "不指定 emoji，会自动使用分类名称的第一个字。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = customEmoji,
                        onValueChange = { value ->
                            if (value.none { it == '\n' } && value.codePointCount(0, value.length) <= 8) {
                                customEmoji = value
                                error = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("输入任意 emoji，如 🐶") },
                        singleLine = true,
                        shape = RoundedCornerShape(15.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "选择颜色",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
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
                                    imageVector = Icons.Rounded.Check,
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
            TextButton(
                onClick = {
                    if (!canSubmit) return@TextButton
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
            ) {
                if (adding) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("添加")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !adding) {
                Text("取消")
            }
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

private fun toDatePickerMillis(occurredAt: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
    val date = Instant.ofEpochMilli(occurredAt).atZone(zone).toLocalDate()
    return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

private fun fromDatePickerMillis(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

private fun combineDateWithTime(
    date: LocalDate,
    referenceMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): Long {
    val time = Instant.ofEpochMilli(referenceMillis).atZone(zone).toLocalTime()
    return LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
}
