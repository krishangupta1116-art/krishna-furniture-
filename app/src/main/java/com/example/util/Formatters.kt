package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.ENGLISH)
    private val billDatePrefix = SimpleDateFormat("yyMMdd", Locale.ENGLISH)

    /** Formats amount using Indian numbering format: ₹1,25,000 */
    fun formatRupee(amount: Double, showDecimals: Boolean = false): String {
        val isNegative = amount < 0
        val absVal = abs(amount)
        val formatted = if (showDecimals && absVal % 1.0 != 0.0) {
            val parts = String.format(Locale.ENGLISH, "%.2f", absVal).split(".")
            "${formatIndianDigits(parts[0])}.${parts[1]}"
        } else {
            formatIndianDigits(absVal.roundToLong().toString())
        }
        return if (isNegative) "-₹$formatted" else "₹$formatted"
    }

    private fun formatIndianDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun generateItemCode(prefix: String = "KF"): String {
        val clean = prefix.uppercase(Locale.ENGLISH).filter { it.isLetterOrDigit() }.take(3).ifEmpty { "KF" }
        val suffix = UUID.randomUUID().toString().replace("-", "").take(4).uppercase(Locale.ENGLISH)
        return "$clean-$suffix"
    }

    fun generateBillNumber(sequence: Int): String {
        val prefix = billDatePrefix.format(Date())
        return "KF-$prefix-${sequence.toString().padStart(3, '0')}"
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun parseDoubleOrNull(raw: String): Double? =
        raw.replace(",", "").replace("₹", "").trim().toDoubleOrNull()

    fun parseIntOrNull(raw: String): Int? =
        raw.replace(",", "").trim().toIntOrNull()
}
