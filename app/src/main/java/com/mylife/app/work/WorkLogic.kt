package com.mylife.app.work

import com.mylife.app.AppSettings
import com.mylife.app.data.WorkSession
import com.mylife.app.health.Level
import com.mylife.app.t
import com.mylife.app.util.*
import java.time.LocalDate
import java.time.YearMonth

/** يوم الوردية = اليوم اللي بدأت فيه الوردية، حتى لو انتهت بعد منتصف الليل (outNextDay). */
data class DayRow(
    val date: LocalDate, val firstIn: Int, val lastOut: Int?, val outNextDay: Boolean,
    val minutes: Int, val late: Boolean, val open: Boolean
)
data class WorkEval(val label: String, val level: Level, val msgs: List<String>)

object WorkLogic {
    val START: Int get() = AppSettings.shiftStart          // بداية الوردية (من الإعدادات)
    val TARGET: Int get() = AppSettings.shiftHours * 60     // هدف الوردية بالدقائق

    fun isWorkDay(d: LocalDate): Boolean = ((AppSettings.workDays shr d.dayOfWeek.value) and 1) == 1

    fun days(list: List<WorkSession>, nowMs: Long): List<DayRow> =
        list.groupBy { dateOf(it.startAt) }.map { (d, ss) ->
            val first = ss.minByOrNull { it.startAt }!!
            val last = ss.maxByOrNull { it.startAt }!!
            DayRow(d, minOfDay(first.startAt), last.endAt?.let { minOfDay(it) }, last.endAt?.let { dateOf(it) != d } ?: false,
                ss.sumOf { (((it.endAt ?: nowMs) - it.startAt) / 60000L).toInt() },
                minOfDay(first.startAt) > START, ss.any { it.endAt == null })
        }.sortedBy { it.date }

    /** أيام العمل المتوقعة حتى اليوم المحدد حسب أيام العمل في الإعدادات. */
    fun expectedDays(ym: YearMonth, upTo: Int): Int = (1..upTo).count { isWorkDay(ym.atDay(it)) }

    fun evaluate(rows: List<DayRow>): WorkEval {
        val cnt = rows.size
        if (cnt == 0) return WorkEval(t("محتاج بيانات", "Need data"), Level.WARN,
            listOf(t("لسه مفيش أيام كفاية. سجّل حضورك وانصرافك وأقيّمك.", "Not enough days yet. Log your work and I will review it.")))
        val tot = rows.sumOf { it.minutes }; val avg = tot / cnt
        val late = rows.count { it.late }
        val ot = rows.sumOf { maxOf(0, it.minutes - TARGET) }
        val short = rows.count { it.minutes < TARGET * 0.94 }
        var sc = 100.0 - late * 5 - short * 6 - (if (avg < TARGET) (TARGET - avg) / 3.0 else 0.0) + minOf(8.0, ot / 90.0)
        sc = sc.coerceIn(0.0, 100.0)
        val s = sc.toInt()
        val (label, level) = when {
            s >= 75 -> t("حلو", "Good") to Level.NORMAL
            s >= 55 -> t("مقبول", "Fair") to Level.WARN
            else -> t("مش حلو", "Poor") to Level.HIGH
        }
        val m = mutableListOf<String>()
        m += t("تقييمك ${n(s)} من ١٠٠. متوسط وردياتك ${fmtDur(avg)} على ${n(cnt)} يوم.", "Score $s/100. Average shift ${fmtDur(avg)} over $cnt days.")
        m += if (late > 0) t("اتأخرت ${n(late)} يوم عن ${fmtClock(START)}.", "Late $late day(s) after ${fmtClock(START)}.") else t("التزامك بالمواعيد ممتاز.", "Great punctuality.")
        if (avg < TARGET) m += t("ناقصك حوالي ${fmtDur(TARGET - avg)} في الوردية عشان توصل لـ ${fmtDur(TARGET)}.", "About ${fmtDur(TARGET - avg)} short of ${fmtDur(TARGET)} per shift.")
        if (ot > TARGET * 1.25) m += t("الإضافي كبير (${fmtDur(ot)}). خد راحة.", "Overtime is high (${fmtDur(ot)}). Take a rest.")
        m += when {
            late >= 2 -> t("اقتراح: حضّر حاجتك قبل الوردية وانزل بدري ١٥ دقيقة.", "Tip: prepare ahead and leave 15 min early.")
            avg >= TARGET -> t("اقتراح: كمّل كده وخلّي لك وقت راحة ونوم كفاية بعد الوردية.", "Tip: keep it up and protect your rest and sleep.")
            else -> t("اقتراح: حدّد أهم ٣ مهام في أول الوردية عشان ساعاتك تتحول لإنتاجية.", "Tip: pick your top 3 tasks at the start of each shift.")
        }
        return WorkEval(label, level, m)
    }
}
