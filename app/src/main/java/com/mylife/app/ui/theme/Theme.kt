package com.mylife.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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

data class Palette(
    val id: Int, val nameAr: String, val nameEn: String,
    val primary: Color, val primaryDark: Color, val accent: Color, val ink: Color,
    val bgLight: Color, val tintLight: Color, val bgDark: Color, val tintDark: Color
)

val Palettes = listOf(
    Palette(0, "محيطي", "Ocean", Color(0xFF0B7F8B), Color(0xFF35C4D0), Color(0xFF8DF0E0), Color(0xFF0B1F2E), Color(0xFFF2F7F8), Color(0xFFDDEFF0), Color(0xFF0A1620), Color(0xFF10252F)),
    Palette(1, "بنفسجي", "Violet", Color(0xFF7C4DFF), Color(0xFFA98BFF), Color(0xFFD9C8FF), Color(0xFF1B1033), Color(0xFFF6F3FF), Color(0xFFE8E0FA), Color(0xFF120D1F), Color(0xFF1D1533)),
    Palette(2, "زمردي", "Emerald", Color(0xFF178A56), Color(0xFF4CD08A), Color(0xFFB8F5C8), Color(0xFF0E2A1C), Color(0xFFF1F8F3), Color(0xFFDDEFE3), Color(0xFF0C1A12), Color(0xFF12261A)),
    Palette(3, "غروب", "Sunset", Color(0xFFE8681F), Color(0xFFFF8A4C), Color(0xFFD7F25A), Color(0xFF111111), Color(0xFFF4F4EF), Color(0xFFE9EBDD), Color(0xFF111210), Color(0xFF1B1D16)),
    Palette(4, "وردي", "Rose", Color(0xFFD82B5F), Color(0xFFFF6B98), Color(0xFFFFD3E0), Color(0xFF2A0F1A), Color(0xFFFFF4F7), Color(0xFFF9DFE7), Color(0xFF1C0D13), Color(0xFF2A1520))
)

private val pal: Palette get() = Palettes.getOrElse(AppSettings.palette) { Palettes[0] }
val SkyBlue: Color get() = if (AppSettings.darkNow) pal.primaryDark else pal.primary   // اللون الأساسي
val Lime: Color get() = pal.accent                                                       // لون التمييز الفاتح
val SkyBlueDark: Color get() = pal.ink                                                   // الحبر الداكن
val SkyBlueLight: Color get() = if (AppSettings.darkNow) pal.tintDark else pal.tintLight
val BtnBg: Color get() = if (AppSettings.darkNow) pal.accent else pal.ink
val BtnFg: Color get() = if (AppSettings.darkNow) pal.ink else pal.accent
val NavBg: Color get() = if (AppSettings.darkNow) pal.tintDark else pal.ink

@Composable
fun MyLifeTheme(content: @Composable () -> Unit) {
    val dark = when (AppSettings.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    SideEffect { if (AppSettings.darkNow != dark) AppSettings.darkNow = dark }
    val p = Palettes.getOrElse(AppSettings.palette) { Palettes[0] }
    val scheme = if (dark) darkColorScheme(
        primary = p.primaryDark, onPrimary = Color.Black, secondary = p.accent,
        background = p.bgDark, onBackground = Color(0xFFF2F4F5), surface = p.tintDark, onSurface = Color(0xFFF2F4F5),
        surfaceVariant = p.tintDark, onSurfaceVariant = Color(0xFF9AA6AD), error = Color(0xFFFF6B6B)
    ) else lightColorScheme(
        primary = p.primary, onPrimary = Color.White, secondary = p.ink,
        background = p.bgLight, onBackground = p.ink, surface = Color.White, onSurface = p.ink,
        surfaceVariant = p.tintLight, onSurfaceVariant = Color(0xFF6B7780), error = Color(0xFFE5484D)
    )
    MaterialTheme(colorScheme = scheme, content = content)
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
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val ps by animateFloatAsState(if (pressed) .97f else 1f, label = "press")
    val m = modifier
        .onGloballyPositioned { if (delayMs < 0) delayMs = (it.positionInRoot().y / 5f).toInt().coerceIn(0, 450) }
        .graphicsLayer { alpha = anim.value; translationY = (1f - anim.value) * 48f; val sc = (.95f + .05f * anim.value) * ps; scaleX = sc; scaleY = sc }
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val shape = RoundedCornerShape(24.dp)
    val colors = CardDefaults.cardColors(containerColor = container)
    val border = BorderStroke(1.dp, Color.White.copy(alpha = if (dark) .12f else .75f))
    if (onClick != null) Card(onClick, m, shape = shape, colors = colors, border = border, interactionSource = src) { Column(Modifier.padding(16.dp), content = content) }
    else Card(m, shape = shape, colors = colors, border = border) { Column(Modifier.padding(16.dp), content = content) }
}

fun levelColor(l: Level): Color = when (l) {
    Level.NORMAL -> Color(0xFF3F9B2F); Level.WARN -> Color(0xFFE0A020)
    Level.HIGH -> Color(0xFFE5484D); Level.URGENT -> Color(0xFFB00020)
}

@Composable
fun Pill(text: String, color: Color) {
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(color.copy(alpha = .16f)).padding(horizontal = 10.dp, vertical = 2.dp)) {
        Text(com.mylife.app.util.nd(text), color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Ring(progress: Float, label: String, value: String, color: Color, size: Dp = 80.dp) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress.coerceIn(0f, 1f), tween(1100, easing = FastOutSlowInEasing)) }
    val a = anim.value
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
