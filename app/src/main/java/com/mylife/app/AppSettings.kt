package com.mylife.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** إعدادات المستخدم المحلية (لغة + مظهر). theme: 0 تلقائي، 1 فاتح، 2 داكن. */
object AppSettings {
    var lang by mutableStateOf("ar")
    var theme by mutableStateOf(0)
    private fun p(c: Context) = c.getSharedPreferences("mylife_prefs", Context.MODE_PRIVATE)
    fun load(c: Context) { lang = p(c).getString("lang", "ar") ?: "ar"; theme = p(c).getInt("theme", 0) }
    fun setLang(c: Context, v: String) { lang = v; p(c).edit().putString("lang", v).apply() }
    fun setTheme(c: Context, v: Int) { theme = v; p(c).edit().putInt("theme", v).apply() }
}

/** نص حسب اللغة الحالية. */
fun t(ar: String, en: String): String = if (AppSettings.lang == "en") en else ar
