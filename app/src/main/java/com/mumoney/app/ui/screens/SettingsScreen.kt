package com.mumoney.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TopAppBar
import com.mumoney.app.ui.theme.AppTheme
import com.mumoney.app.ui.theme.onSurfaceVariant
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mumoney.app.data.AppearanceMode
import com.mumoney.app.data.BackupSummary
import com.mumoney.app.ui.AppUiState
import com.mumoney.app.ui.components.ActionButtonStyle
import com.mumoney.app.ui.components.ActionTextButton
import com.mumoney.app.ui.components.AppDialog
import com.mumoney.app.ui.components.AppTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.CloudFill
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.FolderFill
import top.yukonga.miuix.kmp.icon.extended.Import
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.UploadCloud
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    state: AppUiState,
    onAppearanceSelected: (AppearanceMode) -> Unit,
    onExportBackup: (Uri, String?) -> Unit,
    onInspectBackup: (Uri) -> Unit,
    onUnlockImport: (String) -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
    onManageTemplates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExportPassword by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val password = pendingExportPassword
        pendingExportPassword = null
        if (uri != null) onExportBackup(uri, password)
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onInspectBackup(uri)
    }

    val scrollBehavior = MiuixScrollBehavior()
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = "设置",
            largeTitle = "设置",
            scrollBehavior = scrollBehavior,
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "appearance_label") {
            SectionLabel("外观")
        }

        item(key = "appearance_card") {
            AppearanceCard(
                selected = state.appearanceMode,
                onSelected = onAppearanceSelected,
            )
        }

        item(key = "tools_label") {
            SectionLabel("记账工具")
        }

        item(key = "templates_card") {
            TemplateShortcutCard(
                count = state.templates.size,
                onClick = onManageTemplates,
            )
        }

        item(key = "backup_label") {
            SectionLabel("备份与恢复")
        }

        item(key = "backup_card") {
            BackupCard(
                busy = state.backupBusy,
                onExport = { showExportDialog = true },
                onImport = {
                    importLauncher.launch(
                        arrayOf("application/octet-stream", "application/json", "text/plain", "*/*"),
                    )
                },
            )
        }

        item(key = "data_label") {
            SectionLabel("数据与隐私")
        }

        item(key = "data_card") {
            LocalDataCard()
        }

        item(key = "about") {
            Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                BasicComponent(
                    title = "MuMoney",
                    summary = "本地优先的个人记账本 · v1.0.0",
                    startAction = {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(AppTheme.colorScheme.primary, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "M",
                            color = AppTheme.colorScheme.onPrimary,
                            style = AppTheme.typography.titleMedium,
                        )
                    }
                    },
                )
            }
        }
        }
    }

    if (showExportDialog) {
        ExportBackupDialog(
            onDismiss = { showExportDialog = false },
            onConfirm = { password ->
                pendingExportPassword = password
                showExportDialog = false
                exportLauncher.launch("MuMoney-backup-${LocalDate.now()}.mumoney")
            },
        )
    }

    state.pendingImport?.let { pending ->
        val preview = pending.preview
        if (preview == null) {
            ImportPasswordDialog(
                error = pending.error,
                busy = state.backupBusy,
                onDismiss = onCancelImport,
                onUnlock = onUnlockImport,
            )
        } else {
            ImportConfirmDialog(
                summary = preview,
                error = pending.error,
                busy = state.backupBusy,
                onDismiss = onCancelImport,
                onConfirm = onConfirmImport,
            )
        }
    }
}

@Composable
private fun TemplateShortcutCard(count: Int, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        ArrowPreference(
            title = "记账模板",
            summary = if (count == 0) {
                "保存常用收支，支持快速或周期记账"
            } else {
                "已保存 $count 个模板，可快速或周期记账"
            },
            startAction = {
                Icon(
                    imageVector = MiuixIcons.Copy,
                    contentDescription = null,
                    tint = AppTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            },
            onClick = onClick,
        )
    }
}

