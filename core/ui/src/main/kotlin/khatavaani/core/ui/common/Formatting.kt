package khatavaani.core.ui.common

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val inrLocale: Locale = Locale.forLanguageTag("en-IN")
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM, h:mm a", Locale.ENGLISH)

fun formatInr(paise: Long): String {
  val rupees = abs(paise) / 100.0
  val formatter = NumberFormat.getNumberInstance(inrLocale).apply {
    minimumFractionDigits = if (abs(paise) % 100L == 0L) 0 else 2
    maximumFractionDigits = 2
  }
  return "₹${formatter.format(rupees)}"
}

fun formatTransactionTime(epochMillis: Long): String {
  val zone = ZoneId.systemDefault()
  val zoned = Instant.ofEpochMilli(epochMillis).atZone(zone)
  val today = LocalDate.now(zone)
  return if (zoned.toLocalDate() == today) {
    "Today, ${zoned.format(timeFormatter)}"
  } else {
    zoned.format(dateTimeFormatter)
  }
}

fun initialsFor(name: String): String {
  val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
  return when {
    parts.isEmpty() -> "?"
    parts.size == 1 -> parts.first().take(2).uppercase()
    else -> "${parts.first().first()}${parts.last().first()}".uppercase()
  }
}
