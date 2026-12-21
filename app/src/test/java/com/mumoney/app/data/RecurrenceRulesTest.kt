package com.mumoney.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RecurrenceRulesTest {

    @Test
    fun monthlySchedule_keepsAnchorDayAfterShortMonth() {
        val jan31 = LocalDate.of(2027, 1, 31)
        val feb = RecurrenceRules.nextOccurrence(jan31, RecurrenceFrequency.MONTHLY, 31, null)
        val mar = RecurrenceRules.nextOccurrence(feb, RecurrenceFrequency.MONTHLY, 31, null)
        val apr = RecurrenceRules.nextOccurrence(mar, RecurrenceFrequency.MONTHLY, 31, null)

        assertEquals(LocalDate.of(2027, 2, 28), feb)
        assertEquals(LocalDate.of(2027, 3, 31), mar)
        assertEquals(LocalDate.of(2027, 4, 30), apr)
    }

    @Test
    fun monthlySchedule_usesLeapDayWhenAvailable() {
        val jan31 = LocalDate.of(2028, 1, 31)
        val feb = RecurrenceRules.nextOccurrence(jan31, RecurrenceFrequency.MONTHLY, 31, null)
        val mar = RecurrenceRules.nextOccurrence(feb, RecurrenceFrequency.MONTHLY, 31, null)

        assertEquals(LocalDate.of(2028, 2, 29), feb)
        assertEquals(LocalDate.of(2028, 3, 31), mar)
    }

    @Test
    fun yearlySchedule_preservesFebruary29AnchorAcrossNonLeapYears() {
        var date = LocalDate.of(2024, 2, 29)
        val dates = mutableListOf<LocalDate>()
        repeat(4) {
            date = RecurrenceRules.nextOccurrence(date, RecurrenceFrequency.YEARLY, 29, 2)
            dates += date
        }

        assertEquals(
            listOf(
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2027, 2, 28),
                LocalDate.of(2028, 2, 29),
            ),
            dates,
        )
    }

    @Test
    fun weeklySchedule_advancesSevenDays() {
        val start = LocalDate.of(2026, 12, 21)
        assertEquals(
            LocalDate.of(2026, 12, 28),
            RecurrenceRules.nextOccurrence(start, RecurrenceFrequency.WEEKLY, null, null),
        )
    }

    @Test
    fun nonRecurringTemplate_doesNotAdvance() {
        val day = LocalDate.of(2026, 12, 21)
        assertEquals(day, RecurrenceRules.nextOccurrence(day, RecurrenceFrequency.NONE, null, null))
    }
}
