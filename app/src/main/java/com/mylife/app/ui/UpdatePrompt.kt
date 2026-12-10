package com.mylife.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.mylife.app.BuildConfig
import com.mylife.app.t
import com.mylife.app.update.ApkInstaller
import com.mylife.app.update.UpdateChecker
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** يفحص آخر Release على GitHub، وينزّل التحديث ويفتح المثبّت. المسؤول يقدر يفرض حداً أدنى للإصدار. */
@Composable
fun UpdatePrompt() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<UpdateChecker.Info?>(null) }
    var forced by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(-1) }
    var msg by remember { mutableStateOf<String?>(null) }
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
            onDismissRequest = { if (!forced && progress < 0) dismissed = true },
            title = { Text(t("تحديث جديد ", "New update ") + i.version) },
            text = {
                Column {
                    Text(if (forced) t("هذا الإصدار لم يعد مدعوماً. حدّث للمتابعة.", "This version is no longer supported. Please update.")
                         else i.notes.take(300).ifBlank { t("إصدار جديد فيه تحسينات وإصلاحات.", "A new version with improvements is available.") })
                    if (progress in 0..100) { Spacer(Modifier.height(12.dp)); LinearProgressIndicator(progress = { progress / 100f }, Modifier.fillMaxWidth()); Text("$progress%") }
                    msg?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = progress < 0, onClick = {
                    if (!i.url.endsWith(".apk")) { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(i.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return@TextButton }
                    if (!ApkInstaller.canInstall(ctx)) {
                        msg = t("اسمح للتطبيق بتثبيت التحديثات من الشاشة اللي هتفتح، وارجع واضغط تحديث تاني.", "Allow installs on the next screen, then come back and tap Update again.")
                        ApkInstaller.openUnknownSourcesSettings(ctx)
                    } else scope.launch {
                        msg = null; progress = 0
                        try { val f = ApkInstaller.download(ctx, i.url) { progress = it }; ApkInstaller.install(ctx, f) }
                        catch (e: Exception) { msg = t("تعذر تنزيل التحديث، جرّب تاني.", "Download failed, try again.") }
                        progress = -1
                    }
                }) { Text(t("تحديث الآن", "Update now")) }
            },
            dismissButton = { if (!forced && progress < 0) TextButton({ dismissed = true }) { Text(t("لاحقاً", "Later")) } }
        )
    }
}
