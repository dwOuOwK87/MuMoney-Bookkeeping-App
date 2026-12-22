package com.mumoney.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Months
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Play
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.onSurfaceVariant
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.mumoney.app.data.Category
import com.mumoney.app.data.EntryType
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.MoneyFormat
import com.mumoney.app.data.MoneyInputRules
import com.mumoney.app.data.RecurrenceFrequency
import com.mumoney.app.data.TransactionTemplate
import com.mumoney.app.ui.components.CategoryBadge
import com.mumoney.app.ui.components.ActionButtonStyle
import com.mumoney.app.ui.components.ActionTextButton
import com.mumoney.app.ui.components.AppDialog
import com.mumoney.app.ui.components.AppTextField
import com.mumoney.app.ui.components.MiuixDatePickerDialog
import com.mumoney.app.ui.components.MiuixFilterChip
import com.mumoney.app.ui.components.PrimaryButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import com.mumoney.app.ui.theme.IncomeGreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import top.yukonga.miuix.kmp.basic.Scaffold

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
        val dialogView = LocalView.current
        val lightSystemBars = AppTheme.colorScheme.background.luminance() >= 0.5f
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
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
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

            deletingTemplate?.let { template ->
                AppDialog(
                    onDismissRequest = { deletingTemplate = null },
                    title = "删除模板「${template.name}」？",
                    message = "只删除这个模板，已经自动记入的账目会继续保留。",
                    confirmButton = {
                        ActionTextButton(
                            text = "删除",
                            onClick = {
                                val id = template.id
                                deletingTemplate = null
                                onDeleteTemplate(id) {}
                            },
                            modifier = Modifier.fillMaxWidth(),
                            style = ActionButtonStyle.Destructive,
                        )
                    },
                    dismissButton = {
                        ActionTextButton(
                            text = "取消",
                            onClick = { deletingTemplate = null },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
            }
        }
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
    Column(modifier = Modifier.fillMaxSize()) {
        SmallTopAppBar(
            title = "记账模板",
            navigationIcon = {
                IconButton(onClick = onDismiss) {
                    Icon(MiuixIcons.Close, contentDescription = "关闭", tint = AppTheme.colorScheme.onSurface)
                }
            },
            actions = {
                IconButton(
                    onClick = onCreate,
                    modifier = Modifier.padding(end = 10.dp),
                ) {
                    Icon(MiuixIcons.Add, contentDescription = "新建模板", tint = AppTheme.colorScheme.onSurface)
                }
            },
        )

        if (templates.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(AppTheme.colorScheme.secondaryContainer, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Notes,
                        contentDescription = null,
                        tint = AppTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "还没有记账模板",
                    style = AppTheme.typography.titleLarge,
                    color = AppTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "把工资、房租或订阅存成模板，可以快速记账，也可以按周期自动记入。",
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                PrimaryButton(onClick = onCreate) {
                    Icon(MiuixIcons.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.size(7.dp))
                    Text("新建模板")
                }
                Spacer(Modifier.height(80.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "hint") {
                    Text(
                        text = "周期模板到期会自动生成账目；点一下普通模板即可带入金额、分类和备注。",
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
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
    val recurring = template.frequency != RecurrenceFrequency.NONE
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (category != null) {
                CategoryBadge(category = category, size = 42.dp, emojiSize = 19)
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(AppTheme.colorScheme.secondaryContainer, RoundedCornerShape(13.dp)),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = template.name,
                    style = AppTheme.typography.titleMedium,
                    color = AppTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(ledger?.name, category?.name).joinToString(" · "),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoneyFormat.format(template.amountCents, currency),
                    style = AppTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (template.type == EntryType.INCOME) IncomeGreen else AppTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (template.type == EntryType.INCOME) "收入" else "支出",
                    style = AppTheme.typography.labelSmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (template.note.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = template.note,
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (recurring) AppTheme.colorScheme.primaryContainer else AppTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = if (recurring) {
                            "${template.frequency.label} · 下次 ${formatShortTemplateDate(template.nextDueAt)}"
                        } else {
                            "仅手动使用"
                        },
                        style = AppTheme.typography.labelSmall,
                        color = if (recurring) AppTheme.colorScheme.onPrimaryContainer else AppTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onUse,
                    shape = RoundedCornerShape(10.dp),
                    color = AppTheme.colorScheme.primary,
                    contentColor = AppTheme.colorScheme.onPrimary,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(MiuixIcons.Play, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("记一笔", style = AppTheme.typography.labelMedium, color = AppTheme.colorScheme.onPrimary)
                    }
                }
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                    Icon(MiuixIcons.Edit, contentDescription = "编辑模板", tint = AppTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                    Icon(MiuixIcons.Delete, contentDescription = "删除模板", tint = AppTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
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
        SmallTopAppBar(
            title = if (existing == null) "新建模板" else "编辑模板",
            navigationIcon = {
                IconButton(onClick = onBack, enabled = !saving) {
                    Icon(MiuixIcons.Back, contentDescription = "返回模板列表", tint = AppTheme.colorScheme.onSurface)
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            EditorLabel("模板名称")
            AppTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "例如：每月工资、房租、视频会员",
                singleLine = true,
            )

            EditorLabel("所属账本")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ledgers.forEach { item ->
                    MiuixFilterChip(
                        selected = item.id == ledgerId,
                        onClick = {
                            if (item.id != ledgerId) {
                                if (item.currency.decimals != currency.decimals) amountRaw = ""
                                ledgerId = item.id
                            }
                        },
                        label = { Text("${item.name} · ${item.currency.code}", style = AppTheme.typography.labelMedium) },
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
            AppTextField(
                value = amountRaw,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || (it == '.' && currency.decimals > 0) }
                    amountRaw = if (filtered.isEmpty()) "" else MoneyInputRules.append("", filtered, currency.decimals)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "0",
                leadingContent = { Text("${currency.symbol}  ", color = AppTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (currency.decimals == 0) KeyboardType.Number else KeyboardType.Decimal,
                ),
            )

            EditorLabel("分类")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleCategories.forEach { category ->
                    MiuixFilterChip(
                        selected = category.id == categoryId,
                        onClick = { categoryId = category.id },
                        label = { Text("${category.displayIcon} ${category.name}", style = AppTheme.typography.labelMedium) },
                    )
                }
            }

            EditorLabel("账目备注（可选）")
            AppTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "自动记账时会使用这段备注",
                singleLine = true,
            )

            EditorLabel("重复方式")
            TabRowWithContour(
                tabs = RecurrenceFrequency.entries.map {
                    if (it == RecurrenceFrequency.NONE) "不重复" else it.label
                },
                selectedTabIndex = frequency.ordinal,
                onTabSelected = { frequency = RecurrenceFrequency.entries[it] },
                modifier = Modifier.fillMaxWidth(),
            )

            if (frequency != RecurrenceFrequency.NONE) {
                Spacer(Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = if (existing == null) "首次自动记账日期" else "下次自动记账日期",
                        summary = formatTemplateFullDate(startDate),
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Months,
                                contentDescription = null,
                                tint = AppTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp),
                            )
                        },
                        endActions = {
                            Text(
                                text = "修改",
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colorScheme.primary,
                            )
                        },
                        onClick = { showDatePicker = true },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when (frequency) {
                        RecurrenceFrequency.WEEKLY -> "从这一天起每周自动记入一笔；如果错过，下次打开应用时会补记。"
                        RecurrenceFrequency.MONTHLY -> "从这一天起每月自动记入一笔；遇到没有该日期的月份会自动使用月末。"
                        RecurrenceFrequency.YEARLY -> "从这一天起每年自动记入一笔；如果错过，下次打开应用时会补记。"
                        RecurrenceFrequency.NONE -> ""
                    },
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "仅作为快捷模板，不会自动生成账目。",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                onClick = {
                    if (!canSave) return@PrimaryButton
                    saving = true
                    onSave(
                        existing?.id,
                        name.trim(),
                        ledger.id,
                        type,
                        amountCents,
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
            ) {
                if (saving) {
                    Text("保存中…")
                } else {
                    Text(if (existing == null) "保存模板" else "保存修改")
                }
            }
        }
    }

    if (showDatePicker) {
        MiuixDatePickerDialog(
            initialDate = startDate,
            onDateSelected = { pickedDate ->
                startDate = pickedDate
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false },
        )
    }
}

@Composable
private fun TemplateTypeSwitch(selected: EntryType, onSelected: (EntryType) -> Unit) {
    TabRowWithContour(
        tabs = EntryType.entries.map { it.label },
        selectedTabIndex = selected.ordinal,
        onTabSelected = { onSelected(EntryType.entries[it]) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun EditorLabel(text: String) {
    Text(
        text = text,
        style = AppTheme.typography.bodyMedium,
        color = AppTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp),
    )
}

private val templateDateFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy年M月d日")
private val shortTemplateDateFormatter = java.time.format.DateTimeFormatter.ofPattern("M月d日")
private val templateWeekNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

private fun formatShortTemplateDate(epochMillis: Long?): String {
    if (epochMillis == null) return "未安排"
    val date = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val thisYear = LocalDate.now().year
    return if (date.year == thisYear) {
        date.format(shortTemplateDateFormatter)
    } else {
        "${date.year}/${date.monthValue}/${date.dayOfMonth}"
    }
}

private fun formatTemplateFullDate(date: LocalDate): String =
    "${date.format(templateDateFormatter)} · ${templateWeekNames[date.dayOfWeek.value - 1]}"
