package com.mumoney.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mumoney.app.data.AppearanceMode
import com.mumoney.app.data.BackupCodec
import com.mumoney.app.data.BackupCrypto
import com.mumoney.app.data.BackupSnapshot
import com.mumoney.app.data.BackupSummary
import com.mumoney.app.data.toSummary
import com.mumoney.app.data.Category
import com.mumoney.app.data.Currency
import com.mumoney.app.data.DetailMode
import com.mumoney.app.data.Entry
import com.mumoney.app.data.EntryType
import com.mumoney.app.data.Ledger
import com.mumoney.app.data.LedgerMonthSummary
import com.mumoney.app.data.LedgerRepository
import com.mumoney.app.data.RecurrenceFrequency
import com.mumoney.app.data.TimeRanges
import com.mumoney.app.data.TransactionTemplate
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppUiState(
    val loading: Boolean = true,
    val ledgers: List<Ledger> = emptyList(),
    val activeLedgerId: Long? = null,
    val categories: List<Category> = emptyList(),
    val month: YearMonth = YearMonth.now(),
    val detailMode: DetailMode = DetailMode.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val entries: List<Entry> = emptyList(),
    val incomeCents: Long = 0L,
    val expenseCents: Long = 0L,
    val summaries: Map<Long, LedgerMonthSummary> = emptyMap(),
    val templates: List<TransactionTemplate> = emptyList(),
    val backupBusy: Boolean = false,
    val pendingImport: PendingImport? = null,
    val message: String? = null,
) {
    val activeLedger: Ledger?
        get() = ledgers.firstOrNull { it.id == activeLedgerId }

    fun ledger(id: Long): Ledger? = ledgers.firstOrNull { it.id == id }

    fun category(id: Long): Category? = categories.firstOrNull { it.id == id }
}

