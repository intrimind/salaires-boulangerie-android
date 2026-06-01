package com.example.ui.utils

import java.text.NumberFormat
import java.util.Locale

object FormatUtils {
    fun formatCurrency(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.FRENCH)
        formatter.minimumFractionDigits = 0
        formatter.maximumFractionDigits = 2
        return formatter.format(amount)
    }

    fun parseCurrency(amountString: String): Double {
        return try {
            NumberFormat.getNumberInstance(Locale.FRENCH).parse(amountString)?.toDouble() ?: 0.0
        } catch (e: Exception) {
            amountString.replace(" ", "").replace(",", ".").toDoubleOrNull() ?: 0.0
        }
    }
}
