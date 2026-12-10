package com.mylife.app.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.mylife.app.AppSettings
import kotlin.math.PI
import kotlin.math.sin

/** أصوات قصيرة مولّدة برمجياً (بدون ملفات): إضافة، حذف، إنجاز. تُكتم من الإعدادات. */
object Sfx {
    fun add() = play(listOf(660 to 70, 880 to 100))
    fun delete() = play(listOf(520 to 70, 320 to 120))
    fun done() = play(listOf(784 to 60, 1175 to 110))

    private fun play(notes: List<Pair<Int, Int>>) {
        if (!AppSettings.soundOn) return
        Thread {
            try {
                val rate = 22050
                val total = notes.sumOf { rate * it.second / 1000 }
                val data = ShortArray(total)
                var pos = 0
                for ((f, ms) in notes) {
                    val n = rate * ms / 1000
                    for (i in 0 until n) {
                        val env = minOf(1f, i / 200f, (n - i) / 400f).coerceAtLeast(0f)
                        data[pos++] = (sin(2.0 * PI * f * i / rate) * Short.MAX_VALUE * 0.35 * env).toInt().toShort()
                    }
                }
                val at = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(data.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
                at.write(data, 0, data.size); at.play()
                Thread.sleep(notes.sumOf { it.second }.toLong() + 120)
                at.release()
            } catch (_: Exception) { }
        }.start()
    }
}
