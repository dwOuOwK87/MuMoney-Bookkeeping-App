package com.mumoney.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyRulesTest {

    @Test
    fun append_buildsDecimalInputAndCollapsesLeadingZeros() {
        var raw = ""
        raw = MoneyInputRules.append(raw, "0", 2)
        raw = MoneyInputRules.append(raw, "00", 2)
        raw = MoneyInputRules.append(raw, "3", 2)
        raw = MoneyInputRules.append(raw, "5", 2)
        raw = MoneyInputRules.append(raw, ".", 2)
        raw = MoneyInputRules.append(raw, "8", 2)

        assertEquals("35.8", raw)
        assertEquals(3580L, MoneyInputRules.toCents(raw, 2))
    }

    @Test
    fun append_limitsFractionDigitsAndDecimalPoint() {
        assertEquals("12.34", MoneyInputRules.append("12.34", "9", 2))
        assertEquals("12.345", MoneyInputRules.append("12.34", ".5", 3))
        assertEquals("0.", MoneyInputRules.append("", ".", 2))
    }

    @Test
    fun zeroDecimalCurrency_rejectsPoint() {
        assertEquals("1500", MoneyInputRules.append("1500", "", 0))
        assertEquals("1500", MoneyInputRules.append("1500", ".", 0))
        assertEquals(150000L, MoneyInputRules.toCents("1500", 0))
    }

    @Test
    fun append_respectsMaximumIntegerDigits() {
        val max = "123456789"
        assertEquals(max, MoneyInputRules.append(max, "0", 2))
        assertEquals("", MoneyInputRules.backspace(""))
        assertEquals("35.8", MoneyInputRules.backspace("35.80"))
    }

    @Test
    fun conversion_rejectsEmptyAndConvertsZero() {
        assertNull(MoneyInputRules.toCents("", 2))
        assertEquals(0L, MoneyInputRules.toCents("0.", 2))
        assertEquals(120050L, MoneyInputRules.toCents("1200.5", 2))
        assertEquals(120050L, MoneyInputRules.toCents("1200.50", 2))
    }

    @Test
    fun fromCents_roundTripsTwoAndZeroDecimalCurrencies() {
        val twoDecimals = MoneyInputRules.fromCents(120050L, 2)
        val zeroDecimals = MoneyInputRules.fromCents(150000L, 0)

        assertEquals("1200.50", twoDecimals)
        assertEquals("1500", zeroDecimals)
        assertEquals(120050L, MoneyInputRules.toCents(twoDecimals, 2))
        assertEquals(150000L, MoneyInputRules.toCents(zeroDecimals, 0))
    }

    @Test
    fun display_groupsThousandsAndKeepsTypedFraction() {
        assertEquals("0", MoneyInputRules.display(""))
        assertEquals("1,234,567.8", MoneyInputRules.display("1234567.8"))
        assertEquals("1,200.50", MoneyInputRules.display("1200.50"))
    }

    @Test
    fun moneyFormat_usesCurrencyDecimalsAndSymbols() {
        assertEquals("¥1,234.50", MoneyFormat.format(123450L, Currency.CNY))
        assertEquals("−¥35.80", MoneyFormat.format(-3580L, Currency.CNY))
        assertEquals("+¥1,200.50", MoneyFormat.format(120050L, Currency.CNY, showPositiveSign = true))
        assertEquals("NT$1,234.50", MoneyFormat.format(123450L, Currency.TWD))
        assertEquals("¥1,500", MoneyFormat.format(150000L, Currency.JPY))
        assertEquals("¥0", MoneyFormat.format(0L, Currency.JPY, showPositiveSign = true))
    }
}
