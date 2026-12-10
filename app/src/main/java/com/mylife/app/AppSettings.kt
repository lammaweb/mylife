package com.mylife.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** إعدادات المستخدم المحلية (لغة + مظهر). theme: 0 تلقائي، 1 فاتح، 2 داكن. */
object AppSettings {
    var lang by mutableStateOf("ar")
    var theme by mutableStateOf(0)
    var soundOn by mutableStateOf(true)     // أصوات الإضافة والحذف
    var palette by mutableStateOf(0)        // لوحة الألوان (٠ محيطي، ١ بنفسجي، ٢ زمردي، ٣ غروب، ٤ وردي)
    var darkNow by mutableStateOf(false)    // يضبطه الثيم تلقائياً
    var alertsOn by mutableStateOf(true)    // تنبيهات ساعات العمل الطويلة
    var warnHours by mutableStateOf(10)
    var limitHours by mutableStateOf(12)
    var shiftStart by mutableStateOf(540)   // بداية الوردية بالدقائق من منتصف الليل (٥٤٠ = ٩:٠٠)
    var shiftHours by mutableStateOf(8)     // عدد ساعات الوردية
    var workDays by mutableStateOf(158)     // أيام العمل: بت لكل يوم (DayOfWeek 1=اثنين ... 7=أحد). الافتراضي بدون الجمعة والسبت
    var arabicDigits by mutableStateOf(false)   // الافتراضي أرقام 123 (الصفر العربي ٠ يشبه النقطة)
    private fun p(c: Context) = c.getSharedPreferences("mylife_prefs", Context.MODE_PRIVATE)
    fun load(c: Context) { lang = p(c).getString("lang", "ar") ?: "ar"; theme = p(c).getInt("theme", 0); arabicDigits = p(c).getBoolean("adigits", false)
        soundOn = p(c).getBoolean("soundOn", true); palette = p(c).getInt("palette", 0); alertsOn = p(c).getBoolean("alertsOn", true)
        warnHours = p(c).getInt("warnHours", 10); limitHours = p(c).getInt("limitHours", 12)
        shiftStart = p(c).getInt("shiftStart", 540); shiftHours = p(c).getInt("shiftHours", 8); workDays = p(c).getInt("workDays", 158) }
    fun setLang(c: Context, v: String) { lang = v; p(c).edit().putString("lang", v).apply() }
    fun setDigits(c: Context, v: Boolean) { arabicDigits = v; p(c).edit().putBoolean("adigits", v).apply() }
    fun setShift(c: Context, startMin: Int, hours: Int) { shiftStart = startMin; shiftHours = hours; p(c).edit().putInt("shiftStart", startMin).putInt("shiftHours", hours).apply() }
    fun setWorkDays(c: Context, v: Int) { workDays = v; p(c).edit().putInt("workDays", v).apply() }
    fun setPalette(c: Context, v: Int) { palette = v; p(c).edit().putInt("palette", v).apply() }
    fun setAlerts(c: Context, on: Boolean, warn: Int, limit: Int) { alertsOn = on; warnHours = warn; limitHours = limit; p(c).edit().putBoolean("alertsOn", on).putInt("warnHours", warn).putInt("limitHours", limit).apply() }
    fun setSound(c: Context, v: Boolean) { soundOn = v; p(c).edit().putBoolean("soundOn", v).apply() }
    fun setTheme(c: Context, v: Int) { theme = v; p(c).edit().putInt("theme", v).apply() }
}

/** نص حسب اللغة الحالية. */
/** يوحّد شكل الأرقام في أي نص (٠-٩ أو 0-9) حسب إعداد المستخدم، فلا يظهر نص بأرقام عربية ونص بإنجليزية. */
fun fixDigits(s: String): String {
    val toArabic = AppSettings.lang != "en" && AppSettings.arabicDigits
    val sb = StringBuilder(s.length)
    for (ch in s) sb.append(
        when {
            toArabic && ch in '0'..'9' -> '٠' + (ch - '0')
            !toArabic && ch in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    )
    return sb.toString()
}

/** نص حسب اللغة الحالية مع توحيد الأرقام. */
fun t(ar: String, en: String): String = fixDigits(if (AppSettings.lang == "en") en else ar)
