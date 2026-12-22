package com.mumoney.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.ExpenseRed
import com.mumoney.app.ui.theme.onSurfaceVariant
import com.mumoney.app.ui.theme.outlineVariant
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mumoney.app.data.Currency
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.LedgerAccentColors
import com.mumoney.app.data.LedgerAccentNames
import com.mumoney.app.data.LedgerMonthSummary
import com.mumoney.app.data.MoneyFormat
import com.mumoney.app.ui.AppUiState
import com.mumoney.app.ui.theme.IncomeGreen
import com.mumoney.app.ui.components.AppTextField
import com.mumoney.app.ui.components.MiuixFilterChip
import com.mumoney.app.ui.components.PrimaryButton
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet

@Composable
fun LedgersScreen(
    state: AppUiState,
    onOpenLedger: (Ledger) -> Unit,
    onAddLedger: () -> Unit,
    onEditLedger: (Ledger) -> Unit,
    onDeleteLedger: (Ledger) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = MiuixScrollBehavior()
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = "我的账本",
            largeTitle = "我的账本",
            scrollBehavior = scrollBehavior,
            actions = {
                IconButton(
                    onClick = onAddLedger,
                    modifier = Modifier.padding(end = 12.dp),
                ) {
                    Icon(
                        imageVector = MiuixIcons.Add,
                        contentDescription = "新建账本",
                        tint = AppTheme.colorScheme.onSurface,
                    )
                }
            },
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.ledgers, key = { it.id }) { ledger ->
                LedgerCard(
                    ledger = ledger,
                    active = ledger.id == state.activeLedgerId,
                    summary = state.summaries[ledger.id] ?: LedgerMonthSummary(),
                    canDelete = state.ledgers.size > 1,
                    onOpen = { onOpenLedger(ledger) },
                    onEdit = { onEditLedger(ledger) },
                    onDelete = { onDeleteLedger(ledger) },
                )
            }
        }
    }
}


@Composable
private fun LedgerCard(
    ledger: Ledger,
    active: Boolean,
    summary: LedgerMonthSummary,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember(ledger.id) { mutableStateOf(false) }
    val accent = Color(ledger.accentArgb)
    val netCents = summary.incomeCents - summary.expenseCents

    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accent, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ledger.name.take(1),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                )
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ledger.name,
                        style = AppTheme.typography.titleMedium,
                        color = AppTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (active) {
                        Spacer(Modifier.size(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AppTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "当前",
                                style = AppTheme.typography.labelSmall,
                                color = AppTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${ledger.currency.code} · ${ledger.currency.displayName}",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = MiuixIcons.More,
                    contentDescription = "账本操作",
                    tint = AppTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = AppTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LedgerMetricColumn(
                label = "本月支出",
                amount = MoneyFormat.format(summary.expenseCents, ledger.currency),
                color = AppTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(AppTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            )
            LedgerMetricColumn(
                label = "本月收入",
                amount = MoneyFormat.format(summary.incomeCents, ledger.currency),
                color = IncomeGreen,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(AppTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            )
            LedgerMetricColumn(
                label = "本月结余",
                amount = MoneyFormat.format(netCents, ledger.currency),
                color = if (netCents < 0L) ExpenseRed else AppTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (menuOpen) {
        OverlayBottomSheet(
            show = true,
            title = "账本操作",
            onDismissRequest = { menuOpen = false },
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp),
            ) {
                BasicComponent(
                    title = "编辑账本",
                    startAction = {
                        Icon(MiuixIcons.Edit, contentDescription = null, tint = AppTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                    },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    },
                )
                BasicComponent(
                    title = if (canDelete) "删除账本" else "至少保留一本",
                    startAction = {
                        Icon(
                            MiuixIcons.Delete,
                            contentDescription = null,
                            tint = if (canDelete) AppTheme.colorScheme.error else AppTheme.colorScheme.disabledOnSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                    enabled = canDelete,
                )
            }
        }
    }
}
@Composable
private fun LedgerMetricColumn(
    label: String,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = AppTheme.typography.labelSmall,
            color = AppTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = amount,
            style = AppTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerEditorSheet(
    existing: Ledger?,
    onDismiss: () -> Unit,
    onSave: (String, Currency, Int, (Boolean) -> Unit) -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var currency by remember(existing?.id) { mutableStateOf(existing?.currency ?: Currency.CNY) }
    var colorIndex by remember(existing?.id) {
        mutableStateOf(existing?.colorIndex ?: 0)
    }
    var saving by remember { mutableStateOf(false) }

    OverlayBottomSheet(
        show = true,
        title = if (existing == null) "新建账本" else "编辑账本",
        onDismissRequest = { if (!saving) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 6.dp)
                .padding(bottom = 18.dp),
        ) {
            Text(
                text = if (existing == null) "给这本账起个名字，再选一种记账币种。" else "可以修改账本名称和代表色。",
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))

            Text(
                text = "账本名称",
                style = AppTheme.typography.labelLarge,
                color = AppTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            AppTextField(
                value = name,
                onValueChange = { value -> name = value.take(16) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "例如：旅行、装修、家庭",
                singleLine = true,
            )

            Spacer(Modifier.height(20.dp))
            Text(
                text = "记账币种",
                style = AppTheme.typography.labelLarge,
                color = AppTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            if (existing == null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Currency.entries.forEach { item ->
                        MiuixFilterChip(
                            selected = item == currency,
                            onClick = { currency = item },
                            label = { Text("${item.code} · ${item.displayName}", style = AppTheme.typography.labelMedium) },
                            leadingIcon = if (item == currency) {
                                { Icon(MiuixIcons.Ok, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AppTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                ) {
                    Text(
                        text = "${existing.currency.code} · ${existing.currency.displayName}　已有账目后币种不可更改",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "代表色",
                style = AppTheme.typography.labelLarge,
                color = AppTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LedgerAccentColors.forEachIndexed { index, argb ->
                    val selected = index == colorIndex
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .then(
                                if (selected) Modifier.border(2.dp, Color(argb), CircleShape) else Modifier,
                            )
                            .padding(if (selected) 4.dp else 1.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .clickable { colorIndex = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = "已选择${LedgerAccentNames[index]}",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))
            PrimaryButton(
                onClick = {
                    if (saving || name.isBlank()) return@PrimaryButton
                    saving = true
                    onSave(name.trim(), currency, colorIndex) { success ->
                        saving = false
                        if (success) {
                            onDismiss()
                        }
                    }
                },
                enabled = name.isNotBlank() && !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (saving) {
                    Text("保存中…")
                } else {
                    Text(if (existing == null) "创建账本" else "保存修改")
                }
            }
        }
    }
}
