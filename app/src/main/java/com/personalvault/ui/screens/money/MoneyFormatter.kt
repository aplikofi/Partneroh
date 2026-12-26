package com.personalvault.ui.screens.money

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

object MoneyFormatter {

    private val indianLocale = Locale("en", "IN")
    private val time12Formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val dateTime12Formatter = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)
    private val dateTime24Formatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

    fun formatCurrency(amount: Double, currencyCode: String = "INR"): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val absValue = abs(safeAmount)
        val isWholeNumber = abs(absValue - kotlin.math.round(absValue)) < 0.005

        val symbol = resolveCurrencySymbol(currencyCode)
        val locale = if (currencyCode.equals("INR", ignoreCase = true)) indianLocale else Locale.getDefault()
        val numberFormat = NumberFormat.getNumberInstance(locale).apply {
            isGroupingUsed = true
            minimumFractionDigits = if (isWholeNumber) 0 else 2
            maximumFractionDigits = 2
        }

        val formattedNumber = numberFormat.format(absValue)
        return if (safeAmount < -0.005) "-$symbol$formattedNumber" else "$symbol$formattedNumber"
    }

    fun formatSignedDelta(delta: Double, currencyCode: String = "INR"): String {
        val safeDelta = if (delta.isFinite()) delta else 0.0
        val prefix = if (safeDelta >= 0.0) "+" else "-"
        return "$prefix${formatCurrency(abs(safeDelta), currencyCode)}"
    }

    fun symbolFor(currencyCode: String = "INR"): String = resolveCurrencySymbol(currencyCode)

    fun formatTime(time: LocalTime, use24HourTime: Boolean): String {
        return time.format(if (use24HourTime) time24Formatter else time12Formatter)
    }

    fun formatTime(epochMillis: Long, use24HourTime: Boolean, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val localTime = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalTime()
        return formatTime(localTime, use24HourTime)
    }

    fun formatDateTime(epochMillis: Long, use24HourTime: Boolean, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val localDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zoneId)
        return localDateTime.format(if (use24HourTime) dateTime24Formatter else dateTime12Formatter)
    }

    private fun resolveCurrencySymbol(currencyCode: String): String {
        if (currencyCode.equals("INR", ignoreCase = true)) return "₹"
        return runCatching {
            Currency.getInstance(currencyCode.uppercase(Locale.ENGLISH)).symbol
        }.getOrDefault(currencyCode)
    }
}

