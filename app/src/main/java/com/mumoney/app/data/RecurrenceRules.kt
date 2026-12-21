package com.mumoney.app.data

import java.time.LocalDate
import java.time.YearMonth

object RecurrenceRules {
    /** Keeps the original day-of-month anchor, clamping only months that are too short. */
    fun nextOccurrence(
        current: LocalDate,
        frequency: RecurrenceFrequency,
        anchorDay: Int?,
        anchorMonth: Int?,
    ): LocalDate = when (frequency) {
        RecurrenceFrequency.NONE -> current
        RecurrenceFrequency.WEEKLY -> current.plusWeeks(1)
        RecurrenceFrequency.MONTHLY -> {
            val nextMonth = YearMonth.from(current).plusMonths(1)
            nextMonth.atDay(minOf(anchorDay ?: current.dayOfMonth, nextMonth.lengthOfMonth()))
        }
        RecurrenceFrequency.YEARLY -> {
            val nextYear = current.year + 1
            val month = anchorMonth ?: current.monthValue
            val yearMonth = YearMonth.of(nextYear, month)
            yearMonth.atDay(minOf(anchorDay ?: current.dayOfMonth, yearMonth.lengthOfMonth()))
        }
    }
}
