package com.mylife.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** إعدادات المستخدم المحلية (لغة + مظهر). theme: 0 تلقائي، 1 فاتح، 2 داكن. */
object AppSettings {
    var lang by mutableStateOf("ar")
    var theme by mutableStateOf(0)
    var arabicDigits by mutableStateOf(false)   // الافتراضي أرقام 123 (الصفر العربي ٠ يشبه النقطة)
    private fun p(c: Context) = c.getSharedPreferences("mylife_prefs", Context.MODE_PRIVATE)
    fun load(c: Context) { lang = p(c).getString("lang", "ar") ?: "ar"; theme = p(c).getInt("theme", 0); arabicDigits = p(c).getBoolean("adigits", false) }
    fun setLang(c: Context, v: String) { lang = v; p(c).edit().putString("lang", v).apply() }
    fun setDigits(c: Context, v: Boolean) { arabicDigits = v; p(c).edit().putBoolean("adigits", v).apply() }
    fun setTheme(c: Context, v: Int) { theme = v; p(c).edit().putInt("theme", v).apply() }
}

/** نص حسب اللغة الحالية. */
fun t(ar: String, en: String): String = if (AppSettings.lang == "en") en else ar
