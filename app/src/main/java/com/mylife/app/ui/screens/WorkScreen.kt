package com.mylife.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.core.content.ContextCompat
import com.mylife.app.AppSettings
import com.mylife.app.notify.WorkAlerts
import com.mylife.app.MyLifeApp
import com.mylife.app.data.WorkSession
import com.mylife.app.report.ReportPdf
import com.mylife.app.t
import com.mylife.app.ui.theme.*
import com.mylife.app.util.*
import com.mylife.app.work.DayRow
import com.mylife.app.work.WorkLogic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun WorkScreen() {
    val ctx = LocalContext.current
    val db = (ctx.applicationContext as MyLifeApp).db
    val scope = rememberCoroutineScope()
    var off by remember { mutableStateOf(0) }
    val ym = YearMonth.now().plusMonths(off.toLong())
    val cur = off == 0
    val sessions by db.work().observeRange(monthStartMs(ym) - 86_400_000L, monthEndMs(ym)).collectAsState(emptyList())
    val open by db.work().observeOpen().collectAsState(null)
    val now by produceState(System.currentTimeMillis()) { while (true) { value = System.currentTimeMillis(); delay(30_000) } }
    val allRows = WorkLogic.days(sessions, now)
    val rows = allRows.filter { YearMonth.from(it.date) == ym }
    val cells = maxOf(9, AppSettings.shiftHours + 1)
    val tot = rows.sumOf { it.minutes }
    val exp = WorkLogic.expectedDays(ym, if (cur) LocalDate.now().dayOfMonth else ym.lengthOfMonth()) * WorkLogic.TARGET
    val ev = WorkLogic.evaluate(rows.filter { !it.open })
    val activeDate = open?.let { dateOf(it.startAt) } ?: LocalDate.now()
    val today = allRows.firstOrNull { it.date == activeDate }
    val ot = rows.sumOf { maxOf(0, it.minutes - WorkLogic.TARGET) }
    var manual by remember { mutableStateOf(false) }
    val staleOpen = open != null && (now - open!!.startAt) > 20 * 3_600_000L
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(open?.startAt) { open?.let { if (it.endAt == null) WorkAlerts.schedule(ctx, it.startAt) } }
    var shownTot by remember { mutableStateOf(0) }
    LaunchedEffect(tot) { shownTot = tot }
    val animTot by animateIntAsState(shownTot, tween(900), label = "tot")

    LazyColumn(Modifier.fillMaxSize().screenBackground(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(t("ساعات العمل", "Work hours"), fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        if (cur && today?.open == true) item { HealthAlertBanner(today.minutes) }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ off-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "prev") }
                    Text(monthLabel(ym), fontWeight = FontWeight.Bold)
                    IconButton({ off++ }, enabled = !cur) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "next") }
                }
            }
        }
        if (cur) item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ring((today?.minutes ?: 0) / WorkLogic.TARGET.toFloat(), t("من ${n(AppSettings.shiftHours)} ساعات", "of ${AppSettings.shiftHours}h"), fmtDur(today?.minutes ?: 0), SkyBlue, 110.dp)
                    Column(Modifier.weight(1f)) {
                        KV(t("الحضور", "In"), today?.let { fmtClock(it.firstIn) } ?: "—")
                        KV(t("الانصراف", "Out"), today?.lastOut?.takeIf { !today.open }?.let { fmtClock(it) + if (today.outNextDay) " +${n(1)}" else "" } ?: "—")
                        KV(t("التأخير", "Late"), today?.takeIf { it.late }?.let { fmtDur(it.firstIn - WorkLogic.START) } ?: t("لا يوجد", "None"))
                        KV(t("الإضافي", "Overtime"), today?.takeIf { it.minutes > WorkLogic.TARGET }?.let { fmtDur(it.minutes - WorkLogic.TARGET) } ?: "—")
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (staleOpen) {
                    Text(t("عندك حضور مفتوح من أكتر من ٢٠ ساعة بدون انصراف.", "You have a check-in open for more than 20 hours."), color = MaterialTheme.colorScheme.error)
                    TextButton({ Sfx.delete(); scope.launch { db.work().delete(open!!); WorkAlerts.cancel(ctx) } }) { Text(t("حذف الحضور القديم", "Delete old check-in")) }
                } else Button(
                    onClick = {
                        scope.launch {
                            val o = open
                            if (o != null) { db.work().upsert(o.copy(endAt = System.currentTimeMillis())); WorkAlerts.cancel(ctx); Sfx.done() }
                            else {
                                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                                    notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                                val ms = System.currentTimeMillis()
                                db.work().upsert(WorkSession(startAt = ms, lateMinutes = maxOf(0, minOfDay(ms) - WorkLogic.START)))
                                WorkAlerts.schedule(ctx, ms); Sfx.add()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = BtnBg, contentColor = BtnFg)
                ) { Text(if (open != null) t("تسجيل انصراف الآن", "Check out") else t("تسجيل حضور الآن", "Check in")) }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(t("وقت العمل - آخر ٧ أيام", "Time at work - last 7 days"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                if (rows.isEmpty()) Text("—") else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.takeLast(7).forEach { r -> PillBar(r, cells, Modifier.weight(1f)) }
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(t("تجميع الشهر", "Month total"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(fmtDur(animTot), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = SkyBlue)
                Text(t("من ", "of ") + fmtDur(exp) + t(" متوقع", " expected"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(progress = { if (exp == 0) 0f else (tot / exp.toFloat()).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = SkyBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mini(t("أيام العمل", "Work days"), n(rows.size), Modifier.weight(1f))
                    Mini(t("المتوسط", "Average"), if (rows.isEmpty()) "—" else fmtDur(tot / rows.size), Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mini(t("إجمالي الإضافي", "Overtime"), fmtDur(ot), Modifier.weight(1f))
                    Mini(t("أيام التأخير", "Late days"), n(rows.count { it.late }), Modifier.weight(1f))
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(t("جدول الشهر", "Monthly table"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                TableRow(listOf(t("اليوم", "Day"), t("حضور", "In"), t("انصراف", "Out"), t("المدة", "Hours"), ""), header = true)
                rows.forEach { r ->
                    TableRow(listOf(n(r.date.dayOfMonth), fmtClock(r.firstIn), if (r.open) "…" else r.lastOut?.let { fmtClock(it) + if (r.outNextDay) " +${n(1)}" else "" } ?: "—", fmtDur(r.minutes),
                        if (r.late) t("تأخير", "Late") else if (r.minutes > WorkLogic.TARGET) t("إضافي", "OT") else ""))
                }
                if (rows.isEmpty()) Text("—")
                TableRow(listOf(t("الإجمالي", "Total"), "", "", fmtDur(tot), ""), bold = true)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ manual = true }, Modifier.weight(1f)) { Text(t("إضافة/تعديل يوم", "Add / edit day")) }
                    OutlinedButton({
                        val f = ReportPdf.write(ctx, t("تقرير ساعات العمل - ", "Work report - ") + monthLabel(ym),
                            listOf(t("اليوم", "Day"), t("حضور", "In"), t("انصراف", "Out"), t("المدة", "Hours")),
                            rows.map { listOf(n(it.date.dayOfMonth), fmtClock(it.firstIn), it.lastOut?.takeIf { _ -> !it.open }?.let { o -> fmtClock(o) + if (it.outNextDay) " +1" else "" } ?: "—", fmtDur(it.minutes)) } +
                                listOf(listOf(t("الإجمالي", "Total"), "", "", fmtDur(tot))))
                        ReportPdf.share(ctx, f)
                    }, Modifier.weight(1f)) { Text(t("تقرير PDF", "PDF report")) }
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.surfaceVariant) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("مساعد MyLife", "MyLife assistant"), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Pill(ev.label, levelColor(ev.level))
                }
                Spacer(Modifier.height(6.dp))
                ev.msgs.forEach { Text(it, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                Text(t("التقييم بقواعد محلية، والذكاء الاصطناعي الكامل بيتضاف لاحقاً.", "Local rules for now; full AI comes later."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Copyright() }
    }
    if (manual) ManualDialog(ym, onDismiss = { manual = false }) { day, a, b ->
        Sfx.add()
        scope.launch {
            val d = ym.atDay(day); val s = dayStartMs(d)
            db.work().deleteRange(s, s + 86_399_999L)
            db.work().upsert(WorkSession(startAt = s + a * 60_000L, endAt = s + b * 60_000L, lateMinutes = maxOf(0, a - WorkLogic.START)))
        }
        manual = false
    }
}

@Composable private fun KV(k: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(k, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(v, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
@Composable private fun Mini(k: String, v: String, m: Modifier) {
    Column(m.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp)) {
        Text(k, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(v, fontWeight = FontWeight.Bold)
    }
}
@Composable private fun TableRow(c: List<String>, header: Boolean = false, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        c.forEachIndexed { i, s ->
            Text(s, Modifier.weight(if (i == 4) .8f else 1f), fontSize = if (header) 11.sp else 12.sp, textAlign = TextAlign.Center,
                fontWeight = if (bold || (i == 3 && !header)) FontWeight.Bold else FontWeight.Normal,
                color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else if (i == 4 && s.isNotEmpty() && s == t("تأخير", "Late")) SkyBlue else MaterialTheme.colorScheme.onSurface)
        }
    }
}
@Composable private fun PillBar(r: DayRow, cells: Int, m: Modifier) {
    val h = (r.minutes / 60f).toInt().coerceIn(0, cells)
    Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(BtnBg).padding(horizontal = 4.dp, vertical = 2.dp)) {
            Text(n("%.1f".format(r.minutes / 60f)), color = BtnFg, fontSize = 10.sp)
        }
        for (k in cells downTo 1) Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))
            .background(if (k <= h) Lime else MaterialTheme.colorScheme.surfaceVariant))
        Text(n(r.date.dayOfMonth), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable private fun ManualDialog(ym: YearMonth, onDismiss: () -> Unit, onSave: (Int, Int, Int) -> Unit) {
    var day by remember { mutableStateOf("") }; var a by remember { mutableStateOf(hhmm(AppSettings.shiftStart)) }; var b by remember { mutableStateOf(hhmm(AppSettings.shiftStart + AppSettings.shiftHours * 60)) }
    var err by remember { mutableStateOf(false) }
    fun hm(s: String): Int? { val p = s.split(":"); if (p.size != 2) return null; val h = p[0].toIntOrNull() ?: return null; val m = p[1].toIntOrNull() ?: return null
        return if (h in 0..23 && m in 0..59) h * 60 + m else null }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(t("إضافة / تعديل يوم", "Add / edit day")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(day, { day = it }, label = { Text(t("رقم اليوم (١–${ym.lengthOfMonth()})", "Day (1–${ym.lengthOfMonth()})")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(a, { a = it }, label = { Text(t("حضور (HH:mm)", "In (HH:mm)")) }, singleLine = true)
                OutlinedTextField(b, { b = it }, label = { Text(t("انصراف (HH:mm)", "Out (HH:mm)")) }, singleLine = true)
                if (err) Text(t("راجع البيانات (الحضور والانصراف لازم يختلفوا)", "Check values (in and out must differ)"), color = MaterialTheme.colorScheme.error)
                Text(t("لو الانصراف بعد منتصف الليل اكتبه عادي (مثلاً 03:00) وهيتحسب لليوم التالي.", "If you check out after midnight just type it (e.g. 03:00); it counts for the next day."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton({
            val d = day.toIntOrNull(); val x = hm(a); val y = hm(b)
            if (d == null || d !in 1..ym.lengthOfMonth() || x == null || y == null || y == x) err = true else onSave(d, x, if (y < x) y + 1440 else y)
        }) { Text(t("حفظ", "Save")) } },
        dismissButton = { TextButton(onDismiss) { Text(t("إلغاء", "Cancel")) } })
}

private fun hhmm(m: Int): String = "%02d:%02d".format((m / 60) % 24, m % 60)
