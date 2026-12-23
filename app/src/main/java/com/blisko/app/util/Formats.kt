package com.blisko.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formats {

    fun time(ts: Long, use24h: Boolean): String {
        val pattern = if (use24h) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ts))
    }

    fun chatStamp(ts: Long, use24h: Boolean): String {
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = ts }
        val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
        val sameDay = sameYear && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
        if (sameDay) return time(ts, use24h)
        if (sameYear) {
            now.add(Calendar.DAY_OF_YEAR, -1)
            val yesterday = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
            if (yesterday) return "Wczoraj"
        }
        val pattern = if (sameYear) "dd.MM" else "dd.MM.yy"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ts))
    }
}
