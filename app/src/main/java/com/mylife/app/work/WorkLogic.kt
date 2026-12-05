package com.mylife.app.work

import com.mylife.app.data.WorkSession
import com.mylife.app.health.Level
import com.mylife.app.t
import com.mylife.app.util.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class DayRow(val date: LocalDate, val firstIn: Int, val lastOut: Int?, val minutes: Int, val late: Boolean, val open: Boolean)
data class WorkEval(val label: String, val level: Level, val msgs: List<String>)

object WorkLogic {
    const val START = 9 * 60      // بداية الدوام الرسمي ٩:٠٠ (هتبقى قابلة للتعديل من الإعدادات)
    const val TARGET = 8 * 60     // هدف اليوم ٨ ساعات

    fun days(list: List<WorkSession>, nowMs: Long): List<DayRow> =
        list.groupBy { dateOf(it.startAt) }.map { (d, ss) ->
            val first = ss.minByOrNull { it.startAt }!!
            val last = ss.maxByOrNull { it.startAt }!!
            DayRow(d, minOfDay(first.startAt), last.endAt?.let { minOfDay(it) },
                ss.sumOf { (((it.endAt ?: nowMs) - it.startAt) / 60000L).toInt() },
                minOfDay(first.startAt) > START, ss.any { it.endAt == null })
        }.sortedBy { it.date }

    /** أيام العمل المتوقعة (بدون الجمعة والسبت) حتى اليوم المحدد. */
    fun expectedDays(ym: YearMonth, upTo: Int): Int =
        (1..upTo).count { val w = ym.atDay(it).dayOfWeek; w != DayOfWeek.FRIDAY && w != DayOfWeek.SATURDAY }

    fun evaluate(rows: List<DayRow>): WorkEval {
        val cnt = rows.size
        if (cnt == 0) return WorkEval(t("محتاج بيانات", "Need data"), Level.WARN,
            listOf(t("لسه مفيش أيام كفاية. سجّل حضورك وانصرافك وأقيّمك.", "Not enough days yet. Log your work and I will review it.")))
        val tot = rows.sumOf { it.minutes }; val avg = tot / cnt
        val late = rows.count { it.late }
        val ot = rows.sumOf { maxOf(0, it.minutes - TARGET) }
        val short = rows.count { it.minutes < 450 }
        var sc = 100.0 - late * 5 - short * 6 - (if (avg < TARGET) (TARGET - avg) / 3.0 else 0.0) + minOf(8.0, ot / 90.0)
        sc = sc.coerceIn(0.0, 100.0)
        val s = sc.toInt()
        val (label, level) = when {
            s >= 75 -> t("حلو", "Good") to Level.NORMAL
            s >= 55 -> t("مقبول", "Fair") to Level.WARN
            else -> t("مش حلو", "Poor") to Level.HIGH
        }
        val m = mutableListOf<String>()
        m += t("تقييمك ${n(s)} من ١٠٠. متوسط يومك ${fmtDur(avg)} على ${n(cnt)} يوم.", "Score $s/100. Daily average ${fmtDur(avg)} over $cnt days.")
        m += if (late > 0) t("اتأخرت ${n(late)} يوم عن ٩:٠٠.", "Late $late day(s) after 9:00.") else t("التزامك بالمواعيد ممتاز.", "Great punctuality.")
        if (avg < TARGET) m += t("ناقصك حوالي ${fmtDur(TARGET - avg)} في اليوم عشان توصل لـ ٨ ساعات.", "About ${fmtDur(TARGET - avg)} short of 8h per day.")
        if (ot > 600) m += t("الإضافي كبير (${fmtDur(ot)}). خد راحة.", "Overtime is high (${fmtDur(ot)}). Take a rest.")
        m += when {
            late >= 2 -> t("اقتراح: حضّر حاجتك من الليلة وانزل بدري ١٥ دقيقة.", "Tip: prepare the night before and leave 15 min early.")
            avg >= TARGET -> t("اقتراح: كمّل كده وخلّي لك وقت راحة بعد الشغل.", "Tip: keep it up and protect your rest time.")
            else -> t("اقتراح: حدّد أهم ٣ مهام الصبح عشان ساعاتك تتحول لإنتاجية.", "Tip: pick your top 3 tasks each morning.")
        }
        return WorkEval(label, level, m)
    }
}