data class PendingImport(
    val uri: Uri,
    val encrypted: Boolean,
    val preview: BackupSummary? = null,
    val error: String? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LedgerRepository(application)
    private val preferences = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val contentResolver = application.contentResolver
    private val _uiState = MutableStateFlow(
        AppUiState(
            activeLedgerId = preferences.getLong(KEY_ACTIVE_LEDGER, -1L).takeIf { it > 0L },
            appearanceMode = readAppearanceMode(),
        ),
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var reloadJob: Job? = null
    private var pendingBackupBytes: ByteArray? = null
    private var pendingBackupSnapshot: BackupSnapshot? = null

    init {
        reload()
    }

    fun selectLedger(id: Long) {
        if (_uiState.value.ledgers.none { it.id == id }) return
        preferences.edit().putLong(KEY_ACTIVE_LEDGER, id).apply()
        _uiState.update { it.copy(activeLedgerId = id) }
        reload()
    }

    fun changeMonth(month: YearMonth) {
        val current = _uiState.value
        if (month == current.month) return
        val nextSelectedDate = if (current.detailMode != DetailMode.MONTH) {
            month.atDay(minOf(current.selectedDate.dayOfMonth, month.lengthOfMonth()))
        } else {
            current.selectedDate
        }
        _uiState.update { it.copy(month = month, selectedDate = nextSelectedDate) }
        reload()
    }

    fun previousMonth() = changeMonth(_uiState.value.month.minusMonths(1))

    fun nextMonth() = changeMonth(_uiState.value.month.plusMonths(1))

    fun setDetailMode(mode: DetailMode) {
        val current = _uiState.value
        if (mode == current.detailMode) return
        if (mode == DetailMode.MONTH) {
            _uiState.update { it.copy(detailMode = DetailMode.MONTH) }
            return
        }

        val today = LocalDate.now()
        val targetDate = if (YearMonth.from(current.selectedDate) == current.month) {
            current.selectedDate
        } else {
            current.month.atDay(minOf(today.dayOfMonth, current.month.lengthOfMonth()))
        }
        val targetMonth = YearMonth.from(targetDate)
        val monthChanged = targetMonth != current.month
        _uiState.update {
            it.copy(
                detailMode = mode,
                selectedDate = targetDate,
                month = targetMonth,
            )
        }
        if (monthChanged) reload()
    }

    fun selectDate(date: LocalDate, mode: DetailMode = DetailMode.DAY) {
        val current = _uiState.value
        val targetMonth = YearMonth.from(date)
        val monthChanged = targetMonth != current.month
        _uiState.update {
            it.copy(
                detailMode = mode,
                selectedDate = date,
                month = targetMonth,
            )
        }
        if (monthChanged) reload()
    }

    fun previousDay() = selectDate(_uiState.value.selectedDate.minusDays(1))

    fun nextDay() = selectDate(_uiState.value.selectedDate.plusDays(1))

    fun previousWeek() = selectDate(_uiState.value.selectedDate.minusWeeks(1), DetailMode.WEEK)

    fun nextWeek() = selectDate(_uiState.value.selectedDate.plusWeeks(1), DetailMode.WEEK)

    fun setAppearanceMode(mode: AppearanceMode) {
        preferences.edit().putString(KEY_APPEARANCE_MODE, mode.name).apply()
        _uiState.update { it.copy(appearanceMode = mode) }
    }

    fun saveTemplate(
        id: Long?,
        name: String,
        ledgerId: Long,
        type: EntryType,
        amountCents: Long,
        categoryId: Long,
        note: String,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        onResult: (Boolean) -> Unit = {},
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || ledgerId <= 0L || categoryId <= 0L || amountCents <= 0L) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    if (id == null) {
                        repository.addTemplate(
                            name = cleanName,
                            ledgerId = ledgerId,
                            type = type,
                            amountCents = amountCents,
                            categoryId = categoryId,
                            note = note,
                            frequency = frequency,
                            startDate = startDate,
                        )
                    } else {
                        require(
                            repository.updateTemplate(
                                id = id,
                                name = cleanName,
                                ledgerId = ledgerId,
                                type = type,
                                amountCents = amountCents,
                                categoryId = categoryId,
                                note = note,
                                frequency = frequency,
                                startDate = startDate,
                            ),
                        )
                    }
                }
            }.isSuccess
            if (saved) {
                _uiState.update { it.copy(message = "模板已保存") }
                reload()
            } else {
                showMessage("保存模板失败，请重试")
            }
            onResult(saved)
        }
    }

    fun deleteTemplate(id: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = runCatching {
                withContext(Dispatchers.IO) { repository.deleteTemplate(id) }
            }.getOrDefault(false)
            if (deleted) {
                _uiState.update { it.copy(message = "模板已删除") }
                reload()
            } else {
                showMessage("删除模板失败，请重试")
            }
            onResult(deleted)
        }
    }

    fun refreshDueTemplates() {
        reload()
    }

    fun saveEntry(
        id: Long?,
        ledgerId: Long,
        type: EntryType,
        amountCents: Long,
        categoryId: Long,
        note: String,
        occurredAt: Long,
        onResult: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    require(amountCents > 0L)
                    require(ledgerId > 0L && categoryId > 0L)
                    if (id == null) {
                        repository.addEntry(ledgerId, type, amountCents, categoryId, note, occurredAt)
                    } else {
                        require(repository.updateEntry(id, ledgerId, type, amountCents, categoryId, note, occurredAt))
                    }
                }
            }.isSuccess

            if (saved) {
                val month = TimeRanges.monthOf(occurredAt)
                val entryDate = TimeRanges.entryDate(occurredAt)
                preferences.edit().putLong(KEY_ACTIVE_LEDGER, ledgerId).apply()
                _uiState.update {
                    it.copy(
                        activeLedgerId = ledgerId,
                        month = month,
                        selectedDate = entryDate,
                    )
                }
                reload()
            } else {
                showMessage("保存失败，请再试一次")
            }
            onResult(saved)
        }
    }

    fun deleteEntry(id: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = runCatching {
                withContext(Dispatchers.IO) { repository.deleteEntry(id) }
            }.getOrDefault(false)
            if (deleted) reload() else showMessage("删除失败，请再试一次")
            onResult(deleted)
        }
    }

    fun addLedger(
        name: String,
        currency: Currency,
        colorIndex: Int,
        onResult: (Boolean) -> Unit = {},
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val id = runCatching {
                withContext(Dispatchers.IO) { repository.addLedger(cleanName, currency, colorIndex) }
            }.getOrNull()
            if (id != null) {
                preferences.edit().putLong(KEY_ACTIVE_LEDGER, id).apply()
                _uiState.update {
                    it.copy(
                        activeLedgerId = id,
                        month = YearMonth.now(),
                        selectedDate = LocalDate.now(),
                    )
                }
                reload()
            } else {
                showMessage("新建账本失败，请再试一次")
            }
            onResult(id != null)
        }
    }

    fun updateLedger(
        id: Long,
        name: String,
        currency: Currency,
        colorIndex: Int,
        onResult: (Boolean) -> Unit = {},
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val updated = runCatching {
                withContext(Dispatchers.IO) { repository.updateLedger(id, cleanName, currency, colorIndex) }
            }.getOrDefault(false)
            if (updated) reload() else showMessage("修改账本失败，请再试一次")
            onResult(updated)
        }
    }

    fun deleteLedger(id: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = runCatching {
                withContext(Dispatchers.IO) { repository.deleteLedger(id) }
            }.getOrDefault(false)
            if (deleted) {
                if (_uiState.value.activeLedgerId == id) {
                    preferences.edit().remove(KEY_ACTIVE_LEDGER).apply()
                    _uiState.update { it.copy(activeLedgerId = null) }
                }
                reload()
            } else {
                showMessage("至少需要保留一个账本")
            }
            onResult(deleted)
        }
    }

    fun addCategory(
        name: String,
        type: EntryType,
        emoji: String,
        tintIndex: Int,
        onResult: (Category?) -> Unit,
    ) {
        val cleanName = name.trim()
        val duplicate = _uiState.value.categories.any {
            it.type == type && it.name.equals(cleanName, ignoreCase = true)
        }
        if (cleanName.isEmpty() || duplicate) {
            onResult(null)
            return
        }
        viewModelScope.launch {
            val category = runCatching {
                withContext(Dispatchers.IO) {
                    repository.addCategory(cleanName, type, emoji, tintIndex)
                }
            }.getOrNull()
            if (category == null) {
                showMessage("添加分类失败，请再试一次")
            } else {
                reload()
            }
            onResult(category)
        }
    }

    fun exportBackup(uri: Uri, password: String?) {
        if (_uiState.value.backupBusy) return
        val appearanceMode = _uiState.value.appearanceMode
        val activeLedgerId = _uiState.value.activeLedgerId
        viewModelScope.launch {
            _uiState.update { it.copy(backupBusy = true) }
            val exported = runCatching {
                withContext(Dispatchers.IO) {
                    val snapshot = repository.createBackupSnapshot(appearanceMode, activeLedgerId)
                    val bytes = BackupCodec.encode(snapshot, password)
                    val output = contentResolver.openOutputStream(uri, "w")
                        ?: error("Unable to open backup destination")
                    output.use { it.write(bytes) }
                }
            }.isSuccess
            _uiState.update {
                it.copy(
                    backupBusy = false,
                    message = if (exported) "备份已导出" else "导出备份失败，请重试",
                )
            }
        }
    }

    fun inspectBackup(uri: Uri) {
        if (_uiState.value.backupBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(backupBusy = true) }
            val bytes = runCatching {
                withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read backup")
                }
            }.getOrNull()
            if (bytes == null) {
                _uiState.update { it.copy(backupBusy = false, message = "无法读取备份文件") }
                return@launch
            }

            pendingBackupBytes = bytes
            pendingBackupSnapshot = null
            if (BackupCrypto.isEncrypted(bytes)) {
                _uiState.update {
                    it.copy(
                        backupBusy = false,
                        pendingImport = PendingImport(uri = uri, encrypted = true),
                    )
                }
                return@launch
            }

            val decoded = runCatching {
                withContext(Dispatchers.IO) { BackupCodec.decode(bytes) }
            }
            decoded.onSuccess { snapshot ->
                pendingBackupSnapshot = snapshot
                _uiState.update {
                    it.copy(
                        backupBusy = false,
                        pendingImport = PendingImport(
                            uri = uri,
                            encrypted = false,
                            preview = snapshot.toSummary(encrypted = false),
                        ),
                    )
                }
            }.onFailure { error ->
                clearPendingBackup()
                _uiState.update {
                    it.copy(
                        backupBusy = false,
                        pendingImport = null,
                        message = error.message ?: "这不是有效的 MuMoney 备份文件",
                    )
                }
            }
        }
    }

    fun unlockPendingImport(password: String) {
        if (_uiState.value.backupBusy) return
        val bytes = pendingBackupBytes ?: return
        val pending = _uiState.value.pendingImport ?: return
        if (!pending.encrypted) return
        viewModelScope.launch {
            _uiState.update { it.copy(backupBusy = true) }
            val decoded = runCatching {
                withContext(Dispatchers.IO) { BackupCodec.decode(bytes, password) }
            }
            decoded.onSuccess { snapshot ->
                pendingBackupSnapshot = snapshot
                _uiState.update {
                    it.copy(
                        backupBusy = false,
                        pendingImport = PendingImport(
                            uri = pending.uri,
                            encrypted = true,
                            preview = snapshot.toSummary(encrypted = true),
                        ),
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        backupBusy = false,
                        pendingImport = pending.copy(error = "密码不正确，或备份文件已损坏"),
                    )
                }
            }
        }
    }

    fun confirmPendingImport() {
        if (_uiState.value.backupBusy) return
        val snapshot = pendingBackupSnapshot ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(backupBusy = true) }
            val restored = withContext(Dispatchers.IO) { repository.restoreBackup(snapshot) }
            if (restored) {
                val editor = preferences.edit()
                    .putString(KEY_APPEARANCE_MODE, snapshot.appearanceMode.name)
                if (snapshot.activeLedgerId != null) {
                    editor.putLong(KEY_ACTIVE_LEDGER, snapshot.activeLedgerId)
                } else {
                    editor.remove(KEY_ACTIVE_LEDGER)
                }
                editor.apply()
                clearPendingBackup()
                _uiState.update {
                    it.copy(
                        activeLedgerId = snapshot.activeLedgerId,
                        appearanceMode = snapshot.appearanceMode,
                        month = YearMonth.now(),
                        detailMode = DetailMode.MONTH,
                        selectedDate = LocalDate.now(),
                        backupBusy = false,
                        pendingImport = null,
                        message = "备份已恢复",
                    )
                }
                reload()
            } else {
                _uiState.update {
                    it.copy(
                        backupBusy = false,
                        pendingImport = it.pendingImport?.copy(error = "恢复失败，当前数据未改动"),
                    )
                }
            }
        }
    }

    fun cancelPendingImport() {
        if (_uiState.value.backupBusy) return
        clearPendingBackup()
        _uiState.update { it.copy(pendingImport = null) }
    }

    private fun clearPendingBackup() {
        pendingBackupBytes?.fill(0)
        pendingBackupBytes = null
        pendingBackupSnapshot = null
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun reload() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            val requestedLedgerId = _uiState.value.activeLedgerId
            val requestedMonth = _uiState.value.month
            val snapshot = runCatching {
                withContext(Dispatchers.IO) {
                    buildSnapshot(requestedLedgerId, requestedMonth)
                }
            }
            snapshot.onSuccess { fresh ->
                _uiState.update { current ->
                    fresh.copy(
                        activeLedgerId = fresh.activeLedgerId ?: current.activeLedgerId,
                        message = current.message ?: fresh.message,
                        detailMode = current.detailMode,
                        selectedDate = current.selectedDate,
                        appearanceMode = current.appearanceMode,
                        backupBusy = current.backupBusy,
                        pendingImport = current.pendingImport,
                    )
                }
                _uiState.value.activeLedgerId?.let { id ->
                    preferences.edit().putLong(KEY_ACTIVE_LEDGER, id).apply()
                }
            }.onFailure { error ->
                if (error is CancellationException) return@launch
                _uiState.update { it.copy(loading = false, message = "读取账目失败，请重新打开应用") }
            }
        }
    }

    private fun buildSnapshot(preferredLedgerId: Long?, month: YearMonth): AppUiState {
        val autoPosted = repository.postDueTemplates()
        val ledgers = repository.loadLedgers()
        val active = ledgers.firstOrNull { it.id == preferredLedgerId } ?: ledgers.firstOrNull()
        val categories = repository.loadCategories()
        val entries = active?.let { repository.loadEntries(it.id, month) }.orEmpty()
        return AppUiState(
            loading = false,
            ledgers = ledgers,
            activeLedgerId = active?.id,
            categories = categories,
            month = month,
            entries = entries,
            incomeCents = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents },
            expenseCents = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents },
            summaries = repository.loadMonthSummaries(YearMonth.now()),
            templates = repository.loadTemplates(),
            message = if (autoPosted > 0) "已按周期模板自动记入 $autoPosted 笔账目" else null,
        )
    }

    private fun readAppearanceMode(): AppearanceMode {
        val saved = preferences.getString(KEY_APPEARANCE_MODE, AppearanceMode.SYSTEM.name)
        return AppearanceMode.entries.firstOrNull { it.name == saved } ?: AppearanceMode.SYSTEM
    }

    override fun onCleared() {
        repository.close()
        super.onCleared()
    }

    companion object {
        private const val PREFS_NAME = "mumoney_prefs"
        private const val KEY_ACTIVE_LEDGER = "active_ledger"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
    }
}
