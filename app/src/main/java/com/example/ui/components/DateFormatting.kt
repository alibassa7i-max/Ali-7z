package com.example.ui.components

import android.text.format.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatting {

  private val frenchLocale = Locale.FRENCH

  fun formatConversationTimestamp(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    if (diff in 0 until 60_000L) return "À l'instant"

    val calMsg = Calendar.getInstance().apply { timeInMillis = timestamp }
    val calNow = Calendar.getInstance().apply { timeInMillis = now }

    return when {
      DateUtils.isToday(timestamp) ->
        SimpleDateFormat("HH:mm", frenchLocale).format(Date(timestamp))
      isYesterday(calMsg, calNow) -> "Hier"
      diff in 0 until 7 * DateUtils.DAY_IN_MILLIS ->
        SimpleDateFormat("EEE", frenchLocale).format(Date(timestamp))
      calMsg.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) ->
        SimpleDateFormat("d MMM", frenchLocale).format(Date(timestamp))
      else -> SimpleDateFormat("dd/MM/yy", frenchLocale).format(Date(timestamp))
    }
  }

  fun formatMessageTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return SimpleDateFormat("HH:mm", frenchLocale).format(Date(timestamp))
  }

  fun formatDayDivider(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val calMsg = Calendar.getInstance().apply { timeInMillis = timestamp }
    val calNow = Calendar.getInstance().apply { timeInMillis = System.currentTimeMillis() }

    return when {
      DateUtils.isToday(timestamp) -> "Aujourd'hui"
      isYesterday(calMsg, calNow) -> "Hier"
      calMsg.get(Calendar.YEAR) == calNow.get(Calendar.YEAR) ->
        SimpleDateFormat("EEEE d MMMM", frenchLocale).format(Date(timestamp))
          .replaceFirstChar { it.titlecase(frenchLocale) }
      else ->
        SimpleDateFormat("d MMMM yyyy", frenchLocale).format(Date(timestamp))
    }
  }

  fun isSameDay(ts1: Long, ts2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = ts1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = ts2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
      c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
  }

  private fun isYesterday(calMsg: Calendar, calNow: Calendar): Boolean {
    val yesterday = (calNow.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    return calMsg.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
      calMsg.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)
  }
}
