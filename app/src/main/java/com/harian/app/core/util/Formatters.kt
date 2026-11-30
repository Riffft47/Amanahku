package com.harian.app.core.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val idLocale = Locale("id", "ID")
    private val rupiah: NumberFormat = NumberFormat.getCurrencyInstance(idLocale).apply {
        maximumFractionDigits = 0
    }
    private val number: NumberFormat = NumberFormat.getNumberInstance(idLocale)

    fun rupiah(amount: Long): String = rupiah.format(amount)
    fun number(value: Long): String = number.format(value)

    fun time(hour: Int, minute: Int, is24Hour: Boolean): String {
        val t = LocalTime.of(hour, minute)
        val pattern = if (is24Hour) "HH:mm" else "hh:mm a"
        return t.format(DateTimeFormatter.ofPattern(pattern, idLocale))
    }

    fun timeFromMinutes(minutes: Int, is24Hour: Boolean): String =
        time(minutes / 60, minutes % 60, is24Hour)

    fun date(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", idLocale))

    fun dateShort(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("d MMM yyyy", idLocale))

    fun dateTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", idLocale))

    fun greeting(hour: Int): String = when (hour) {
        in 3..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..18 -> "Selamat sore"
        else -> "Selamat malam"
    }

    fun countdown(millis: Long): String {
        if (millis <= 0) return "Sekarang"
        val totalSeconds = millis / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) "%dh %dm" .format(h, m) else if (m > 0) "%dm %ds".format(m, s) else "%ds".format(s)
    }
}
