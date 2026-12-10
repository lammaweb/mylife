package com.mylife.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.mylife.app.AppSettings
import com.mylife.app.MyLifeApp
import com.mylife.app.data.AppDatabase
import com.mylife.app.health.HealthEvaluator
import com.mylife.app.t
import com.mylife.app.ui.LocalSession
import com.mylife.app.ui.nav.Screen
import com.mylife.app.ui.theme.*
import com.mylife.app.util.*
import com.mylife.app.work.WorkLogic
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(onOpen: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val db = (ctx.applicationContext as MyLifeApp).db
    val session = LocalSession.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(15_000) } }
    val tasks by db.tasks().observeAll().collectAsState(emptyList())
    val notes by db.notes().observeAll().collectAsState(emptyList())
    val ym = YearMonth.now()
    val sessions by db.work().observeRange(monthStartMs(ym) - 86_400_000L, monthEndMs(ym)).collectAsState(emptyList())
    val open by db.work().observeOpen().collectAsState(null)
    val bpms by db.health().observeByType("BPM").collectAsState(emptyList())
    val bps by db.health().observeByType("BP").collectAsState(emptyList())
    val sugars by db.health().observeByType("SUGAR").collectAsState(emptyList())
    val dayStart = remember(now.toLocalDate()) { dayStartMs(now.toLocalDate()) }
    val steps by db.health().sumSince("STEPS", dayStart).collectAsState(0.0)
    val water by db.health().sumSince("WATER", dayStart).collectAsState(0.0)
    val activeDate = open?.let { dateOf(it.startAt) } ?: now.toLocalDate()
    val today = WorkLogic.days(sessions, System.currentTimeMillis()).firstOrNull { it.date == activeDate }

    val h = now.hour
    val greet = if (h < 12) t("صباح الخير", "Good morning") else t("مساء الخير", "Good evening")
    val name = session.name.ifBlank { FirebaseAuth.getInstance().currentUser?.displayName ?: t("صديقي", "friend") }
    val date = n(now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale())))
    val time = n(now.format(DateTimeFormatter.ofPattern("hh:mm a", locale())))
    val done = tasks.count { it.done }

    LazyColumn(Modifier.fillMaxSize().screenBackground(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { AnnouncementBanner() }
        item {
            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(28.dp))
                ) {
                WaveHero(Modifier.matchParentSize())
                IconButton({ onOpen(Screen.Settings) }, Modifier.align(Alignment.TopStart).padding(8.dp)) {
                    Icon(Icons.Filled.Settings, t("الإعدادات", "Settings"), tint = Color.White)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                    Text("$greet${if (AppSettings.lang == "en") ", " else " يا "}$name", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(date, color = Color.White)
                    if (session.clock) Text(time, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    Ring(if (tasks.isEmpty()) 0f else done / tasks.size.toFloat(), t("المهام", "Tasks"), "${n(done)}/${n(tasks.size)}", SkyBlue)
                    Ring((steps / 10000.0).toFloat(), t("الخطوات", "Steps"), n(steps.toInt()), Color(0xFF9CC21F))
                    Ring((water / 8.0).toFloat(), t("المياه", "Water"), "${n(water.toInt())}/${n(8)}", Color(0xFF3B82F6))
                }
            }
        }
        if (today?.open == true) item { HealthAlertBanner(today.minutes) }
        if (session.on("work")) item {
            GlassCard(Modifier.fillMaxWidth(), onClick = { onOpen(Screen.Work) }, container = SkyBlue) {
                Text(t("ساعات العمل اليوم", "Work today"), color = Color.White, fontSize = 13.sp)
                Text(if (today != null) fmtDur(today.minutes) else t("لم يبدأ", "Not started"), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        today?.open == true -> t("حضور ", "In ") + fmtClock(today.firstIn)
                        today != null -> t("انتهى يوم العمل", "Done for today")
                        else -> t("اضغط لتسجيل الحضور", "Tap to check in")
                    }, color = Color.White
                )
            }
        }
        if (session.calendar) item { CalendarCard(db) }
        if (session.on("heart")) item {
            val bpm = bpms.firstOrNull()?.value?.toInt()
            GlassCard(Modifier.fillMaxWidth(), onClick = { onOpen(Screen.Heart) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Favorite, null, tint = Color(0xFFE5484D), modifier = Modifier.size(44.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t("القلب", "Heart"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (bpm != null) "${n(bpm)} ${t("نبضة/د", "bpm")}" else t("لا قراءة بعد", "No reading yet"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        val bp = bps.firstOrNull(); val sg = sugars.firstOrNull()
                        Text(t("ضغط ", "BP ") + (bp?.let { "${n(it.value.toInt())}/${n(it.value2.toInt())}" } ?: "—") +
                            t(" · سكر ", " · Sugar ") + (sg?.let { n(it.value.toInt()) } ?: "—"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (bpm != null) Pill(HealthEvaluator.heartRate(bpm), Color(0xFF3F9B2F))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(Modifier.weight(1f), onClick = { onOpen(Screen.Notes) }) {
                    Text(t("الملاحظات", "Notes"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(n(notes.size), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                GlassCard(Modifier.weight(1f), onClick = { onOpen(Screen.Tasks) }) {
                    Text(t("مهام متبقية", "Open tasks"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(n(tasks.size - done), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Copyright() }
    }
}

@Composable
fun CalendarCard(db: AppDatabase) {
    var off by remember { mutableStateOf(0) }
    val ym = YearMonth.now().plusMonths(off.toLong())
    val ss by db.work().observeRange(monthStartMs(ym), monthEndMs(ym)).collectAsState(emptyList())
    val marks = ss.map { dateOf(it.startAt).dayOfMonth }.toSet()
    val first = (ym.atDay(1).dayOfWeek.value + 1) % 7            // الأسبوع يبدأ بالسبت
    val cells = List(first) { 0 } + (1..ym.lengthOfMonth()).toList()
    val names = if (AppSettings.lang == "en") listOf("Sa", "Su", "Mo", "Tu", "We", "Th", "Fr") else listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton({ off-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "prev") }
            Text(monthLabel(ym), fontWeight = FontWeight.Bold)
            IconButton({ off++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "next") }
        }
        Row(Modifier.fillMaxWidth()) { names.forEach { Text(it, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                (week + List(7 - week.size) { 0 }).forEach { d ->
                    val isToday = off == 0 && d == LocalDate.now().dayOfMonth
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape)
                        .background(if (isToday) Lime else Color.Transparent), contentAlignment = Alignment.Center) {
                        if (d != 0) Text(n(d), fontSize = 13.sp, color = if (isToday) Color.Black else MaterialTheme.colorScheme.onSurface)
                        if (d in marks) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).size(4.dp).clip(CircleShape).background(SkyBlue))
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveHero(modifier: Modifier) {
    val inf = rememberInfiniteTransition(label = "wave")
    val ph by inf.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "ph")
    Canvas(modifier) {
        drawRect(Brush.linearGradient(listOf(SkyBlue, SkyBlueDark)))
        drawCircle(Lime, radius = 26.dp.toPx(), center = Offset(size.width * .18f, size.height * .3f + sin(ph) * 8f))
        fun wave(base: Float, amp: Float, phase: Float, alpha: Float) {
            val p = Path()
            val y0 = size.height * base
            p.moveTo(0f, y0)
            var x = 0f
            while (x <= size.width) { p.lineTo(x, y0 + sin(x / size.width * 2f * PI.toFloat() * 1.5f + phase) * size.height * amp); x += 8f }
            p.lineTo(size.width, size.height); p.lineTo(0f, size.height); p.close()
            drawPath(p, Color.White.copy(alpha = alpha))
        }
        wave(.62f, .06f, ph, .30f)
        wave(.76f, .05f, -ph * 1.3f, .22f)
    }
}
