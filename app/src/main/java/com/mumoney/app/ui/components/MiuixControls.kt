package com.mumoney.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.onSurfaceVariant
import java.time.LocalDate
import java.time.YearMonth
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.LocalContentColor

enum class ActionButtonStyle { Secondary, Primary, Destructive }

/** A Miuix pill button for dialog and inline actions. */
@Composable
fun ActionTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: ActionButtonStyle = ActionButtonStyle.Secondary,
) {
    val colors = when (style) {
        ActionButtonStyle.Secondary -> ButtonDefaults.textButtonColors()
        ActionButtonStyle.Primary -> ButtonDefaults.textButtonColorsPrimary()
        ActionButtonStyle.Destructive -> ButtonDefaults.textButtonColors(
            color = AppTheme.colorScheme.errorContainer,
            textColor = AppTheme.colorScheme.error,
            disabledColor = AppTheme.colorScheme.secondaryContainer,
            disabledTextColor = AppTheme.colorScheme.disabledOnSurface,
        )
    }
    TextButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 14.dp,
        minWidth = 56.dp,
        minHeight = 40.dp,
        colors = colors,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** Primary action button backed by Miuix's filled button. */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 16.dp,
        colors = ButtonDefaults.buttonColorsPrimary(),
        content = content,
    )
}

/** Neutral secondary button matching Miuix's gray Button style. */
@Composable
fun TonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 16.dp,
        colors = ButtonDefaults.buttonColors(),
        content = content,
    )
}

/** Crisp Miuix selectable pill used for currency and category choices. */
@Composable
fun MiuixFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val bg = if (selected) AppTheme.colorScheme.primaryContainer else AppTheme.colorScheme.secondaryContainer
    val fg = if (selected) AppTheme.colorScheme.onPrimaryContainer else AppTheme.colorScheme.onSurfaceSecondary
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        contentColor = fg,
        border = if (selected) BorderStroke(1.dp, AppTheme.colorScheme.primary.copy(alpha = 0.55f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides fg) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.size(5.dp))
                }
                label()
            }
        }
    }
}

/** Miuix text field with optional floating label, error styling and helper copy. */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    cornerRadius: Dp = 16.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    Column(modifier = modifier) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            insideMargin = DpSize(16.dp, 14.dp),
            colors = if (isError) {
                TextFieldDefaults.textFieldColors(
                    backgroundColor = AppTheme.colorScheme.errorContainer,
                    labelColor = AppTheme.colorScheme.error,
                    borderColor = AppTheme.colorScheme.error,
                )
            } else {
                TextFieldDefaults.textFieldColors()
            },
            cornerRadius = cornerRadius,
            label = label ?: placeholder.orEmpty(),
            useLabelAsPlaceholder = label == null,
            textStyle = AppTheme.typography.bodyLarge.copy(color = AppTheme.colorScheme.onSurface),
            keyboardOptions = keyboardOptions,
            leadingIcon = leadingContent,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            visualTransformation = visualTransformation,
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = AppTheme.typography.bodySmall,
                color = if (isError) AppTheme.colorScheme.error else AppTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp),
            )
        }
    }
}

/** Miuix overlay dialog with the app's two-action footer. */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    message: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    OverlayDialog(
        show = true,
        title = title,
        summary = message,
        onDismissRequest = onDismissRequest,
    ) {
        if (content != null) {
            Column {
                if (message != null) Spacer(Modifier.size(10.dp))
                content()
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (dismissButton != null) {
                Box(Modifier.weight(1f)) { dismissButton() }
            }
            Box(Modifier.weight(1f)) { confirmButton() }
        }
    }
}

/**
 * Monday-first Chinese calendar dialog styled with Miuix surfaces, quick "今天" jump,
 * and distinct today/selected indicators.
 */
@Composable
fun MiuixDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var selectedDate by remember(initialDate) { mutableStateOf(initialDate) }
    var visibleMonth by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    val showTodayJump = visibleMonth != currentMonth || selectedDate != today

    OverlayDialog(
        show = true,
        title = "选择日期",
        onDismissRequest = onDismissRequest,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(MiuixIcons.ChevronBackward, contentDescription = "上个月", tint = AppTheme.colorScheme.onSurface)
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${visibleMonth.year}年${visibleMonth.monthValue}月",
                            style = AppTheme.typography.titleMedium,
                            color = AppTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (showTodayJump) {
                            Surface(
                                onClick = {
                                    selectedDate = today
                                    visibleMonth = currentMonth
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = AppTheme.colorScheme.primaryContainer,
                                contentColor = AppTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Text(
                                    text = "今天",
                                    style = AppTheme.typography.labelSmall,
                                    color = AppTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(MiuixIcons.ChevronForward, contentDescription = "下个月", tint = AppTheme.colorScheme.onSurface)
                }
            }
            Spacer(Modifier.size(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { title ->
                    Text(
                        text = title,
                        style = AppTheme.typography.labelMedium,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val firstDayOffset = visibleMonth.atDay(1).dayOfWeek.value - 1
            val dayCount = visibleMonth.lengthOfMonth()
            val cellCount = ((firstDayOffset + dayCount + 6) / 7) * 7
            for (week in 0 until cellCount / 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (weekday in 0 until 7) {
                        val day = week * 7 + weekday - firstDayOffset + 1
                        if (day in 1..dayCount) {
                            val date = visibleMonth.atDay(day)
                            val selected = date == selectedDate
                            val isToday = date == today
                            Surface(
                                onClick = { selectedDate = date },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp),
                                shape = CircleShape,
                                color = when {
                                    selected -> AppTheme.colorScheme.primary
                                    isToday -> AppTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    else -> Color.Transparent
                                },
                                contentColor = when {
                                    selected -> AppTheme.colorScheme.onPrimary
                                    isToday -> AppTheme.colorScheme.primary
                                    else -> AppTheme.colorScheme.onSurface
                                },
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = day.toString(),
                                        fontSize = 15.sp,
                                        fontWeight = if (selected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionTextButton(
                    text = "取消",
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                )
                ActionTextButton(
                    text = "确定",
                    onClick = { onDateSelected(selectedDate) },
                    modifier = Modifier.weight(1f),
                    style = ActionButtonStyle.Primary,
                )
            }
        }
    }
}
