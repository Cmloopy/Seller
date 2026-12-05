package com.pro.naylaibaonhieu.common

import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {
    private val viLocale = Locale.Builder().setLanguage("vi").setRegion("VN").build()

    fun format(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(viLocale)
        return "${formatter.format(amount)} đ"
    }

    fun formatCompact(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(viLocale)
        return formatter.format(amount)
    }

    fun parseLong(input: String): Long? {
        val cleaned = input.replace(".", "").replace(",", "").replace(" ", "").trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()
    }
}
