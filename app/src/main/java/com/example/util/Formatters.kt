package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val dateTimeFormatter = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault())
    private val timeFormatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val monthYearFormatter = SimpleDateFormat("MMM yyyy", Locale.getDefault())
    private val fileTimestampFormatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    fun currency(amount: Double, symbol: String = "₦"): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "NG")).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol${formatter.format(kotlin.math.abs(amount))}"
    }

    fun formatDate(millis: Long): String = dateFormatter.format(Date(millis))
    fun formatDateTime(millis: Long): String = dateTimeFormatter.format(Date(millis))
    fun formatTime(millis: Long): String = timeFormatter.format(Date(millis))
    fun formatMonthYear(millis: Long): String = monthYearFormatter.format(Date(millis))
    fun fileTimestamp(): String = fileTimestampFormatter.format(Date())

    fun formatMinutesOfDay(minutes: Int?): String {
        if (minutes == null) return "—"
        val h = (minutes / 60).coerceIn(0, 23)
        val m = (minutes % 60).coerceIn(0, 59)
        val amPm = if (h >= 12) "PM" else "AM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun formatMeasurementValue(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun convertInchesToCm(inches: Double): Double = ((inches * 2.54) * 100.0).roundToInt() / 100.0
    fun convertCmToInches(cm: Double): Double = ((cm / 2.54) * 100.0).roundToInt() / 100.0

    fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun startOfMonthMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun startOfWeekMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}

object ExternalIntents {
    fun dialPhone(context: Context, phoneNumber: String) {
        val clean = phoneNumber.trim()
        if (clean.isBlank()) {
            Toast.makeText(context, "No phone number saved", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "Phone dialer unavailable", Toast.LENGTH_SHORT).show() }
    }

    fun openWhatsApp(context: Context, rawNumber: String, prefilledMessage: String = "") {
        val digits = rawNumber.filter { it.isDigit() || it == '+' }
        if (digits.isBlank()) {
            Toast.makeText(context, "No WhatsApp number saved", Toast.LENGTH_SHORT).show()
            return
        }
        val intl = when {
            digits.startsWith("+") -> digits.drop(1)
            digits.startsWith("0") && digits.length == 11 -> "234" + digits.drop(1) // Nigeria default convenience
            else -> digits
        }
        val encodedMsg = Uri.encode(prefilledMessage)
        val url = if (prefilledMessage.isBlank()) {
            "https://wa.me/$intl"
        } else {
            "https://wa.me/$intl?text=$encodedMsg"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "WhatsApp or browser unavailable", Toast.LENGTH_SHORT).show() }
    }
}
