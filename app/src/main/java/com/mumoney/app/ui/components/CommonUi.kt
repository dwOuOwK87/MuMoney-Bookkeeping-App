package com.mumoney.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mumoney.app.data.Category
import com.mumoney.app.data.Ledger
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.onSurfaceVariant
import java.time.YearMonth
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference

/**
 * Compact ledger selector pill used in the top header of Details and Stats.
 */
@Composable
fun LedgerHeader(
    ledger: Ledger,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = AppTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(Color(ledger.accentArgb), CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = ledger.name,
                style = AppTheme.typography.titleMedium,
                color = AppTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = MiuixIcons.ChevronForward,
                contentDescription = "切换账本",
                tint = AppTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(15.dp)
                    .rotate(90f),
            )
        }
    }
}

@Composable
fun MonthSelector(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
) {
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
                    imageVector = MiuixIcons.ChevronBackward,
                    contentDescription = "上个月",
                    tint = AppTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = "${month.year}年${month.monthValue}月",
                style = AppTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = AppTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            if (trailingAction != null) {
                trailingAction()
            }
            IconButton(onClick = onNext, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = MiuixIcons.ChevronForward,
                    contentDescription = "下个月",
                    tint = AppTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun CategoryBadge(
    category: Category,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    emojiSize: Int = 19,
) {
    val tint = Color(category.tintArgb)
    Box(
        modifier = modifier
            .size(size)
            .background(tint.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = category.displayIcon,
            fontSize = emojiSize.sp,
            lineHeight = (emojiSize + 2).sp,
            color = AppTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun LedgerSwitcherSheet(
    ledgers: List<Ledger>,
    activeLedgerId: Long?,
    onSelect: (Ledger) -> Unit,
    onManage: () -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayBottomSheet(
        show = true,
        title = "切换账本",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
        ) {
            Text(
                text = "每个账本的账目与统计彼此独立",
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(vertical = 4.dp),
            ) {
                ledgers.forEach { ledger ->
                    val selected = ledger.id == activeLedgerId
                    RadioButtonPreference(
                        title = ledger.name,
                        summary = "${ledger.currency.code} · ${ledger.currency.displayName}",
                        selected = selected,
                        onClick = { onSelect(ledger) },
                        radioButtonLocation = RadioButtonLocation.End,
                        startAction = {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color(ledger.accentArgb), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ledger.name.take(1),
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.sp,
                                )
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.size(14.dp))
            TonalButton(
                onClick = onManage,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(MiuixIcons.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("管理全部账本")
            }
        }
    }
}
