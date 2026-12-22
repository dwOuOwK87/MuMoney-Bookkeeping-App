package com.mumoney.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.GridView
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.onSurfaceVariant
import com.mumoney.app.ui.theme.outlineVariant
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mumoney.app.data.Category
import com.mumoney.app.data.EntryType
import com.mumoney.app.data.MoneyFormat
import com.mumoney.app.ui.AppUiState
import com.mumoney.app.ui.components.CategoryBadge
import com.mumoney.app.ui.components.LedgerHeader
import com.mumoney.app.ui.components.MonthSelector
import com.mumoney.app.ui.theme.ExpenseRed
import com.mumoney.app.ui.theme.IncomeGreen
import java.util.Locale

private data class BreakdownItem(
    val category: Category,
    val amountCents: Long,
    val count: Int,
    val fraction: Float,
)

@Composable
fun StatsScreen(
    state: AppUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onLedgerClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ledger = state.activeLedger ?: return
    var type by rememberSaveable { mutableStateOf(EntryType.EXPENSE) }

    val totalCents = remember(state.entries, type) {
        state.entries.filter { it.type == type }.sumOf { it.amountCents }
    }
    val breakdown = remember(state.entries, state.categories, type) {
        state.entries
            .asSequence()
            .filter { it.type == type }
            .groupBy { it.categoryId }
            .mapNotNull { (categoryId, entries) ->
                val category = state.category(categoryId) ?: return@mapNotNull null
                val amount = entries.sumOf { it.amountCents }
                category to Pair(amount, entries.size)
            }
            .sortedByDescending { it.second.first }
            .map { (category, pair) ->
                Triple(category, pair.first, pair.second)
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
                Text(
                    text = "收支统计",
                    style = AppTheme.typography.labelLarge,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "toggle") {
            StatsTypeSwitch(selected = type, onSelected = { type = it })
        }

        item(key = "month") {
            MonthSelector(
                month = state.month,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (totalCents <= 0L || breakdown.isEmpty()) {
            item(key = "empty") {
                EmptyStats(type = type)
            }
        } else {
            val items = breakdown.map { (category, amount, count) ->
                BreakdownItem(
                    category = category,
                    amountCents = amount,
                    count = count,
                    fraction = amount.toFloat() / totalCents.toFloat(),
                )
            }
            val totalCount = items.sumOf { it.count }
            item(key = "chart") {
                ChartCard(
                    monthLabel = "${state.month.monthValue}月${type.label}构成",
                    totalCents = totalCents,
                    totalCount = totalCount,
                    type = type,
                    items = items,
                    currency = ledger.currency,
                )
            }
            item(key = "breakdown_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "分类明细",
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${items.size} 个分类",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "breakdown_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    items.forEachIndexed { index, item ->
                        BreakdownRow(item = item, currency = ledger.currency)
                        if (index != items.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                                thickness = 1.dp,
                                color = AppTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsTypeSwitch(selected: EntryType, onSelected: (EntryType) -> Unit) {
    TabRowWithContour(
        tabs = EntryType.entries.map { it.label },
        selectedTabIndex = selected.ordinal,
        onTabSelected = { onSelected(EntryType.entries[it]) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartCard(
    monthLabel: String,
    totalCents: Long,
    totalCount: Int,
    type: EntryType,
    items: List<BreakdownItem>,
    currency: com.mumoney.app.data.Currency,
) {
    val trackColor = AppTheme.colorScheme.secondaryContainer
    val accent = if (type == EntryType.EXPENSE) ExpenseRed else IncomeGreen
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = monthLabel,
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${items.size} 类 · $totalCount 笔",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier.size(188.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 22.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth),
                    )
                    var cursor = -90f
                    items.forEach { item ->
                        val rawSweep = item.fraction * 360f
                        val gap = if (items.size > 1) 3.5f else 0f
                        val sweep = (rawSweep - gap).coerceAtLeast(0.8f)
                        drawArc(
                            color = Color(item.category.tintArgb),
                            startAngle = cursor + gap / 2f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = strokeWidth,
                                cap = if (items.size == 1) StrokeCap.Round else StrokeCap.Butt,
                            ),
                        )
                        cursor += rawSweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "总${type.label}",
                        style = AppTheme.typography.labelMedium,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = MoneyFormat.format(totalCents, currency),
                        style = AppTheme.typography.titleLarge.copy(
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.take(5).forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AppTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(item.category.tintArgb), CircleShape),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${item.category.name} ${String.format(Locale.US, "%.0f%%", item.fraction * 100f)}",
                                style = AppTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = AppTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    item: BreakdownItem,
    currency: com.mumoney.app.data.Currency,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBadge(category = item.category)
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.category.name,
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = MoneyFormat.format(item.amountCents, currency),
                    style = AppTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = AppTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(7.dp))
            LinearProgressIndicator(
                progress = item.fraction.coerceIn(0f, 1f),
                height = 5.dp,
                modifier = Modifier.fillMaxWidth(),
                colors = ProgressIndicatorDefaults.progressIndicatorColors(
                    foregroundColor = Color(item.category.tintArgb),
                    backgroundColor = AppTheme.colorScheme.secondaryContainer,
                ),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = String.format(Locale.US, "%.1f%% · %d 笔", item.fraction * 100f, item.count),
                style = AppTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyStats(type: EntryType) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(AppTheme.colorScheme.secondaryContainer, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.GridView,
                    contentDescription = null,
                    tint = AppTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(15.dp))
            Text(
                text = "这个月还没有${type.label}记录",
                style = AppTheme.typography.titleMedium,
                color = AppTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = "记下账目后，这里会自动生成分类统计。",
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
