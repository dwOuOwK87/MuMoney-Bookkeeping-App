package com.mumoney.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                Text(
                    text = "收支统计",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "month") {
            MonthSelector(
                month = state.month,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item(key = "toggle") {
            StatsTypeSwitch(selected = type, onSelected = { type = it })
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
            val accent = if (type == EntryType.EXPENSE) ExpenseRed else IncomeGreen
            item(key = "chart") {
                ChartCard(
                    monthLabel = "${state.month.monthValue}月${type.label}构成",
                    totalCents = totalCents,
                    type = type,
                    items = items,
                    currency = ledger.currency,
                )
            }
            item(key = "breakdown_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "分类明细",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${items.size} 个分类",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(items, key = { _, item -> item.category.id }) { _, item ->
                BreakdownRow(item = item, currency = ledger.currency, accent = accent)
            }
        }
    }
}

@Composable
private fun StatsTypeSwitch(selected: EntryType, onSelected: (EntryType) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            EntryType.entries.forEach { type ->
                val active = type == selected
                val activeColor = if (type == EntryType.EXPENSE) ExpenseRed else IncomeGreen
                Surface(
                    onClick = { onSelected(type) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) activeColor else Color.Transparent,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = type.label,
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
private fun ChartCard(
    monthLabel: String,
    totalCents: Long,
    type: EntryType,
    items: List<BreakdownItem>,
    currency: com.mumoney.app.data.Currency,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val accent = if (type == EntryType.EXPENSE) ExpenseRed else IncomeGreen
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier.size(208.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 25.dp.toPx()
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
                        val gap = if (items.size > 1) 4f else 0f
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
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = MoneyFormat.format(totalCents, currency),
                        style = TextStyle(
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    item: BreakdownItem,
    currency: com.mumoney.app.data.Currency,
    accent: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.44f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryBadge(category = item.category)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.category.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = MoneyFormat.format(item.amountCents, currency),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color(item.category.tintArgb).copy(alpha = 0.17f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(item.fraction.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Color(item.category.tintArgb), CircleShape),
                        )
                    }
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f%% · %d笔", item.fraction * 100f, item.count),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStats(type: EntryType) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.62f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.76f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PieChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(15.dp))
            Text(
                text = "这个月还没有${type.label}记录",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = "记下账目后，这里会自动生成分类统计。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
