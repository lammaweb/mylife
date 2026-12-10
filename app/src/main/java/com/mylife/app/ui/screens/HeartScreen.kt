package com.mylife.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylife.app.MyLifeApp
import com.mylife.app.data.HealthRecord
import com.mylife.app.health.Eval
import com.mylife.app.health.HealthEvaluator
import com.mylife.app.t
import com.mylife.app.ui.theme.*
import com.mylife.app.util.Sfx
import com.mylife.app.util.n
import com.mylife.app.util.nd
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeartScreen() {
    val ctx = LocalContext.current
    val db = (ctx.applicationContext as MyLifeApp).db
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val bpms by db.health().observeByType("BPM").collectAsState(emptyList())
    val bps by db.health().observeByType("BP").collectAsState(emptyList())
    val sugars by db.health().observeByType("SUGAR").collectAsState(emptyList())
    var advice by remember { mutableStateOf<Pair<String, Eval>?>(null) }
    var bpmIn by remember { mutableStateOf("") }
    var sys by remember { mutableStateOf("") }; var dia by remember { mutableStateOf("") }
    var sg by remember { mutableStateOf("") }; var fasting by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }
    val num = KeyboardOptions(keyboardType = KeyboardType.Number)
    val bpm = bpms.firstOrNull()?.value?.toInt() ?: 72

    fun show(title: String, e: Eval) { advice = title to e; scope.launch { list.animateScrollToItem(0) } }

    LazyColumn(Modifier.fillMaxSize().screenBackground(), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(t("صحة القلب", "Heart health"), fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        advice?.let { (title, e) ->
            item {
                GlassCard(Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t("نصائح المساعد - ", "Advice - ") + title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Pill(e.label, levelColor(e.level))
                    }
                    Spacer(Modifier.height(6.dp))
                    e.tips.forEach { Text("• ${nd(it)}", fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                    Text(HealthEvaluator.DISCLAIMER, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                val inf = rememberInfiniteTransition(label = "beat")
                val sc by inf.animateFloat(1f, 1.16f, infiniteRepeatable(tween((30000 / bpm).coerceIn(250, 1000), easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "s")
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Favorite, null, tint = Color(0xFFE5484D), modifier = Modifier.size(84.dp).scale(sc))
                    Text(n(bpm), fontSize = 40.sp, fontWeight = FontWeight.Bold)
                    Text(t("نبضة/دقيقة", "bpm"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Pill(HealthEvaluator.heartRate(bpm), levelColor(if (bpm in 60..100) com.mylife.app.health.Level.NORMAL else com.mylife.app.health.Level.WARN))
                }
                Trend(bpms.take(7).reversed().map { it.value.toFloat() })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(bpmIn, { bpmIn = it }, Modifier.weight(1f), label = { Text(t("النبض (من الساعة أو يدوي)", "Pulse")) }, keyboardOptions = num, singleLine = true)
                    Button({
                        val v = bpmIn.toIntOrNull()
                        if (v == null || v !in 30..220) err = t("أدخل نبضاً صحيحاً (٣٠–٢٢٠)", "Enter a valid pulse (30–220)")
                        else { err = null; scope.launch { Sfx.add(); db.health().upsert(HealthRecord(type = "BPM", value = v.toDouble())) }; bpmIn = "" }
                    }) { Text(t("حفظ", "Save")) }
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                val last = bps.firstOrNull()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("ضغط الدم", "Blood pressure"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(last?.let { "${n(it.value.toInt())}/${n(it.value2.toInt())}" } ?: "—", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                    last?.let { val e = HealthEvaluator.bloodPressure(it.value.toInt(), it.value2.toInt()); Pill(e.label, levelColor(e.level)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sys, { sys = it }, Modifier.weight(1f), label = { Text(t("الانقباضي (فوق)", "Systolic")) }, keyboardOptions = num, singleLine = true)
                    OutlinedTextField(dia, { dia = it }, Modifier.weight(1f), label = { Text(t("الانبساطي (تحت)", "Diastolic")) }, keyboardOptions = num, singleLine = true)
                }
                Button({
                    val s = sys.toIntOrNull(); val d = dia.toIntOrNull()
                    if (s == null || d == null || s !in 60..299 || d !in 30..199 || s <= d) err = t("أدخل قراءة صحيحة", "Enter valid values")
                    else { err = null; scope.launch { Sfx.add(); db.health().upsert(HealthRecord(type = "BP", value = s.toDouble(), value2 = d.toDouble())) }
                        show(t("الضغط", "BP"), HealthEvaluator.bloodPressure(s, d)); sys = ""; dia = "" }
                }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = BtnBg, contentColor = BtnFg)) { Text(t("احفظ واديني نصائح", "Save & get advice")) }
                Text(t("الطبيعي ١٢٠/٨٠ · فوق ١٣٠/٨٠ مرتفع · تحت ٩٠/٦٠ منخفض", "Normal 120/80 · above 130/80 high · below 90/60 low"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                val last = sugars.firstOrNull()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("السكر", "Blood sugar"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(last?.let { "${n(it.value.toInt())} mg/dL" } ?: "—", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                    last?.let { val e = HealthEvaluator.bloodSugar(it.value.toInt(), it.tag != "p"); Pill(e.label, levelColor(e.level)) }
                }
                OutlinedTextField(sg, { sg = it }, Modifier.fillMaxWidth(), label = { Text(t("قراءة السكر", "Reading")) }, keyboardOptions = num, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(fasting, { fasting = true }, { Text(t("صايم / قبل الأكل", "Fasting")) })
                    FilterChip(!fasting, { fasting = false }, { Text(t("بعد الأكل بساعتين", "2h after meal")) })
                }
                Button({
                    val v = sg.toIntOrNull()
                    if (v == null || v !in 20..699) err = t("أدخل قراءة صحيحة", "Enter a valid value")
                    else { err = null; scope.launch { Sfx.add(); db.health().upsert(HealthRecord(type = "SUGAR", value = v.toDouble(), tag = if (fasting) "f" else "p")) }
                        show(t("السكر", "Sugar"), HealthEvaluator.bloodSugar(v, fasting)); sg = "" }
                }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = BtnBg, contentColor = BtnFg)) { Text(t("احفظ واديني نصائح", "Save & get advice")) }
                Text(t("الطبيعي ٩٠–١٣٠ (صايم) · حتى ١٨٠ بعد الأكل · تحت ٧٠ هبوط", "Normal 90–130 fasting · up to 180 after meal · below 70 low"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { err?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(t("نشاط اليوم", "Today's activity"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ scope.launch { Sfx.add(); db.health().upsert(HealthRecord(type = "WATER", value = 1.0)) } }, Modifier.weight(1f)) { Text(t("+ كوب", "+ cup")) }
                    OutlinedButton({ scope.launch { Sfx.add(); db.health().upsert(HealthRecord(type = "STEPS", value = 500.0)) } }, Modifier.weight(1f)) { Text(t("+٥٠٠ خطوة", "+500 steps")) }
                    OutlinedButton({ scope.launch { Sfx.add(); db.health().upsert(HealthRecord(type = "STEPS", value = 2000.0)) } }, Modifier.weight(1f)) { Text(t("+٢٠٠٠", "+2000")) }
                }
                Text(t("عداد الخطوات التلقائي بيتضاف مع Health Connect.", "Automatic step counting comes with Health Connect."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Breathing() }
        item { Text(HealthEvaluator.DISCLAIMER, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { Copyright() }
    }
}

@Composable
private fun Trend(v: List<Float>) {
    if (v.size < 2) return
    val line = Color(0xFFE5484D)
    Canvas(Modifier.fillMaxWidth().height(80.dp).padding(vertical = 8.dp)) {
        val lo = 50f; val hi = 120f
        fun pt(i: Int) = Offset(size.width * i / (v.size - 1), size.height * (1 - ((v[i].coerceIn(lo, hi) - lo) / (hi - lo))))
        val path = Path().apply { moveTo(pt(0).x, pt(0).y); for (i in 1 until v.size) lineTo(pt(i).x, pt(i).y) }
        drawPath(path, line, style = Stroke(4.dp.toPx()))
        for (i in v.indices) drawCircle(line, 4.dp.toPx(), pt(i))
    }
}

@Composable
private fun Breathing() {
    var on by remember { mutableStateOf(false) }
    var inhale by remember { mutableStateOf(true) }
    LaunchedEffect(on) { while (on) { inhale = true; delay(4000); inhale = false; delay(4000) } }
    val inf = rememberInfiniteTransition(label = "br")
    val sc by inf.animateFloat(0.7f, 1.4f, infiniteRepeatable(tween(4000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    GlassCard(Modifier.fillMaxWidth()) {
        Text(t("تمرين تنفس لتهدئة النبض", "Breathing exercise"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(90.dp).scale(if (on) sc else 0.7f).clip(CircleShape).background(SkyBlue.copy(alpha = .85f)))
            Text(if (!on) t("اضغط للبدء", "Tap to start") else if (inhale) t("شهيق", "Inhale") else t("زفير", "Exhale"), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Button({ on = !on }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = BtnBg, contentColor = BtnFg)) {
            Text(if (on) t("إيقاف", "Stop") else t("ابدأ", "Start"))
        }
    }
}