@Composable
private fun BackupCard(
    busy: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        ArrowPreference(
            title = "导出备份",
            summary = "保存全部账本、账目、模板和外观设置",
            startAction = {
                Icon(
                    imageVector = MiuixIcons.UploadCloud,
                    contentDescription = null,
                    tint = AppTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            },
            endActions = {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            },
            onClick = onExport,
            enabled = !busy,
        )
        ArrowPreference(
            title = "导入备份",
            summary = "从 .mumoney 文件检查并恢复，可设置备份密码",
            startAction = {
                Icon(
                    imageVector = MiuixIcons.Import,
                    contentDescription = null,
                    tint = AppTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            },
            onClick = onImport,
            enabled = !busy,
        )
    }
}

@Composable
private fun ExportBackupDialog(
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val tooShort = password.isNotEmpty() && password.length < 4
    val mismatch = password.isNotEmpty() && confirmation != password
    val canContinue = !tooShort && (password.isEmpty() || confirmation == password)

    AppDialog(
        onDismissRequest = onDismiss,
        title = "导出备份",
        message = "备份包含全部账本、账目、分类、记账模板和外观设置。可以留空直接导出，也可以设置至少 4 位密码加密保存。",
        confirmButton = {
            ActionTextButton(
                text = "选择保存位置",
                onClick = { onConfirm(password.takeIf { it.isNotEmpty() }) },
                enabled = canContinue,
                modifier = Modifier.fillMaxWidth(),
                style = ActionButtonStyle.Primary,
            )
        },
        dismissButton = {
            ActionTextButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        AppTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(),
            label = "备份密码（可选）",
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            isError = tooShort,
            supportingText = if (tooShort) "密码至少需要 4 位" else null,
        )
        if (password.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            AppTextField(
                value = confirmation,
                onValueChange = { confirmation = it },
                modifier = Modifier.fillMaxWidth(),
                label = "再次输入密码",
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = mismatch,
                supportingText = if (mismatch) "两次输入的密码不一致" else "密码无法找回，请妥善保管。",
            )
        } else {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "留空会导出未加密文件，请注意保管。",
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ImportPasswordDialog(
    error: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onUnlock: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AppDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = "输入备份密码",
        message = "这个备份已加密，请输入导出时设置的密码。",
        confirmButton = {
            ActionTextButton(
                text = if (busy) "正在检查…" else "解锁并检查",
                onClick = { onUnlock(password) },
                enabled = password.isNotEmpty() && !busy,
                modifier = Modifier.fillMaxWidth(),
                style = ActionButtonStyle.Primary,
            )
        },
        dismissButton = {
            ActionTextButton(
                text = "取消",
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        AppTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(),
            label = "备份密码",
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            isError = error != null,
            supportingText = error,
        )
    }
}

@Composable
private fun ImportConfirmDialog(
    summary: BackupSummary,
    error: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm").withZone(ZoneId.systemDefault())
    }
    val exportedAt = if (summary.exportedAt > 0L) {
        formatter.format(Instant.ofEpochMilli(summary.exportedAt))
    } else {
        "未知时间"
    }
    AppDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = "恢复这份备份？",
        message = "导出时间：$exportedAt",
        confirmButton = {
            ActionTextButton(
                text = if (busy) "正在恢复…" else "替换并恢复",
                onClick = onConfirm,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                style = ActionButtonStyle.Destructive,
            )
        },
        dismissButton = {
            ActionTextButton(
                text = "取消",
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = AppTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = "${summary.ledgerCount} 个账本 · ${summary.entryCount} 笔账目",
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${summary.categoryCount} 个分类 · ${summary.templateCount} 个模板 · ${if (summary.encrypted) "已加密" else "未加密"}",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = AppTheme.colorScheme.errorContainer,
        ) {
            Text(
                text = "恢复后会替换当前全部账本、分类、账目和外观设置，且无法撤销。",
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            )
        }
        if (error != null) {
            Spacer(Modifier.height(9.dp))
            Text(
                text = error,
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colorScheme.error,
            )
        }
    }
}


@Composable
private fun SectionLabel(text: String) {
    SmallTitle(text = text)
}

@Composable
private fun AppearanceCard(
    selected: AppearanceMode,
    onSelected: (AppearanceMode) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(vertical = 4.dp),
    ) {
        AppearanceMode.entries.forEach { mode ->
            val summary = when (mode) {
                AppearanceMode.SYSTEM -> "跟随手机系统自动切换"
                AppearanceMode.LIGHT -> "始终使用浅色界面"
                AppearanceMode.DARK -> "始终使用深色界面"
            }
            RadioButtonPreference(
                title = mode.label,
                summary = summary,
                selected = mode == selected,
                onClick = { onSelected(mode) },
            )
        }
    }
}

@Composable
private fun LocalDataCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        val iconModifier = Modifier.size(22.dp)
        val iconTint = AppTheme.colorScheme.primary
        BasicComponent(
            title = "存储方式",
            summary = "仅保存在这台设备",
            startAction = { Icon(MiuixIcons.FolderFill, contentDescription = null, tint = iconTint, modifier = iconModifier) },
        )
        BasicComponent(
            title = "网络访问",
            summary = "不需要，也未申请权限",
            startAction = { Icon(MiuixIcons.Lock, contentDescription = null, tint = iconTint, modifier = iconModifier) },
        )
        BasicComponent(
            title = "系统备份",
            summary = "允许 Android 自动备份",
            startAction = { Icon(MiuixIcons.CloudFill, contentDescription = null, tint = iconTint, modifier = iconModifier) },
        )
    }
}
