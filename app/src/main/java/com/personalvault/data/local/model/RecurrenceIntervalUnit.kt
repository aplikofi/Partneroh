package com.personalvault.data.local.model

/**
 * Units supported by recurring expense intervals, each paired with its user-facing wheel cap.
 */
enum class RecurrenceIntervalUnit(
    val pluralLabel: String,
    val singularLabel: String,
    val maxPeriod: Int
) {
    DAYS("days", "day", 31),
    MONTHS("months", "month", 12),
    YEARS("years", "year", 10);

    fun formatValue(value: Int): String {
        val safeValue = value.coerceIn(1, maxPeriod)
        val unitLabel = if (safeValue == 1) singularLabel else pluralLabel
        return "$safeValue $unitLabel"
    }
}
