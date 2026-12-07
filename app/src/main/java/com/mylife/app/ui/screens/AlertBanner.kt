package com.mylife.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylife.app.notify.WorkAlerts
import com.mylife.app.ui.theme.GlassCard

/** شريط تنبيه صحي يظهر وأنت في وردية مفتوحة وعدّيت حد التحذير أو الحد الشديد. */
@Composable
fun HealthAlertBanner(minutes: Int) {
    val lv = WorkAlerts.level(minutes)
    if (lv == 0) return
    val color = if (lv == 1) Color(0xFFE0A020) else Color(0xFFE5484D)
    val inf = rememberInfiniteTransition(label = "alert")
    val pulse by inf.animateFloat(if (lv >= 2) .45f else .85f, 1f, infiniteRepeatable(tween(if (lv >= 3) 500 else 900), RepeatMode.Reverse), label = "p")
    GlassCard(Modifier.fillMaxWidth(), container = color.copy(alpha = .16f)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Warning, null, tint = color, modifier = Modifier.size(28.dp).alpha(pulse))
            Column {
                Text(WorkAlerts.title(lv), color = color, fontWeight = FontWeight.Bold)
                Text(WorkAlerts.text(lv), fontSize = 13.sp)
            }
        }
    }
}
