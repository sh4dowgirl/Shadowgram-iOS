package com.draniktt.shadowgram.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Telegram-style timestamps ("14:03", "Yesterday", "12 Mar"). */
object TimeFormat {
    private val locale: Locale get() = Locale.getDefault()

    fun time(epochSeconds: Int): String =
        SimpleDateFormat("HH:mm", locale).format(Date(epochSeconds * 1000L))

    fun chatTime(epochSeconds: Int, now: Long = System.currentTimeMillis()): String {
        if (epochSeconds <= 0) return ""
        val calendar = Calendar.getInstance().apply { timeInMillis = epochSeconds * 1000L }
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return when {
            sameDay(calendar, today) -> time(epochSeconds)
            sameDay(calendar, yesterday) -> if (locale.language.startsWith("ru")) "вчера" else "yesterday"
            calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) ->
                SimpleDateFormat("d MMM", locale).format(Date(epochSeconds * 1000L))

            else -> SimpleDateFormat("dd.MM.yy", locale).format(Date(epochSeconds * 1000L))
        }
    }

    fun daySeparator(epochSeconds: Int, now: Long = System.currentTimeMillis()): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = epochSeconds * 1000L }
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val russian = locale.language.startsWith("ru")
        return when {
            sameDay(calendar, today) -> if (russian) "Сегодня" else "Today"
            sameDay(calendar, yesterday) -> if (russian) "Вчера" else "Yesterday"
            else -> SimpleDateFormat("d MMMM", locale).format(Date(epochSeconds * 1000L))
        }
    }

    fun fullDate(epochSeconds: Int): String =
        SimpleDateFormat("d MMM, HH:mm", locale).format(Date(epochSeconds * 1000L))

    fun lastSeen(epochSeconds: Int, russian: Boolean): String {
        val formatted = SimpleDateFormat("d MMM, HH:mm", locale).format(Date(epochSeconds * 1000L))
        return if (russian) formatted else formatted
    }

    private fun sameDay(first: Calendar, second: Calendar): Boolean =
        first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
            first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
}
