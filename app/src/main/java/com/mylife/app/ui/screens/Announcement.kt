package com.mylife.app.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mylife.app.t
import com.mylife.app.ui.theme.GlassCard

/** إعلان من المسؤول يظهر أعلى الرئيسية حتى يضغط المستخدم "حسناً". */
@Composable
fun AnnouncementBanner() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("mylife_prefs", Context.MODE_PRIVATE) }
    var ann by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var seen by remember { mutableStateOf(prefs.getString("ann_seen", "") ?: "") }
    DisposableEffect(Unit) {
        val reg = FirebaseFirestore.getInstance().collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(5)
            .addSnapshotListener { s, _ ->
                val d = s?.documents?.firstOrNull { it.getBoolean("active") == true }
                ann = d?.let { Triple(it.id, it.getString("title") ?: "", it.getString("body") ?: "") }
            }
        onDispose { reg.remove() }
    }
    val a = ann
    if (a != null && a.first != seen) {
        GlassCard(Modifier.fillMaxWidth(), container = MaterialTheme.colorScheme.primary.copy(alpha = .14f)) {
            Text(a.second, fontWeight = FontWeight.Bold)
            Text(a.third, fontSize = 14.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton({ prefs.edit().putString("ann_seen", a.first).apply(); seen = a.first }) { Text(t("حسناً", "OK")) }
            }
        }
    }
}
