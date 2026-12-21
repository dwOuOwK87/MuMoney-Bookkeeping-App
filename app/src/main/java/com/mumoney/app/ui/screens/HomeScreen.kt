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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalProvidableLocaleList
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale as ComposeLocale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mumoney.app.data.Category
import com.mumoney.app.data.Currency
import com.mumoney.app.data.DetailMode
import com.mumoney.app.data.Entry
import com.mumoney.app.data.EntryType
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.MoneyFormat
import com.mumoney.app.ui.AppUiState
import com.mumoney.app.ui.components.CategoryBadge
import com.mumoney.app.ui.components.ChineseDatePickerFormatter
import com.mumoney.app.ui.components.LedgerHeader
import com.mumoney.app.ui.components.MonthSelector
import com.mumoney.app.ui.theme.IncomeGreen
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LedgerHeader(
                    ledger = ledger,
                    onClick = onLedgerClick,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onManageTemplates,
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(5.dp))
                        Text(
                            text = "模板",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        item(key = "mode") {
            DetailModeBar(
                mode = mode,
                resumeLabel = when {
                    dayMode && state.selectedDate != today -> "回到今天"
                    weekMode && weekStart != currentWeekStart -> "回到本周"
                    else -> null
                },
                onModeSelected = onModeSelected,
                onResume = {
                    if (weekMode) onWeekDateSelected(today) else onDateSelected(today)
                },
            )
        }

        item(key = "period") {
            when (mode) {
                DetailMode.DAY -> DaySelector(
                    date = state.selectedDate,
                    today = today,
                    onPrevious = onPreviousDay,
                    onNext = onNextDay,
                    onPickDate = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                DetailMode.WEEK -> WeekSelector(
                    weekStart = weekStart,
                    weekEnd = weekEnd,
                    today = today,
                    onPrevious = onPreviousWeek,
                    onNext = onNextWeek,
                    onPickDate = { showDatePicker = true },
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
                        .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (mode) {
                            DetailMode.DAY -> "当日明细"
                            DetailMode.WEEK -> "当周明细"
                            DetailMode.MONTH -> "本月明细"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                    ) {
                        Text(
                            text = "${visibleEntries.size} 笔",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (dayMode) "点账目可编辑" else "点日期可看当天明细",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        val initialMillis = state.selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        CompositionLocalProvider(
            LocalProvidableLocaleList provides LocaleList(ComposeLocale(Locale.SIMPLIFIED_CHINESE)),
        ) {
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                if (weekMode) onWeekDateSelected(pickedDate) else onDateSelected(pickedDate)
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
                            text = if (weekMode) "查看哪一周的明细" else "查看哪一天的明细",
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
private fun DetailModeBar(
    mode: DetailMode,
    resumeLabel: String?,
    onModeSelected: (DetailMode) -> Unit,
    onResume: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                DetailMode.entries.forEach { item ->
                    val active = item == mode
                    Surface(
                        onClick = { onModeSelected(item) },
                        modifier = Modifier
                            .width(76.dp)
                            .height(36.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (resumeLabel != null) {
            TextButton(
                onClick = onResume,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(resumeLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun DaySelector(
    date: LocalDate,
    today: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateText = if (date.year == today.year) {
        "${date.monthValue}月${date.dayOfMonth}日"
    } else {
        "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    }
    val weekday = weekNames[date.dayOfWeek.value - 1]
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "前一天",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = onPickDate,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(13.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(7.dp))
                    Text(
                        text = "$dateText · $weekday",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "后一天",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    modifier: Modifier = Modifier,
) {
    val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val range = weekRangeText(weekStart, weekEnd)
    val label = if (weekStart == currentWeekStart) "本周 · $range" else range
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "前一周",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = onPickDate,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(13.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(7.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "后一周",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val accent = Color(ledger.accentArgb)
    val start = lerp(accent, Color.Black, 0.30f)
    val cream = Color(0xFFFFF8E9)
    val net = incomeCents - expenseCents

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.linearGradient(listOf(start, accent))),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 40.dp, y = (-50).dp)
                    .size(156.dp)
                    .background(Color.White.copy(alpha = 0.07f), CircleShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-42).dp, y = 52.dp)
                    .size(112.dp)
                    .background(Color.White.copy(alpha = 0.045f), CircleShape),
            )

            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = cream.copy(alpha = 0.76f),
                    )
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = ledger.currency.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = cream.copy(alpha = 0.92f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = MoneyFormat.format(net, ledger.currency),
                    style = TextStyle(
                        color = cream,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        lineHeight = 42.sp,
                        letterSpacing = (-0.4).sp,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
                Spacer(Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.15f)),
                )
                Spacer(Modifier.height(15.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SummaryFigure(
                        label = "收入",
                        amount = MoneyFormat.format(incomeCents, ledger.currency, showPositiveSign = true),
                        dotColor = Color(0xFF9FE3CB),
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(Color.White.copy(alpha = 0.15f)),
                    )
                    SummaryFigure(
                        label = "支出",
                        amount = MoneyFormat.format(-expenseCents, ledger.currency),
                        dotColor = Color(0xFFFFB7A3),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryFigure(
    label: String,
    amount: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val cream = Color(0xFFFFF8E9)
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(dotColor, CircleShape))
            Spacer(Modifier.size(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = cream.copy(alpha = 0.68f),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = cream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyPeriodState(mode: DetailMode, onAddClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.62f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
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
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = when (mode) {
                    DetailMode.DAY -> "点「记一笔」，日期会自动选在这一天。"
                    DetailMode.WEEK -> "点「记一笔」，日期会自动选在这一周。"
                    DetailMode.MONTH -> "点「记一笔」，几秒就能记好。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            FilledTonalButton(onClick = onAddClick, shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)),
    ) {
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
                        .padding(start = 18.dp, end = 14.dp, top = 15.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = dateTitle(date, today),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.weight(1f))
                    if (dayExpense > 0L) {
                        Text(
                            text = "支出 ${MoneyFormat.format(dayExpense, currency)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onDateClick != null) {
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "查看当天明细",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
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
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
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
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("·", style = MaterialTheme.typography.titleLarge)
            }
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = category?.name ?: "未分类",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.note.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = if (income) IncomeGreen else MaterialTheme.colorScheme.onSurface,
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
