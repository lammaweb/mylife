package com.mylife.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylife.app.AppSettings
import com.mylife.app.health.Level
import com.mylife.app.t

val SkyBlue = Color(0xFFF2742F)       // برتقالي (الأساسي)
val Lime = Color(0xFFD7F25A)
val SkyBlueDark = Color(0xFF111111)
val SkyBlueLight = Color(0xFFEDEFE0)

private val Light = lightColorScheme(
    primary = SkyBlue, onPrimary = Color.White, secondary = SkyBlueDark,
    background = Color(0xFFF4F4EF), onBackground = Color(0xFF111111),
    surface = Color.White, onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFE9EBDD), onSurfaceVariant = Color(0xFF77786E), error = Color(0xFFE5484D)
)
private val Dark = darkColorScheme(
    primary = Color(0xFFFF8A4C), onPrimary = Color.Black, secondary = Lime,
    background = Color(0xFF111210), onBackground = Color(0xFFF2F3EA),
    surface = Color(0xFF1C1D19), onSurface = Color(0xFFF2F3EA),
    surfaceVariant = Color(0xFF1B1D16), onSurfaceVariant = Color(0xFF9A9C8E), error = Color(0xFFFF6B6B)
)

@Composable
fun MyLifeTheme(content: @Composable () -> Unit) {
    val dark = when (AppSettings.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

fun Modifier.screenBackground(): Modifier = composed {
    val c = MaterialTheme.colorScheme
    val dark = c.background.luminance() < .5f
    background(Brush.verticalGradient(listOf(c.background, c.surfaceVariant, c.background))).drawBehind {
        val a = Offset(size.width * .95f, size.height * .08f); val ra = size.width * .75f
        drawCircle(Brush.radialGradient(listOf(Lime.copy(alpha = if (dark) .16f else .55f), Color.Transparent), center = a, radius = ra), radius = ra, center = a)
        val b = Offset(size.width * .05f, size.height * .7f); val rb = size.width * .8f
        drawCircle(Brush.radialGradient(listOf(SkyBlue.copy(alpha = if (dark) .16f else .28f), Color.Transparent), center = b, radius = rb), radius = rb, center = b)
    }
}

/** كارت شبه زجاجي (شفاف فوق خلفية ملونة) مع حركة ظهور تلقائية متدرجة حسب مكانه على الشاشة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier, onClick: (() -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.surface.copy(alpha = .74f), content: @Composable ColumnScope.() -> Unit
) {
    val anim = remember { Animatable(0f) }
    var delayMs by remember { mutableStateOf(-1) }
    LaunchedEffect(delayMs) { if (delayMs >= 0) { delay(delayMs.toLong()); anim.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) } }
    val m = modifier
        .onGloballyPositioned { if (delayMs < 0) delayMs = (it.positionInRoot().y / 5f).toInt().coerceIn(0, 450) }
        .graphicsLayer { alpha = anim.value; translationY = (1f - anim.value) * 48f; val s = .95f + .05f * anim.value; scaleX = s; scaleY = s }
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val shape = RoundedCornerShape(24.dp)
    val colors = CardDefaults.cardColors(containerColor = container)
    val border = BorderStroke(1.dp, Color.White.copy(alpha = if (dark) .12f else .75f))
    if (onClick != null) Card(onClick, m, shape = shape, colors = colors, border = border) { Column(Modifier.padding(16.dp), content = content) }
    else Card(m, shape = shape, colors = colors, border = border) { Column(Modifier.padding(16.dp), content = content) }
}

fun levelColor(l: Level): Color = when (l) {
    Level.NORMAL -> Color(0xFF3F9B2F); Level.WARN -> Color(0xFFE0A020)
    Level.HIGH -> Color(0xFFE5484D); Level.URGENT -> Color(0xFFB00020)
}

@Composable
fun Pill(text: String, color: Color) {
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(color.copy(alpha = .16f)).padding(horizontal = 10.dp, vertical = 2.dp)) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Ring(progress: Float, label: String, value: String, color: Color, size: Dp = 80.dp) {
    val a by animateFloatAsState(progress.coerceIn(0f, 1f), tween(1000), label = "ring")
    val track = color.copy(alpha = .18f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 9.dp.toPx(); val s = Size(this.size.width - sw, this.size.height - sw); val tl = Offset(sw / 2, sw / 2)
                drawArc(track, 0f, 360f, false, tl, s, style = Stroke(sw))
                drawArc(color, -90f, 360f * a, false, tl, s, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Copyright() {
    Text(
        "© 2027 Mahmood Talaat\n" + t("حقوق النشر محفوظة", "All rights reserved"),
        Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center,
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
