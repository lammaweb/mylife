package com.mylife.app.util

import com.mylife.app.AppSettings
import com.mylife.app.t
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

fun n(x: Any): String {
    val s = x.toString()
    return if (AppSettings.lang == "en" || !AppSettings.arabicDigits) s else s.map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
}
fun locale(): Locale = if (AppSettings.lang == "en") Locale.ENGLISH else Locale.forLanguageTag("ar-EG")
fun minOfDay(ms: Long): Int { val z = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()); return z.hour * 60 + z.minute }
fun dateOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
fun dayStartMs(d: LocalDate): Long = d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun monthStartMs(ym: YearMonth): Long = dayStartMs(ym.atDay(1))
fun monthEndMs(ym: YearMonth): Long = monthStartMs(ym.plusMonths(1)) - 1
fun monthLabel(ym: YearMonth): String = ym.month.getDisplayName(TextStyle.FULL, locale()) + " " + n(ym.year)
fun fmtClock(m: Int): String {
    val h24 = (m / 60) % 24
    val p = if (h24 < 12) t("ص", "AM") else t("م", "PM")
    val h = if (h24 % 12 == 0) 12 else h24 % 12
    return n(h) + ":" + n("%02d".format(m % 60)) + " " + p
}
fun fmtDur(m: Int): String = n(m / 60) + t("س ", "h ") + n(m % 60) + t("د", "m")
