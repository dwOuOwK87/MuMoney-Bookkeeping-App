package com.mumoney.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class LedgerRepository(context: Context) {
    private val helper = MoneyDatabase(context.applicationContext)

    fun close() = helper.close()

    fun loadLedgers(): List<Ledger> {
        val result = mutableListOf<Ledger>()
        helper.readableDatabase.query(
            "ledgers",
            arrayOf("id", "name", "currency_code", "color_index", "created_at"),
            null,
            null,
            null,
            null,
            "created_at ASC, id ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Ledger(
                    id = cursor.long("id"),
                    name = cursor.string("name"),
                    currency = Currency.fromCode(cursor.string("currency_code")),
                    colorIndex = cursor.int("color_index"),
                    createdAt = cursor.long("created_at"),
                )
            }
        }
        return result
    }

    fun loadCategories(): List<Category> {
        val result = mutableListOf<Category>()
        helper.readableDatabase.query(
            "categories",
            arrayOf("id", "name", "kind", "emoji", "tint_index", "is_system", "sort_order"),
            null,
            null,
            null,
            null,
            "CASE kind WHEN 'EXPENSE' THEN 0 ELSE 1 END, sort_order ASC, id ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Category(
                    id = cursor.long("id"),
                    name = cursor.string("name"),
                    type = EntryType.valueOf(cursor.string("kind")),
                    emoji = cursor.string("emoji"),
                    tintIndex = cursor.int("tint_index"),
                    isSystem = cursor.int("is_system") == 1,
                    sortOrder = cursor.int("sort_order"),
                )
            }
        }
        return result
    }

    fun loadEntries(
        ledgerId: Long,
        month: YearMonth,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Entry> {
        val (start, end) = TimeRanges.monthBounds(month, zone)
        val result = mutableListOf<Entry>()
        helper.readableDatabase.query(
            "entries",
            arrayOf("id", "ledger_id", "type", "amount_cents", "category_id", "note", "occurred_at", "created_at"),
            "ledger_id = ? AND occurred_at >= ? AND occurred_at < ?",
            arrayOf(ledgerId.toString(), start.toString(), end.toString()),
            null,
            null,
            "occurred_at DESC, id DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Entry(
                    id = cursor.long("id"),
                    ledgerId = cursor.long("ledger_id"),
                    type = EntryType.valueOf(cursor.string("type")),
                    amountCents = cursor.long("amount_cents"),
                    categoryId = cursor.long("category_id"),
                    note = cursor.string("note"),
                    occurredAt = cursor.long("occurred_at"),
                    createdAt = cursor.long("created_at"),
                )
            }
        }
        return result
    }

    fun loadMonthSummaries(
        month: YearMonth,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Map<Long, LedgerMonthSummary> {
        val (start, end) = TimeRanges.monthBounds(month, zone)
        val result = mutableMapOf<Long, LedgerMonthSummary>()
        helper.readableDatabase.rawQuery(
            """
            SELECT ledger_id,
                   COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount_cents ELSE 0 END), 0) AS expense_cents,
                   COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount_cents ELSE 0 END), 0) AS income_cents
            FROM entries
            WHERE occurred_at >= ? AND occurred_at < ?
            GROUP BY ledger_id
            """.trimIndent(),
            arrayOf(start.toString(), end.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result[cursor.long("ledger_id")] = LedgerMonthSummary(
                    expenseCents = cursor.long("expense_cents"),
                    incomeCents = cursor.long("income_cents"),
                )
            }
        }
        return result
    }

    fun addLedger(name: String, currency: Currency, colorIndex: Int): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("currency_code", currency.code)
            put("color_index", colorIndex)
            put("created_at", System.currentTimeMillis())
        }
        return helper.writableDatabase.insertOrThrow("ledgers", null, values)
    }

    fun updateLedger(id: Long, name: String, currency: Currency, colorIndex: Int): Boolean {
        val values = ContentValues().apply {
            put("name", name)
            put("currency_code", currency.code)
            put("color_index", colorIndex)
        }
        return helper.writableDatabase.update("ledgers", values, "id = ?", arrayOf(id.toString())) > 0
    }

    /** The last ledger is kept because the rest of the app always needs an active book. */
    fun deleteLedger(id: Long): Boolean {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val count = db.rawQuery("SELECT COUNT(*) FROM ledgers", null).use { cursor ->
                cursor.moveToFirst()
                cursor.getLong(0)
            }
            if (count <= 1L) return false
            val deleted = db.delete("ledgers", "id = ?", arrayOf(id.toString())) > 0
            db.setTransactionSuccessful()
            return deleted
        } finally {
            db.endTransaction()
        }
    }

    fun addCategory(
        name: String,
        type: EntryType,
        emoji: String,
        tintIndex: Int,
    ): Category {
        val db = helper.writableDatabase
        val sortOrder = db.rawQuery(
            "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM categories WHERE kind = ?",
            arrayOf(type.name),
        ).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        val values = ContentValues().apply {
            put("name", name)
            put("kind", type.name)
            put("emoji", emoji)
            put("tint_index", tintIndex)
            put("is_system", 0)
            put("sort_order", sortOrder)
        }
        val id = db.insertOrThrow("categories", null, values)
        return Category(
            id = id,
            name = name,
            type = type,
            emoji = emoji,
            tintIndex = tintIndex,
            isSystem = false,
            sortOrder = sortOrder,
        )
    }

    fun addEntry(
        ledgerId: Long,
        type: EntryType,
        amountCents: Long,
        categoryId: Long,
        note: String,
        occurredAt: Long,
    ): Long {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("ledger_id", ledgerId)
            put("type", type.name)
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("note", note)
            put("occurred_at", occurredAt)
            put("created_at", now)
        }
        return helper.writableDatabase.insertOrThrow("entries", null, values)
    }

    fun updateEntry(
        id: Long,
        ledgerId: Long,
        type: EntryType,
        amountCents: Long,
        categoryId: Long,
        note: String,
        occurredAt: Long,
    ): Boolean {
        val values = ContentValues().apply {
            put("ledger_id", ledgerId)
            put("type", type.name)
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("note", note)
            put("occurred_at", occurredAt)
        }
        return helper.writableDatabase.update(
            "entries",
            values,
            """
            id = ? AND EXISTS (
                SELECT 1 FROM ledgers AS target
                JOIN ledgers AS source ON source.currency_code = target.currency_code
                WHERE target.id = ? AND source.id = entries.ledger_id
            )
            """.trimIndent(),
            arrayOf(id.toString(), ledgerId.toString()),
        ) > 0
    }

    fun deleteEntry(id: Long): Boolean =
        helper.writableDatabase.delete("entries", "id = ?", arrayOf(id.toString())) > 0

    fun loadTemplates(): List<TransactionTemplate> {
        val result = mutableListOf<TransactionTemplate>()
        helper.readableDatabase.query(
            "templates",
            arrayOf(
                "id", "name", "ledger_id", "type", "amount_cents", "category_id", "note",
                "frequency", "next_due_at", "anchor_day", "anchor_month", "created_at",
            ),
            null,
            null,
            null,
            null,
            "created_at ASC, id ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += TransactionTemplate(
                    id = cursor.long("id"),
                    name = cursor.string("name"),
                    ledgerId = cursor.long("ledger_id"),
                    type = EntryType.valueOf(cursor.string("type")),
                    amountCents = cursor.long("amount_cents"),
                    categoryId = cursor.long("category_id"),
                    note = cursor.string("note"),
                    frequency = RecurrenceFrequency.valueOf(cursor.string("frequency")),
                    nextDueAt = cursor.getColumnIndexOrThrow("next_due_at").let { index ->
                        if (cursor.isNull(index)) null else cursor.getLong(index)
                    },
                    anchorDay = cursor.getColumnIndexOrThrow("anchor_day").let { index ->
                        if (cursor.isNull(index)) null else cursor.getInt(index)
                    },
                    anchorMonth = cursor.getColumnIndexOrThrow("anchor_month").let { index ->
                        if (cursor.isNull(index)) null else cursor.getInt(index)
                    },
                    createdAt = cursor.long("created_at"),
                )
            }
        }
        return result
    }

    fun addTemplate(
        name: String,
        ledgerId: Long,
        type: EntryType,
        amountCents: Long,
        categoryId: Long,
        note: String,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val schedule = templateSchedule(frequency, startDate, zone)
        val values = ContentValues().apply {
            put("name", name)
            put("ledger_id", ledgerId)
            put("type", type.name)
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("note", note)
            put("frequency", frequency.name)
            put("next_due_at", schedule.nextDueAt)
            put("anchor_day", schedule.anchorDay)
            put("anchor_month", schedule.anchorMonth)
            put("created_at", System.currentTimeMillis())
        }
        return helper.writableDatabase.insertOrThrow("templates", null, values)
    }

    fun updateTemplate(
        id: Long,
        name: String,
        ledgerId: Long,
        type: EntryType,
        amountCents: Long,
        categoryId: Long,
        note: String,
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        val schedule = templateSchedule(frequency, startDate, zone)
        val values = ContentValues().apply {
            put("name", name)
            put("ledger_id", ledgerId)
            put("type", type.name)
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("note", note)
            put("frequency", frequency.name)
            put("next_due_at", schedule.nextDueAt)
            put("anchor_day", schedule.anchorDay)
            put("anchor_month", schedule.anchorMonth)
        }
        return helper.writableDatabase.update("templates", values, "id = ?", arrayOf(id.toString())) > 0
    }

    fun deleteTemplate(id: Long): Boolean =
        helper.writableDatabase.delete("templates", "id = ?", arrayOf(id.toString())) > 0

    /** Posts every missed occurrence up to [today], then advances each schedule. */
    fun postDueTemplates(
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        val dueTemplates = loadTemplates().filter {
            it.frequency != RecurrenceFrequency.NONE && it.nextDueAt != null
        }
        if (dueTemplates.isEmpty()) return 0

        val db = helper.writableDatabase
        var posted = 0
        db.beginTransaction()
        try {
            dueTemplates.forEach { template ->
                var dueDate = Instant.ofEpochMilli(requireNotNull(template.nextDueAt)).atZone(zone).toLocalDate()
                var guard = 0
                while (!dueDate.isAfter(today) && guard < MAX_CATCH_UP_OCCURRENCES) {
                    val occurredAt = dueDate.atStartOfDay(zone).toInstant().toEpochMilli()
                    val values = ContentValues().apply {
                        put("ledger_id", template.ledgerId)
                        put("type", template.type.name)
                        put("amount_cents", template.amountCents)
                        put("category_id", template.categoryId)
                        put("note", template.note.ifBlank { template.name })
                        put("occurred_at", occurredAt)
                        put("created_at", nowMillis)
                    }
                    db.insertOrThrow("entries", null, values)
                    posted++
                    guard++
                    dueDate = RecurrenceRules.nextOccurrence(
                        current = dueDate,
                        frequency = template.frequency,
                        anchorDay = template.anchorDay,
                        anchorMonth = template.anchorMonth,
                    )
                }
                db.update(
                    "templates",
                    ContentValues().apply {
                        put("next_due_at", dueDate.atStartOfDay(zone).toInstant().toEpochMilli())
                    },
                    "id = ?",
                    arrayOf(template.id.toString()),
                )
            }
            db.setTransactionSuccessful()
            return posted
        } catch (_: Exception) {
            return 0
        } finally {
            db.endTransaction()
        }
    }

    private fun templateSchedule(
        frequency: RecurrenceFrequency,
        startDate: LocalDate,
        zone: ZoneId,
    ): TemplateSchedule {
        if (frequency == RecurrenceFrequency.NONE) return TemplateSchedule(null, null, null)
        return TemplateSchedule(
            nextDueAt = startDate.atStartOfDay(zone).toInstant().toEpochMilli(),
            anchorDay = if (frequency == RecurrenceFrequency.MONTHLY || frequency == RecurrenceFrequency.YEARLY) {
                startDate.dayOfMonth
            } else {
                null
            },
            anchorMonth = if (frequency == RecurrenceFrequency.YEARLY) startDate.monthValue else null,
        )
    }

    private data class TemplateSchedule(val nextDueAt: Long?, val anchorDay: Int?, val anchorMonth: Int?)

    fun loadAllEntries(): List<Entry> {
        val result = mutableListOf<Entry>()
        helper.readableDatabase.query(
            "entries",
            arrayOf("id", "ledger_id", "type", "amount_cents", "category_id", "note", "occurred_at", "created_at"),
            null,
            null,
            null,
            null,
            "id ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Entry(
                    id = cursor.long("id"),
                    ledgerId = cursor.long("ledger_id"),
                    type = EntryType.valueOf(cursor.string("type")),
                    amountCents = cursor.long("amount_cents"),
                    categoryId = cursor.long("category_id"),
                    note = cursor.string("note"),
                    occurredAt = cursor.long("occurred_at"),
                    createdAt = cursor.long("created_at"),
                )
            }
        }
        return result
    }

    fun createBackupSnapshot(
        appearanceMode: AppearanceMode,
        activeLedgerId: Long?,
        exportedAt: Long = System.currentTimeMillis(),
    ): BackupSnapshot = BackupSnapshot(
        exportedAt = exportedAt,
        appVersion = "1.0.0",
        appearanceMode = appearanceMode,
        activeLedgerId = activeLedgerId,
        ledgers = loadLedgers(),
        categories = loadCategories(),
        templates = loadTemplates(),
        entries = loadAllEntries(),
    )

    /** Replaces all user data atomically. If any insert fails, the previous database remains intact. */
    fun restoreBackup(snapshot: BackupSnapshot): Boolean {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("entries", null, null)
            db.delete("templates", null, null)
            db.delete("categories", null, null)
            db.delete("ledgers", null, null)
            db.delete("sqlite_sequence", "name IN (?, ?, ?, ?)", arrayOf("ledgers", "categories", "entries", "templates"))

            snapshot.ledgers.forEach { ledger ->
                db.insertOrThrow(
                    "ledgers",
                    null,
                    ContentValues().apply {
                        put("id", ledger.id)
                        put("name", ledger.name)
                        put("currency_code", ledger.currency.code)
                        put("color_index", ledger.colorIndex)
                        put("created_at", ledger.createdAt)
                    },
                )
            }
            snapshot.categories.forEach { category ->
                db.insertOrThrow(
                    "categories",
                    null,
                    ContentValues().apply {
                        put("id", category.id)
                        put("name", category.name)
                        put("kind", category.type.name)
                        put("emoji", category.emoji)
                        put("tint_index", category.tintIndex)
                        put("is_system", if (category.isSystem) 1 else 0)
                        put("sort_order", category.sortOrder)
                    },
                )
            }
            snapshot.templates.forEach { template ->
                db.insertOrThrow(
                    "templates",
                    null,
                    ContentValues().apply {
                        put("id", template.id)
                        put("name", template.name)
                        put("ledger_id", template.ledgerId)
                        put("type", template.type.name)
                        put("amount_cents", template.amountCents)
                        put("category_id", template.categoryId)
                        put("note", template.note)
                        put("frequency", template.frequency.name)
                        put("next_due_at", template.nextDueAt)
                        put("anchor_day", template.anchorDay)
                        put("anchor_month", template.anchorMonth)
                        put("created_at", template.createdAt)
                    },
                )
            }
            snapshot.entries.forEach { entry ->
                db.insertOrThrow(
                    "entries",
                    null,
                    ContentValues().apply {
                        put("id", entry.id)
                        put("ledger_id", entry.ledgerId)
                        put("type", entry.type.name)
                        put("amount_cents", entry.amountCents)
                        put("category_id", entry.categoryId)
                        put("note", entry.note)
                        put("occurred_at", entry.occurredAt)
                        put("created_at", entry.createdAt)
                    },
                )
            }
            db.setTransactionSuccessful()
            return true
        } catch (_: Exception) {
            return false
        } finally {
            db.endTransaction()
        }
    }

    private fun Cursor.string(column: String): String = getString(getColumnIndexOrThrow(column))

    private fun Cursor.long(column: String): Long = getLong(getColumnIndexOrThrow(column))

    private fun Cursor.int(column: String): Int = getInt(getColumnIndexOrThrow(column))

    companion object {
        private const val MAX_CATCH_UP_OCCURRENCES = 10_000
    }
}
