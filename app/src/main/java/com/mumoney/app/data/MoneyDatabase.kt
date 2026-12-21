package com.mumoney.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MoneyDatabase(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE ledgers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                currency_code TEXT NOT NULL,
                color_index INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                kind TEXT NOT NULL,
                emoji TEXT NOT NULL,
                tint_index INTEGER NOT NULL,
                is_system INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                ledger_id INTEGER NOT NULL REFERENCES ledgers(id) ON DELETE CASCADE,
                type TEXT NOT NULL,
                amount_cents INTEGER NOT NULL CHECK(amount_cents > 0),
                category_id INTEGER NOT NULL REFERENCES categories(id),
                note TEXT NOT NULL DEFAULT '',
                occurred_at INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_entries_ledger_occurred ON entries(ledger_id, occurred_at DESC)")
        db.execSQL("CREATE INDEX idx_entries_ledger_category ON entries(ledger_id, category_id)")
        createTemplatesTable(db)

        seedDefaultData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createTemplatesTable(db)
    }

    private fun createTemplatesTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS templates (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                ledger_id INTEGER NOT NULL REFERENCES ledgers(id) ON DELETE CASCADE,
                type TEXT NOT NULL,
                amount_cents INTEGER NOT NULL CHECK(amount_cents > 0),
                category_id INTEGER NOT NULL REFERENCES categories(id),
                note TEXT NOT NULL DEFAULT '',
                frequency TEXT NOT NULL,
                next_due_at INTEGER,
                anchor_day INTEGER,
                anchor_month INTEGER,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_templates_ledger ON templates(ledger_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_templates_next_due ON templates(next_due_at)")
    }

    private fun seedDefaultData(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.insertOrThrow(
            "ledgers",
            null,
            ContentValues().apply {
                put("name", "日常账本")
                put("currency_code", Currency.CNY.code)
                put("color_index", 0)
                put("created_at", now)
            },
        )

        val defaults = listOf(
            SeedCategory("餐饮", EntryType.EXPENSE, "🍜", 0),
            SeedCategory("交通", EntryType.EXPENSE, "🚇", 3),
            SeedCategory("购物", EntryType.EXPENSE, "🛍️", 5),
            SeedCategory("居住", EntryType.EXPENSE, "🏠", 1),
            SeedCategory("娱乐", EntryType.EXPENSE, "🎮", 4),
            SeedCategory("医疗", EntryType.EXPENSE, "💊", 6),
            SeedCategory("学习", EntryType.EXPENSE, "📚", 2),
            SeedCategory("人情", EntryType.EXPENSE, "🎁", 0),
            SeedCategory("通讯", EntryType.EXPENSE, "📱", 7),
            SeedCategory("其他", EntryType.EXPENSE, "✨", 5),
            SeedCategory("工资", EntryType.INCOME, "💼", 1),
            SeedCategory("奖金", EntryType.INCOME, "🏆", 2),
            SeedCategory("兼职", EntryType.INCOME, "💻", 3),
            SeedCategory("理财", EntryType.INCOME, "📈", 6),
            SeedCategory("礼金", EntryType.INCOME, "🧧", 0),
            SeedCategory("报销", EntryType.INCOME, "🧾", 4),
            SeedCategory("退款", EntryType.INCOME, "↩️", 7),
            SeedCategory("其他", EntryType.INCOME, "✨", 5),
        )
        var expenseOrder = 0
        var incomeOrder = 0
        defaults.forEach { item ->
            val order = if (item.type == EntryType.EXPENSE) expenseOrder++ else incomeOrder++
            db.insertOrThrow(
                "categories",
                null,
                ContentValues().apply {
                    put("name", item.name)
                    put("kind", item.type.name)
                    put("emoji", item.emoji)
                    put("tint_index", item.tint)
                    put("is_system", 1)
                    put("sort_order", order)
                },
            )
        }
    }

    private data class SeedCategory(
        val name: String,
        val type: EntryType,
        val emoji: String,
        val tint: Int,
    )

    companion object {
        private const val DATABASE_NAME = "mumoney.db"
        private const val DATABASE_VERSION = 2
    }
}
