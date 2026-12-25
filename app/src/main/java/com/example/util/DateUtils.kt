package com.example.util

import com.example.data.model.AppLanguage
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val displayDateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)

    private val bengaliMonths = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    fun todayIso(): String = LocalDate.now().toString()

    fun nowTimeFormatted(): String = LocalTime.now().format(timeFmt)

    fun nowTimestampDisplay(): String = LocalDateTime.now().format(dateTimeFmt)

    fun parseDateOrToday(iso: String?): LocalDate =
        runCatching { LocalDate.parse(iso ?: "") }.getOrDefault(LocalDate.now())

    fun formatDateDisplay(iso: String, language: AppLanguage): String {
        val date = parseDateOrToday(iso)
        return if (language == AppLanguage.BENGALI) {
            "${date.dayOfMonth} ${bengaliMonths[date.monthValue - 1]} ${date.year}"
        } else {
            date.format(displayDateFmt)
        }
    }

    fun formatMonthYear(yearMonth: YearMonth, language: AppLanguage): String {
        return if (language == AppLanguage.BENGALI) {
            "${bengaliMonths[yearMonth.monthValue - 1]} ${yearMonth.year}"
        } else {
            yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        }
    }

    fun millisToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    fun localDateToMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun formatCurrency(amount: Double, symbol: String = "₹"): String {
        val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
        format.minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        format.maximumFractionDigits = 2
        val absText = format.format(kotlin.math.abs(amount))
        return if (amount < 0) "-$symbol$absText" else "$symbol$absText"
    }

    fun formatDays(days: Double): String =
        if (days % 1.0 == 0.0) days.toInt().toString() else "%.1f".format(days)

    fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else "%.2f".format(value)
}
