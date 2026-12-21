package com.mumoney.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalProvidableLocaleList
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.Locale as ComposeLocale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mumoney.app.data.Category
import com.mumoney.app.data.EntryType
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.MoneyFormat
import com.mumoney.app.data.MoneyInputRules
import com.mumoney.app.data.RecurrenceFrequency
import com.mumoney.app.data.TransactionTemplate
import com.mumoney.app.ui.components.CategoryBadge
import com.mumoney.app.ui.components.ChineseDatePickerFormatter
import com.mumoney.app.ui.theme.ExpenseRed
import com.mumoney.app.ui.theme.IncomeGreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesDialog(
    templates: List<TransactionTemplate>,
    ledgers: List<Ledger>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onUseTemplate: (TransactionTemplate) -> Unit,
    onSaveTemplate: (
        Long?,
        String,
        Long,
        EntryType,
        Long,
        Long,
        String,
        RecurrenceFrequency,
        LocalDate,
        (Boolean) -> Unit,
    ) -> Unit,
    onDeleteTemplate: (Long, (Boolean) -> Unit) -> Unit,
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<TransactionTemplate?>(null) }
    var deletingTemplate by remember { mutableStateOf<TransactionTemplate?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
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
                if (showEditor) {
                    TemplateEditor(
                        existing = editingTemplate,
                        ledgers = ledgers,
                        categories = categories,
                        onBack = { showEditor = false },
                        onSave = { id, name, ledgerId, type, amount, categoryId, note, frequency, startDate, callback ->
                            onSaveTemplate(id, name, ledgerId, type, amount, categoryId, note, frequency, startDate) { success ->
                                callback(success)
                                if (success) showEditor = false
                            }
                        },
                    )
                } else {
                    TemplateListContent(
                        templates = templates,
                        ledgers = ledgers,
                        categories = categories,
                        onDismiss = onDismiss,
                        onCreate = {
                            editingTemplate = null
                            showEditor = true
                        },
                        onUse = onUseTemplate,
                        onEdit = {
                            editingTemplate = it
                            showEditor = true
                        },
                        onDelete = { deletingTemplate = it },
                    )
                }
            }
        }
    }

    deletingTemplate?.let { template ->
        AlertDialog(
            onDismissRequest = { deletingTemplate = null },
            title = { Text("删除模板「${template.name}」？") },
            text = { Text("只删除这个模板，已经自动记入的账目会继续保留。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = template.id
                        deletingTemplate = null
                        onDeleteTemplate(id) {}
                    },
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTemplate = null }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun TemplateListContent(
    templates: List<TransactionTemplate>,
    ledgers: List<Ledger>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onUse: (TransactionTemplate) -> Unit,
    onEdit: (TransactionTemplate) -> Unit,
    onDelete: (TransactionTemplate) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "记账模板",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            )
            FilledTonalButton(
                onClick = onCreate,
                shape = RoundedCornerShape(15.dp),
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(5.dp))
                Text("新建")
            }
        }

        if (templates.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.76f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "还没有记账模板",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "把每月工资、房租或订阅支出存成模板，可以一点快速记账，也可以按固定周期自动记入。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(22.dp))
                Button(onClick = onCreate, shape = RoundedCornerShape(17.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.size(7.dp))
                    Text("新建第一个模板")
                }
                Spacer(Modifier.height(80.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "hint") {
                    Text(
                        text = "周期模板到期会自动生成账目；普通模板点一下即可带入金额、分类和备注。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
                    )
                }
                items(templates, key = { it.id }) { template ->
                    TemplateCard(
                        template = template,
                        ledger = ledgers.firstOrNull { it.id == template.ledgerId },
                        category = categories.firstOrNull { it.id == template.categoryId },
                        onUse = { onUse(template) },
                        onEdit = { onEdit(template) },
                        onDelete = { onDelete(template) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: TransactionTemplate,
    ledger: Ledger?,
    category: Category?,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val currency = ledger?.currency ?: com.mumoney.app.data.Currency.CNY
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (category != null) {
                    CategoryBadge(category = category, size = 43.dp, emojiSize = 19)
                } else {
                    Box(
                        modifier = Modifier
                            .size(43.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = listOfNotNull(ledger?.name, category?.name).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = MoneyFormat.format(template.amountCents, currency),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (template.type == EntryType.INCOME) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (template.type == EntryType.INCOME) "收入" else "支出",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (template.note.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = template.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(11.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (template.frequency == RecurrenceFrequency.NONE) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
                },
            ) {
                Text(
                    text = if (template.frequency == RecurrenceFrequency.NONE) {
                        "仅手动使用"
                    } else {
                        "${template.frequency.label} · 下次 ${formatTemplateDate(template.nextDueAt)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (template.frequency == RecurrenceFrequency.NONE) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(13.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onUse,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("用模板记一笔")
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onEdit, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "编辑模板", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除模板", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateEditor(
    existing: TransactionTemplate?,
    ledgers: List<Ledger>,
    categories: List<Category>,
    onBack: () -> Unit,
    onSave: (
        Long?,
        String,
        Long,
        EntryType,
        Long,
        Long,
        String,
        RecurrenceFrequency,
        LocalDate,
        (Boolean) -> Unit,
    ) -> Unit,
) {
    val initialLedger = existing?.let { item -> ledgers.firstOrNull { it.id == item.ledgerId } } ?: ledgers.firstOrNull()
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var ledgerId by remember(existing?.id) { mutableStateOf(initialLedger?.id ?: 0L) }
    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: EntryType.EXPENSE) }
    var amountRaw by remember(existing?.id) {
        mutableStateOf(
            existing?.let { MoneyInputRules.fromCents(it.amountCents, initialLedger?.currency?.decimals ?: 2) } ?: "",
        )
    }
    var categoryId by remember(existing?.id) {
        mutableStateOf(
            existing?.categoryId
                ?: categories.firstOrNull { it.type == EntryType.EXPENSE }?.id
                ?: 0L,
        )
    }
    var note by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }
    var frequency by remember(existing?.id) { mutableStateOf(existing?.frequency ?: RecurrenceFrequency.NONE) }
    var startDate by remember(existing?.id) {
        mutableStateOf(
            existing?.nextDueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
                ?: LocalDate.now(),
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val ledger = ledgers.firstOrNull { it.id == ledgerId } ?: ledgers.firstOrNull()
    val currency = ledger?.currency ?: com.mumoney.app.data.Currency.CNY
    val amountCents = MoneyInputRules.toCents(amountRaw, currency.decimals)
    val visibleCategories = categories.filter { it.type == type }
    val canSave = name.isNotBlank() && ledger != null && amountCents != null && amountCents > 0L && categoryId > 0L && !saving

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, enabled = !saving, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "返回模板列表", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = if (existing == null) "新建模板" else "编辑模板",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
        ) {
            EditorLabel("模板名称")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("例如：每月工资、房租、视频会员") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )

            EditorLabel("所属账本")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ledgers, key = { it.id }) { item ->
                    FilterChip(
                        selected = item.id == ledgerId,
                        onClick = {
                            if (item.id != ledgerId) {
                                if (item.currency.decimals != currency.decimals) amountRaw = ""
                                ledgerId = item.id
                            }
                        },
                        label = { Text("${item.name} · ${item.currency.code}") },
                    )
                }
            }

            EditorLabel("收支类型")
            TemplateTypeSwitch(
                selected = type,
                onSelected = { nextType ->
                    type = nextType
                    categoryId = categories.firstOrNull { it.type == nextType }?.id ?: 0L
                },
            )

            EditorLabel("金额")
            OutlinedTextField(
                value = amountRaw,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || (it == '.' && currency.decimals > 0) }
                    amountRaw = if (filtered.isEmpty()) "" else MoneyInputRules.append("", filtered, currency.decimals)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("0") },
                prefix = { Text("${currency.symbol}  ") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (currency.decimals == 0) KeyboardType.Number else KeyboardType.Decimal,
                ),
            )

            EditorLabel("分类")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleCategories, key = { it.id }) { category ->
                    FilterChip(
                        selected = category.id == categoryId,
                        onClick = { categoryId = category.id },
                        label = { Text("${category.displayIcon} ${category.name}") },
                    )
                }
            }

            EditorLabel("账目备注（可选）")
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("自动记账时会使用这段备注") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )

            EditorLabel("重复方式")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                RecurrenceFrequency.entries.forEach { option ->
                    FilterChip(
                        selected = frequency == option,
                        onClick = { frequency = option },
                        label = { Text(option.label, maxLines = 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (frequency != RecurrenceFrequency.NONE) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (existing == null) "首次自动记账日期" else "下次自动记账日期",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = formatTemplateFullDate(startDate),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = "修改",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when (frequency) {
                        RecurrenceFrequency.WEEKLY -> "从这一天起每周自动记入一笔；如果错过，下次打开应用时会补记。"
                        RecurrenceFrequency.MONTHLY -> "从这一天起每月自动记入一笔；遇到没有该日期的月份会自动使用月末。"
                        RecurrenceFrequency.YEARLY -> "从这一天起每年自动记入一笔；如果错过，下次打开应用时会补记。"
                        RecurrenceFrequency.NONE -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "仅作为快捷模板，不会自动生成账目。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (!canSave) return@Button
                    saving = true
                    onSave(
                        existing?.id,
                        name.trim(),
                        ledger!!.id,
                        type,
                        amountCents!!,
                        categoryId,
                        note.trim(),
                        frequency,
                        startDate,
                    ) { success ->
                        saving = false
                    }
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(17.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(if (existing == null) "保存模板" else "保存修改")
                }
            }
        }
    }

    if (showDatePicker) {
        CompositionLocalProvider(
            LocalProvidableLocaleList provides LocaleList(ComposeLocale(Locale.SIMPLIFIED_CHINESE)),
        ) {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                startDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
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
                            text = "选择自动记账日期",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                        )
                    },
                    colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
            }
        }
    }
}

@Composable
private fun TemplateTypeSwitch(selected: EntryType, onSelected: (EntryType) -> Unit) {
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
private fun EditorLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 2.dp),
    )
}

private val templateDateFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy年M月d日")
private val templateWeekNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

private fun formatTemplateDate(epochMillis: Long?): String {
    if (epochMillis == null) return "未安排"
    return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate().format(templateDateFormatter)
}

private fun formatTemplateFullDate(date: LocalDate): String =
    "${date.format(templateDateFormatter)} · ${templateWeekNames[date.dayOfWeek.value - 1]}"
