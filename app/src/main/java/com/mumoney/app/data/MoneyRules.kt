package com.mumoney.app.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/** Pure amount-entry rules used by the custom keypad. Values are stored as integer cents. */
object MoneyInputRules {
    const val MAX_INTEGER_DIGITS = 9

    fun append(raw: String, token: String, decimals: Int): String {
        var value = raw
        for (ch in token) {
            when {
                ch.isDigit() -> {
                    val dot = value.indexOf('.')
                    if (dot >= 0) {
                        val fractionLength = value.length - dot - 1
                        if (fractionLength < decimals) value += ch
                    } else if (value == "0") {
                        value = ch.toString()
                    } else if (value.length < MAX_INTEGER_DIGITS) {
                        value += ch
                    }
                }

                ch == '.' && decimals > 0 && !value.contains('.') -> {
                    value = if (value.isEmpty()) "0." else "$value."
                }
            }
        }
        return value
    }

    fun backspace(raw: String): String = if (raw.isEmpty()) raw else raw.dropLast(1)

    /** Returns null for an empty amount; zero is returned for inputs such as "0" or "0.". */
    fun toCents(raw: String, decimals: Int): Long? {
        if (raw.isEmpty()) return null
        val parts = raw.split('.', limit = 2)
        val whole = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return null

        var factor = 1L
        repeat(decimals) { factor *= 10L }
        val fractionDigits = parts.getOrElse(1) { "" }
            .take(decimals)
            .padEnd(decimals, '0')
        val fraction = if (decimals == 0) 0L else fractionDigits.toLongOrNull() ?: return null

        val centsPerUnit = 100L
        return whole * centsPerUnit + if (decimals == 0) 0L else fraction * (centsPerUnit / factor)
    }

    fun fromCents(cents: Long, decimals: Int): String {
        val safe = abs(cents)
        return if (decimals == 0) {
            (safe / 100L).toString()
        } else {
            val whole = safe / 100L
            val fraction = (safe % 100L).toString().padStart(2, '0')
            "$whole.$fraction"
        }
    }

    /** Formats the raw keypad string without converting it through a floating point value. */
    fun display(raw: String): String {
        if (raw.isEmpty()) return "0"
        val dot = raw.indexOf('.')
        val whole = if (dot >= 0) raw.substring(0, dot) else raw
        val fractionWithDot = if (dot >= 0) raw.substring(dot) else ""
        return groupDigits(whole.ifEmpty { "0" }) + fractionWithDot
    }

    private fun groupDigits(digits: String): String {
        val firstGroup = digits.length % 3
        return buildString {
            var index = 0
            if (firstGroup > 0) {
                append(digits, 0, firstGroup)
                index = firstGroup
            }
            while (index < digits.length) {
                if (isNotEmpty()) append(',')
                append(digits, index, index + 3)
                index += 3
            }
        }
    }
}

object MoneyFormat {
    fun format(cents: Long, currency: Currency, showPositiveSign: Boolean = false): String {
        val absolute = abs(cents)
        val amount = BigDecimal.valueOf(absolute, 2).setScale(currency.decimals, RoundingMode.HALF_UP)
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = currency.decimals
            maximumFractionDigits = currency.decimals
            isGroupingUsed = true
        }
        val sign = when {
            cents < 0 -> "−"
            showPositiveSign && cents > 0 -> "+"
            else -> ""
        }
        return sign + currency.symbol + formatter.format(amount)
    }
}
