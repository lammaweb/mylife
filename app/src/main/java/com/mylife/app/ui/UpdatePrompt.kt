package com.mylife.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.firestore.FirebaseFirestore
import com.mylife.app.BuildConfig
import com.mylife.app.update.UpdateChecker
import kotlinx.coroutines.tasks.await

/** يفحص آخر Release على GitHub، ويدعم "حد أدنى للإصدار" يحدده المسؤول من لوحة الإدارة. */
@Composable
fun UpdatePrompt() {
    val ctx = LocalContext.current
    var info by remember { mutableStateOf<UpdateChecker.Info?>(null) }
    var forced by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val latest = UpdateChecker.latest()
        val min = runCatching {
            FirebaseFirestore.getInstance().collection("config").document("app").get().await().getString("minVersion")
        }.getOrNull()
        info = latest?.takeIf { UpdateChecker.isNewer(it.version, BuildConfig.VERSION_NAME) }
        forced = min != null && UpdateChecker.isNewer(min, BuildConfig.VERSION_NAME)
    }
    val i = info
    if (i != null && (forced || !dismissed)) {
        AlertDialog(
            onDismissRequest = { if (!forced) dismissed = true },
            title = { Text("تحديث جديد ${i.version}") },
            text = { Text(if (forced) "هذا الإصدار لم يعد مدعوماً. حدّث للمتابعة." else i.notes.take(300).ifBlank { "إصدار جديد متاح." }) },
            confirmButton = {
                TextButton({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(i.url))) }) { Text("تنزيل") }
            },
            dismissButton = { if (!forced) TextButton({ dismissed = true }) { Text("لاحقاً") } }
        )
    }
}
