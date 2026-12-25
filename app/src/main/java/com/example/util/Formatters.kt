package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    private val idLocale = Locale.forLanguageTag("id-ID")

    private val rupiahFormatter: NumberFormat
        get() = NumberFormat.getNumberInstance(idLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

    fun rupiah(amount: Long, showPlus: Boolean = false): String {
        val absStr = rupiahFormatter.format(kotlin.math.abs(amount))
        return when {
            amount < 0 -> "-Rp $absStr"
            showPlus && amount > 0 -> "+Rp $absStr"
            else -> "Rp $absStr"
        }
    }

    fun rupiahCompact(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000 -> "${sign}${String.format(idLocale, "%.1f", abs / 1_000_000.0).replace(",0", "")} jt"
            abs >= 1_000 -> "${sign}${abs / 1_000} rb"
            else -> "${sign}$abs"
        }
    }

    val monthsShort = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    val monthsFull = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun monthNameShort(month1Based: Int): String = monthsShort.getOrElse(month1Based - 1) { "Jan" }
    fun monthNameFull(month1Based: Int): String = monthsFull.getOrElse(month1Based - 1) { "Januari" }

    fun dateShort(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", idLocale)
        return sdf.format(Date(epochMillis))
    }

    fun dateCompact(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yy", idLocale)
        return sdf.format(Date(epochMillis))
    }

    fun dateTimeShort(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Belum pernah"
        val sdf = SimpleDateFormat("dd MMM, HH:mm", idLocale)
        return sdf.format(Date(epochMillis))
    }

    fun yearMonthOf(epochMillis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun parseAmount(input: String): Long {
        val digits = input.filter { it.isDigit() }
        return digits.toLongOrNull() ?: 0L
    }

    fun formatDigitsOnly(raw: String): String {
        return raw.filter { it.isDigit() }
    }
}
