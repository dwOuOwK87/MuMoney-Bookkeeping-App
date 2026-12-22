package com.mumoney.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Months
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Copy
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.ExpenseRed
import com.mumoney.app.ui.theme.onSurfaceVariant
import com.mumoney.app.ui.theme.outlineVariant
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mumoney.app.data.Category
import com.mumoney.app.data.Currency
import com.mumoney.app.data.DetailMode
import com.mumoney.app.data.Entry
import com.mumoney.app.data.EntryType
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.MoneyFormat
import com.mumoney.app.ui.AppUiState
import com.mumoney.app.ui.components.CategoryBadge
import com.mumoney.app.ui.components.LedgerHeader
import com.mumoney.app.ui.components.MiuixDatePickerDialog
import com.mumoney.app.ui.components.MonthSelector
import com.mumoney.app.ui.components.PrimaryButton
import com.mumoney.app.ui.theme.IncomeGreen
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.ZoneId

@Composable
fun HomeScreen(
    state: AppUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onModeSelected: (DetailMode) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onWeekDateSelected: (LocalDate) -> Unit,
    onLedgerClick: () -> Unit,
    onEntryClick: (Entry) -> Unit,
    onAddClick: () -> Unit,
    onManageTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ledger = state.activeLedger ?: return
    val zone = remember { ZoneId.systemDefault() }
    val today = LocalDate.now(zone)
    val mode = state.detailMode
    val dayMode = mode == DetailMode.DAY
    val weekMode = mode == DetailMode.WEEK
    val weekStart = remember(state.selectedDate) {
        state.selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekEnd = weekStart.plusDays(6)
    val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    var showDatePicker by remember { mutableStateOf(false) }

    val visibleEntries = remember(state.entries, mode, state.selectedDate, weekStart, weekEnd, zone) {
        when (mode) {
            DetailMode.DAY -> state.entries.filter {
                Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate() == state.selectedDate
            }
            DetailMode.WEEK -> state.entries.filter {
                val date = Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate()
                !date.isBefore(weekStart) && !date.isAfter(weekEnd)
            }
            DetailMode.MONTH -> state.entries
        }
    }
    val incomeCents = visibleEntries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
    val expenseCents = visibleEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    val grouped = remember(visibleEntries, mode, state.selectedDate, zone) {
        if (mode == DetailMode.DAY) {
            if (visibleEntries.isEmpty()) emptyList() else listOf(state.selectedDate to visibleEntries)
        } else {
            visibleEntries
                .groupBy { Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate() }
                .toList()
                .sortedByDescending { it.first }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LedgerHeader(
                    ledger = ledger,
                    onClick = onLedgerClick,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(12.dp))
                Surface(
                    onClick = onManageTemplates,
                    shape = RoundedCornerShape(14.dp),
                    color = AppTheme.colorScheme.surfaceContainer,
                    contentColor = AppTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Copy,
                            contentDescription = null,
                            tint = AppTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "模板",
                            style = AppTheme.typography.labelLarge,
                            color = AppTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        item(key = "mode") {
            TabRowWithContour(
                tabs = DetailMode.entries.map { it.label },
                selectedTabIndex = mode.ordinal,
                onTabSelected = { onModeSelected(DetailMode.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(key = "period") {
            val resumeLabel = when {
                dayMode && state.selectedDate != today -> "今天"
                weekMode && weekStart != currentWeekStart -> "本周"
                else -> null
            }
            when (mode) {
                DetailMode.DAY -> DaySelector(
                    date = state.selectedDate,
                    today = today,
                    onPrevious = onPreviousDay,
                    onNext = onNextDay,
                    onPickDate = { showDatePicker = true },
                    resumeLabel = resumeLabel,
                    onResume = { onDateSelected(today) },
                    modifier = Modifier.fillMaxWidth(),
                )
                DetailMode.WEEK -> WeekSelector(
                    weekStart = weekStart,
                    weekEnd = weekEnd,
                    today = today,
                    onPrevious = onPreviousWeek,
                    onNext = onNextWeek,
                    onPickDate = { showDatePicker = true },
                    resumeLabel = resumeLabel,
                    onResume = { onWeekDateSelected(today) },
                    modifier = Modifier.fillMaxWidth(),
                )
                DetailMode.MONTH -> MonthSelector(
                    month = state.month,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item(key = "summary") {
            SummaryCard(
                ledger = ledger,
                label = when (mode) {
                    DetailMode.DAY -> "${state.selectedDate.monthValue}月${state.selectedDate.dayOfMonth}日结余"
                    DetailMode.WEEK -> "${weekRangeText(weekStart, weekEnd)}结余"
                    DetailMode.MONTH -> "${state.month.monthValue}月结余"
                },
                incomeCents = incomeCents,
                expenseCents = expenseCents,
            )
        }

        if (visibleEntries.isEmpty()) {
            item(key = "empty") {
                EmptyPeriodState(mode = mode, onAddClick = onAddClick)
            }
        } else {
            item(key = "list_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (mode) {
                            DetailMode.DAY -> "当日明细"
                            DetailMode.WEEK -> "当周明细"
                            DetailMode.MONTH -> "本月明细"
                        },
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AppTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "${visibleEntries.size} 笔",
                            style = AppTheme.typography.labelSmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (dayMode) "点账目可编辑" else "点日期看当天",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(grouped, key = { it.first.toEpochDay() }) { (date, entries) ->
                DayGroup(
                    date = date,
                    entries = entries,
                    currency = ledger.currency,
                    categoryFor = state::category,
                    onEntryClick = onEntryClick,
                    showDateHeader = !dayMode,
                    onDateClick = if (dayMode) null else ({ onDateSelected(date) }),
                    today = today,
                )
            }
        }
    }

    if (showDatePicker) {
        MiuixDatePickerDialog(
            initialDate = state.selectedDate,
            onDateSelected = { pickedDate ->
                if (weekMode) onWeekDateSelected(pickedDate) else onDateSelected(pickedDate)
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false },
        )
    }
}

@Composable
private fun DaySelector(
    date: LocalDate,
    today: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit,
    resumeLabel: String?,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateText = if (date.year == today.year) {
        "${date.monthValue}月${date.dayOfMonth}日"
    } else {
        "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    }
    val weekday = weekNames[date.dayOfWeek.value - 1]
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AppTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(38.dp)) {
                Icon(
                    MiuixIcons.ChevronBackward,
                    contentDescription = "前一天",
                    tint = AppTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onPickDate)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    MiuixIcons.Months,
                    contentDescription = null,
                    tint = AppTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "$dateText · $weekday",
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (resumeLabel != null) {
                Surface(
                    onClick = onResume,
                    shape = RoundedCornerShape(9.dp),
                    color = AppTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = resumeLabel,
                        style = AppTheme.typography.labelSmall,
                        color = AppTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                Icon(
                    MiuixIcons.ChevronForward,
                    contentDescription = "后一天",
                    tint = AppTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun WeekSelector(
    weekStart: LocalDate,
    weekEnd: LocalDate,
    today: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit,
    resumeLabel: String?,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val range = weekRangeText(weekStart, weekEnd)
    val label = if (weekStart == currentWeekStart) "本周 · $range" else range
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AppTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(38.dp)) {
                Icon(
                    MiuixIcons.ChevronBackward,
                    contentDescription = "前一周",
                    tint = AppTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onPickDate)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    MiuixIcons.Months,
                    contentDescription = null,
                    tint = AppTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (resumeLabel != null) {
                Surface(
                    onClick = onResume,
                    shape = RoundedCornerShape(9.dp),
                    color = AppTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = resumeLabel,
                        style = AppTheme.typography.labelSmall,
                        color = AppTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                Icon(
                    MiuixIcons.ChevronForward,
                    contentDescription = "后一周",
                    tint = AppTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun weekRangeText(start: LocalDate, end: LocalDate): String = when {
    start.year == end.year && start.monthValue == end.monthValue ->
        "${start.monthValue}月${start.dayOfMonth}日–${end.dayOfMonth}日"
    start.year == end.year ->
        "${start.monthValue}月${start.dayOfMonth}日–${end.monthValue}月${end.dayOfMonth}日"
    else ->
        "${start.year}年${start.monthValue}月${start.dayOfMonth}日–${end.year}年${end.monthValue}月${end.dayOfMonth}日"
}

@Composable
private fun SummaryCard(
    ledger: Ledger,
    label: String,
    incomeCents: Long,
    expenseCents: Long,
) {
    val net = incomeCents - expenseCents
    val totalVolume = incomeCents + expenseCents

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AppTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = ledger.currency.code,
                    style = AppTheme.typography.labelSmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = MoneyFormat.format(net, ledger.currency),
            style = AppTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
            color = if (net < 0L) ExpenseRed else AppTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (totalVolume > 0L) {
            val incomeFraction = (incomeCents.toFloat() / totalVolume.toFloat()).coerceIn(0f, 1f)
            val expenseFraction = 1f - incomeFraction
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(if (incomeCents > 0L && expenseCents > 0L) 3.dp else 0.dp),
            ) {
                if (incomeCents > 0L) {
                    Box(
                        modifier = Modifier
                            .weight(incomeFraction.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .background(IncomeGreen, CircleShape),
                    )
                }
                if (expenseCents > 0L) {
                    Box(
                        modifier = Modifier
                            .weight(expenseFraction.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .background(ExpenseRed, CircleShape),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = AppTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryFigure(
                label = "收入",
                dotColor = IncomeGreen,
                amount = MoneyFormat.format(incomeCents, ledger.currency, showPositiveSign = true),
                amountColor = IncomeGreen,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(AppTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            )
            SummaryFigure(
                label = "支出",
                dotColor = ExpenseRed,
                amount = MoneyFormat.format(-expenseCents, ledger.currency),
                amountColor = AppTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryFigure(
    label: String,
    dotColor: androidx.compose.ui.graphics.Color,
    amount: String,
    amountColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = AppTheme.typography.labelMedium,
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = amount,
            style = AppTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = amountColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyPeriodState(mode: DetailMode, onAddClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .background(AppTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.Notes,
                    contentDescription = null,
                    tint = AppTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = when (mode) {
                    DetailMode.DAY -> "这一天还没有账目"
                    DetailMode.WEEK -> "这一周还没有账目"
                    DetailMode.MONTH -> "这个月还没有账目"
                },
                style = AppTheme.typography.titleMedium,
                color = AppTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = when (mode) {
                    DetailMode.DAY -> "点「记一笔」，日期会自动选在这一天。"
                    DetailMode.WEEK -> "点「记一笔」，日期会自动选在这一周。"
                    DetailMode.MONTH -> "点「记一笔」，几秒就能记好。"
                },
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            PrimaryButton(onClick = onAddClick) {
                Icon(MiuixIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("记一笔")
            }
        }
    }
}

@Composable
private fun DayGroup(
    date: LocalDate,
    entries: List<Entry>,
    currency: Currency,
    categoryFor: (Long) -> Category?,
    onEntryClick: (Entry) -> Unit,
    showDateHeader: Boolean,
    onDateClick: (() -> Unit)?,
    today: LocalDate,
) {
    val dayExpense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            if (showDateHeader) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (onDateClick != null) {
                                Modifier.clickable(onClick = onDateClick)
                            } else {
                                Modifier
                            },
                        )
                        .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = dateTitle(date, today),
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.weight(1f))
                    if (dayExpense > 0L) {
                        Text(
                            text = "支出 ${MoneyFormat.format(dayExpense, currency)}",
                            style = AppTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = AppTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onDateClick != null) {
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = MiuixIcons.ChevronForward,
                            contentDescription = "查看当天明细",
                            tint = AppTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = AppTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
            }
            entries.forEachIndexed { index, entry ->
                EntryRow(
                    entry = entry,
                    category = categoryFor(entry.categoryId),
                    currency = currency,
                    onClick = { onEntryClick(entry) },
                )
                if (index != entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                        thickness = 1.dp,
                        color = AppTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun EntryRow(
    entry: Entry,
    category: Category?,
    currency: Currency,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (category != null) {
            CategoryBadge(category = category)
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AppTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("·", style = AppTheme.typography.titleLarge)
            }
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = category?.name ?: "未分类",
                style = AppTheme.typography.titleSmall,
                color = AppTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.note.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.note,
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.size(10.dp))
        val income = entry.type == EntryType.INCOME
        Text(
            text = MoneyFormat.format(
                cents = if (income) entry.amountCents else -entry.amountCents,
                currency = currency,
                showPositiveSign = income,
            ),
            style = AppTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = if (income) IncomeGreen else AppTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

private val weekNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

private fun dateTitle(date: LocalDate, today: LocalDate): String {
    val weekday = weekNames[date.dayOfWeek.value - 1]
    val datePart = if (date.year == today.year) "${date.monthValue}月${date.dayOfMonth}日" else "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    return when (date) {
        today -> "今天 · $datePart"
        today.minusDays(1) -> "昨天 · $datePart"
        else -> "$datePart · $weekday"
    }
}
