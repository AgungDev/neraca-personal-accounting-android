package com.ganz.neraca.core.common

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val indonesianLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()

    fun symbolFor(currencyCode: String): String = when (currencyCode.uppercase()) {
        "IDR" -> "Rp"
        "USD" -> "$"
        "SGD" -> "S$"
        "MYR" -> "RM"
        "EUR" -> "€"
        else -> currencyCode
    }

    fun format(amount: Long, currencyCode: String = "IDR", showSign: Boolean = false): String {
        val formatter = NumberFormat.getIntegerInstance(indonesianLocale)
        val formattedNumber = formatter.format(abs(amount))
        val symbol = symbolFor(currencyCode)
        val prefix = when {
            amount < 0 -> "-$symbol "
            showSign && amount > 0 -> "+$symbol "
            else -> "$symbol "
        }
        return "$prefix$formattedNumber"
    }

    fun formatCompact(amount: Long, currencyCode: String = "IDR"): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        val symbol = symbolFor(currencyCode)
        return when {
            absVal >= 1_000_000_000L -> String.format(indonesianLocale, "%s%s %.1fM", sign, symbol, absVal / 1_000_000_000.0)
            absVal >= 1_000_000L -> String.format(indonesianLocale, "%s%s %.1fJt", sign, symbol, absVal / 1_000_000.0)
            absVal >= 1_000L -> String.format(indonesianLocale, "%s%s %.0fRb", sign, symbol, absVal / 1_000.0)
            else -> format(amount, currencyCode)
        }
    }

    fun formatPlainNumber(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(indonesianLocale)
        return formatter.format(amount)
    }
}

object DateUtils {
    private val indonesianLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", indonesianLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indonesianLocale)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", indonesianLocale)
    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun formatShort(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatIso(date: LocalDate): String = date.format(isoFormatter)

    fun parseIso(value: String): LocalDate = LocalDate.parse(value, isoFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String =
        yearMonth.format(monthYearFormatter).replaceFirstChar { it.titlecase(indonesianLocale) }

    fun formatShortMonth(yearMonth: YearMonth): String =
        yearMonth.format(shortMonthFormatter).replaceFirstChar { it.titlecase(indonesianLocale) }

    fun epochMillisToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
}
