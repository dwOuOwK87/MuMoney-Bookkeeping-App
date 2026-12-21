package com.mumoney.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class EntryType(val label: String) {
    EXPENSE("支出"),
    INCOME("收入"),
}

enum class DetailMode(val label: String) {
    MONTH("按月"),
    WEEK("按周"),
    DAY("按日"),
}

enum class AppearanceMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

enum class RecurrenceFrequency(val label: String) {
    NONE("仅作模板"),
    WEEKLY("每周"),
    MONTHLY("每月"),
    YEARLY("每年"),
}

enum class Currency(
    val code: String,
    val symbol: String,
    val displayName: String,
    val decimals: Int,
) {
    CNY("CNY", "¥", "人民币", 2),
    TWD("TWD", "NT$", "新台币", 2),
    HKD("HKD", "HK$", "港币", 2),
    USD("USD", "$", "美元", 2),
    EUR("EUR", "€", "欧元", 2),
    JPY("JPY", "¥", "日元", 0),
    GBP("GBP", "£", "英镑", 2),
    KRW("KRW", "₩", "韩元", 0),
    THB("THB", "฿", "泰铢", 2),
    SGD("SGD", "S$", "新加坡元", 2),
    AUD("AUD", "A$", "澳元", 2),
    MYR("MYR", "RM", "马来西亚林吉特", 2),
    ;

    companion object {
        fun fromCode(code: String): Currency = entries.firstOrNull { it.code == code } ?: CNY
    }
}

data class Ledger(
    val id: Long,
    val name: String,
    val currency: Currency,
    val colorIndex: Int,
    val createdAt: Long,
) {
    val accentArgb: Long
        get() = LedgerAccentColors[Math.floorMod(colorIndex, LedgerAccentColors.size)]
}

data class Category(
    val id: Long,
    val name: String,
    val type: EntryType,
    val emoji: String,
    val tintIndex: Int,
    val isSystem: Boolean,
    val sortOrder: Int,
) {
    val tintArgb: Long
        get() = CategoryTintColors[Math.floorMod(tintIndex, CategoryTintColors.size)]

    /** Uses the chosen emoji, or the first character of the name when no emoji was specified. */
    val displayIcon: String
        get() = emoji.trim().ifEmpty {
            val cleanName = name.trim()
            when {
                cleanName.isEmpty() -> "?"
                else -> String(Character.toChars(cleanName.codePointAt(0)))
            }
        }
}

data class Entry(
    val id: Long,
    val ledgerId: Long,
    val type: EntryType,
    val amountCents: Long,
    val categoryId: Long,
    val note: String,
    val occurredAt: Long,
    val createdAt: Long,
)

data class TransactionTemplate(
    val id: Long,
    val name: String,
    val ledgerId: Long,
    val type: EntryType,
    val amountCents: Long,
    val categoryId: Long,
    val note: String,
    val frequency: RecurrenceFrequency,
    val nextDueAt: Long?,
    val anchorDay: Int?,
    val anchorMonth: Int?,
    val createdAt: Long,
)

data class LedgerMonthSummary(
    val expenseCents: Long = 0,
    val incomeCents: Long = 0,
)

val LedgerAccentColors: List<Long> = listOf(
    0xFF1A6B5D, // 松石绿
    0xFF315F8A, // 靛青
    0xFF76516F, // 梅子
    0xFFA4563F, // 陶土
    0xFF946526, // 琥珀
    0xFF526978, // 雾蓝
)

val LedgerAccentNames: List<String> = listOf("松石绿", "靛青", "梅子", "陶土", "琥珀", "雾蓝")

val CategoryTintColors: List<Long> = listOf(
    0xFFE07A5F,
    0xFF4F9D8B,
    0xFFE2A64A,
    0xFF5B8EC9,
    0xFF9B72B0,
    0xFFD46A8C,
    0xFF3A9AA3,
    0xFF7C9A56,
)

object TimeRanges {
    fun monthBounds(month: YearMonth, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
        val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun monthOf(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): YearMonth =
        YearMonth.from(Instant.ofEpochMilli(epochMillis).atZone(zone))

    fun entryDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
}
