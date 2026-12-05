package com.mylife.app.update

import com.mylife.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object UpdateChecker {
    data class Info(val version: String, val url: String, val notes: String)

    suspend fun latest(): Info? = withContext(Dispatchers.IO) {
        if (BuildConfig.GITHUB_REPO == "OWNER/REPO") return@withContext null
        runCatching {
            val c = URL("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest")
                .openConnection() as HttpURLConnection
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.connectTimeout = 8000; c.readTimeout = 8000
            if (c.responseCode != 200) return@runCatching null
            val j = JSONObject(c.inputStream.bufferedReader().readText())
            val assets = j.getJSONArray("assets")
            val url = if (assets.length() > 0) assets.getJSONObject(0).getString("browser_download_url")
                      else j.getString("html_url")
            Info(j.getString("tag_name").removePrefix("v"), url, j.optString("body"))
        }.getOrNull()
    }

    fun isNewer(remote: String, local: String): Boolean {
        val a = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val b = local.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
