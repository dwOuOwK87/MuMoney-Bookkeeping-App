package com.mumoney.app.ui.components

import androidx.compose.material3.DatePickerFormatter
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

/** Keeps Material's calendar labels Chinese even when the phone uses another language. */
internal object ChineseDatePickerFormatter : DatePickerFormatter {
    private val weekNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    override fun formatMonthYear(monthMillis: Long?, locale: Locale): String {
        val date = monthMillis ?: return ""
        val localDate = Instant.ofEpochMilli(date).atZone(ZoneOffset.UTC).toLocalDate()
        return "${localDate.year}年${localDate.monthValue}月"
    }

    override fun formatDate(dateMillis: Long?, locale: Locale, forContentDescription: Boolean): String {
        val date = dateMillis ?: return ""
        val localDate = Instant.ofEpochMilli(date).atZone(ZoneOffset.UTC).toLocalDate()
        val formatted = "${localDate.year}年${localDate.monthValue}月${localDate.dayOfMonth}日"
        return if (forContentDescription) "$formatted ${weekNames[localDate.dayOfWeek.value - 1]}" else formatted
    }
}
