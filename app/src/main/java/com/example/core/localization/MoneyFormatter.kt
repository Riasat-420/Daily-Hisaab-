package com.example.core.localization

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object MoneyFormatter {
    private val wholeFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    private val decimalFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    /**
     * Formats integer minor units (e.g. paisa, 100 = 1 PKR) safely for both English (LTR)
     * and Urdu (RTL) without breaking sign placement or digit ordering.
     */
    fun format(
        amountMinor: Long,
        currencyCode: String = "PKR",
        isUrdu: Boolean = false,
        showSign: Boolean = false
    ): String {
        val negative = amountMinor < 0
        val absMinor = abs(amountMinor)
        val major = absMinor / 100
        val minor = absMinor % 100
        val numStr = if (minor == 0L) {
            wholeFormat.format(major)
        } else {
            decimalFormat.format(absMinor / 100.0)
        }
        val sign = when {
            negative -> "-"
            showSign && amountMinor > 0 -> "+"
            else -> ""
        }

        val formatted = if (isUrdu) {
            val urSuffix = when (currencyCode) {
                "PKR" -> "روپے"
                "USD" -> "ڈالر"
                "SAR" -> "ریال"
                "AED" -> "درہم"
                "GBP" -> "پاؤنڈ"
                "EUR" -> "یورو"
                else -> currencyCode
            }
            // Isolate numeric sign + number as LTR so "-25,000 روپے" reads cleanly in RTL
            "\u2066$sign$numStr\u2069 $urSuffix"
        } else {
            val prefix = when (currencyCode) {
                "PKR" -> "Rs. "
                "USD" -> "$"
                "SAR" -> "SAR "
                "AED" -> "AED "
                "GBP" -> "£"
                "EUR" -> "€"
                else -> "$currencyCode "
            }
            "\u2066$sign$prefix$numStr\u2069"
        }
        return formatted
    }

    /**
     * Parses a user-entered decimal string (e.g. "2500", "2500.50", "2,500") into positive minor units.
     * Returns null if invalid or <= 0 (when allowZero is false).
     */
    fun parseToMinor(input: String, allowZero: Boolean = false): Long? {
        val cleaned = input.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toBigDecimalOrNull() ?: return null
        val minor = try {
            value.movePointRight(2).longValueExact()
        } catch (_: ArithmeticException) {
            value.movePointRight(2).toLong()
        }
        if (minor < 0) return null
        if (!allowZero && minor == 0L) return null
        return minor
    }

    fun formatDate(timestampMillis: Long, isUrdu: Boolean): String {
        val locale = if (isUrdu) Locale("ur", "PK") else Locale.US
        val pattern = if (isUrdu) "d MMM yyyy" else "dd MMM yyyy"
        return SimpleDateFormat(pattern, locale).format(Date(timestampMillis))
    }

    fun formatDateTime(timestampMillis: Long, isUrdu: Boolean): String {
        val locale = if (isUrdu) Locale("ur", "PK") else Locale.US
        val pattern = if (isUrdu) "d MMM، h:mm a" else "dd MMM yyyy · hh:mm a"
        return SimpleDateFormat(pattern, locale).format(Date(timestampMillis))
    }

    fun formatMonthYear(timestampMillis: Long, isUrdu: Boolean): String {
        val locale = if (isUrdu) Locale("ur", "PK") else Locale.US
        return SimpleDateFormat("MMMM yyyy", locale).format(Date(timestampMillis))
    }
}
