package com.pro.naylaibaonhieu.common

import android.content.Context
import com.pro.naylaibaonhieu.R
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateUtils {
    private val keyFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val shortDisplayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val fileTimestampFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")

    fun todayKey(): String = LocalDate.now(ZoneId.systemDefault()).format(keyFormatter)

    fun parseDate(dateKey: String): LocalDate? {
        return runCatching { LocalDate.parse(dateKey, keyFormatter) }.getOrNull()
    }

    fun parseYearMonth(dateKey: String): YearMonth? {
        return parseDate(dateKey)?.let { YearMonth.from(it) }
    }

    fun formatDisplayDate(dateKey: String): String {
        return try {
            val date = LocalDate.parse(dateKey, keyFormatter)
            date.format(displayFormatter)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatShortTabLabel(context: Context, dateKey: String): String {
        return try {
            val date = LocalDate.parse(dateKey, keyFormatter)
            val today = LocalDate.now(ZoneId.systemDefault())
            when (date) {
                today -> context.getString(R.string.today_short_label, date.format(shortDisplayFormatter))
                today.minusDays(1) -> context.getString(R.string.yesterday_short_label, date.format(shortDisplayFormatter))
                else -> date.format(displayFormatter)
            }
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatMonthTitle(context: Context, yearMonth: YearMonth): String {
        return if (LocaleHelper.getCurrentLanguage(context) == LocaleHelper.LANG_EN) {
            val monthName = yearMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            "$monthName ${yearMonth.year}"
        } else {
            context.getString(R.string.month_title_format, yearMonth.monthValue, yearMonth.year)
        }
    }

    fun formatTime(epochMillis: Long): String {
        val dateTime = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(epochMillis),
            ZoneId.systemDefault()
        )
        return dateTime.format(timeFormatter)
    }

    fun formatDateTime(epochMillis: Long): String {
        val dateTime = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(epochMillis),
            ZoneId.systemDefault()
        )
        return "${dateTime.format(displayFormatter)} ${dateTime.format(timeFormatter)}"
    }

    fun currentFileTimestamp(): String {
        return LocalDateTime.now(ZoneId.systemDefault()).format(fileTimestampFormatter)
    }

    /**
     * Returns milliseconds remaining until the next 00:00:01 local time,
     * so an open screen can automatically roll over to a new daily sheet at midnight.
     */
    fun millisUntilNextMidnight(): Long {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay().plusSeconds(1)
        return ChronoUnit.MILLIS.between(now, nextMidnight).coerceAtLeast(1_000L)
    }
}
