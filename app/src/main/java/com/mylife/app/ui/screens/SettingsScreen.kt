package com.mylife.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.mylife.app.AppSettings
import com.mylife.app.BuildConfig
import com.mylife.app.backup.EncryptedBackup
import com.mylife.app.data.remote.AuthRepository
import com.mylife.app.security.AppLock
import com.mylife.app.t
import com.mylife.app.ui.LocalSession
import com.mylife.app.ui.theme.*
import com.mylife.app.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onEmergency: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { AuthRepository() }
    val session = LocalSession.current
    var lock by remember { mutableStateOf(AppLock.enabled(ctx)) }
    var dialog by remember { mutableStateOf<String?>(null) }      // "export" | "import" | "ticket"
    var pw by remember { mutableStateOf("") }
    var ticket by remember { mutableStateOf("") }
    fun toast(s: String) = Toast.makeText(ctx, s, Toast.LENGTH_LONG).show()

    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val tmp = File(ctx.cacheDir, "backup.tmp")
                    EncryptedBackup.export(ctx, pw.toCharArray(), tmp)
                    ctx.contentResolver.openOutputStream(uri)?.use { o -> tmp.inputStream().use { it.copyTo(o) } }
                    tmp.delete()
                }
            }.onSuccess { toast(t("تم حفظ النسخة المشفرة", "Encrypted backup saved")) }.onFailure { toast(t("فشل النسخ الاحتياطي", "Backup failed")) }
            pw = ""
        }
    }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val tmp = File(ctx.cacheDir, "restore.in")
                    ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { i.copyTo(it) } }
                    EncryptedBackup.import(ctx, pw.toCharArray(), tmp); tmp.delete()
                }
            }.onSuccess { toast(t("تمت الاستعادة. أغلق التطبيق وافتحه من جديد.", "Restored. Please restart the app.")) }
                .onFailure { toast(t("كلمة السر خاطئة أو الملف تالف", "Wrong password or corrupt file")) }
            pw = ""
        }
    }

    LazyColumn(Modifier.fillMaxSize().screenBackground(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("الإعدادات", "Settings"), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onBack) { Text(t("رجوع", "Back")) }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(session.name.ifBlank { "—" }, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(FirebaseAuth.getInstance().currentUser?.email ?: "", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text("UID: " + (FirebaseAuth.getInstance().currentUser?.uid ?: ""), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (session.role == "admin" && BuildConfig.ADMIN_URL.isNotBlank())
                    Button({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.ADMIN_URL))) }, Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyBlueDark, contentColor = Lime)) { Text(t("فتح لوحة المسؤول", "Open admin panel")) }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(t("اللغة", "Language"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(AppSettings.lang == "ar", { AppSettings.setLang(ctx, "ar") }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("العربية") }
                    SegmentedButton(AppSettings.lang == "en", { AppSettings.setLang(ctx, "en") }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("English") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("أرقام عربية (١٢٣)", "Arabic-Indic digits"), Modifier.weight(1f))
                    Switch(AppSettings.arabicDigits, { AppSettings.setDigits(ctx, it) })
                }
                Spacer(Modifier.height(8.dp))
                Text(t("المظهر", "Appearance"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(t("تلقائي", "Auto"), t("فاتح", "Light"), t("داكن", "Dark")).forEachIndexed { i, l ->
                        SegmentedButton(AppSettings.theme == i, { AppSettings.setTheme(ctx, i) }, SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
                    }
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("قفل التطبيق (بصمة / PIN)", "App lock"), Modifier.weight(1f))
                    Switch(lock, { v ->
                        if (v && !AppLock.available(ctx)) toast(t("فعّل قفل الشاشة أو البصمة في الجهاز أولاً", "Set up a screen lock or fingerprint first"))
                        else { lock = v; AppLock.setEnabled(ctx, v) }
                    })
                }
                TextButton(onEmergency) { Text(t("معلومات الطوارئ", "Emergency info")) }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(t("النسخ الاحتياطي (مشفّر)", "Encrypted backup"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ pw = ""; dialog = "export" }, Modifier.weight(1f)) { Text(t("حفظ نسخة", "Back up")) }
                    OutlinedButton({ pw = ""; dialog = "import" }, Modifier.weight(1f)) { Text(t("استعادة", "Restore")) }
                }
                Text(t("احفظ كلمة السر؛ لا يمكن استرجاعها.", "Keep the password safe; it cannot be recovered."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(t("التحديثات", "Updates") + " · v${BuildConfig.VERSION_NAME}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                OutlinedButton({
                    scope.launch {
                        val i = UpdateChecker.latest()
                        toast(if (i != null && UpdateChecker.isNewer(i.version, BuildConfig.VERSION_NAME)) t("تحديث متاح: ${i.version}", "Update available: ${i.version}")
                              else t("أنت على آخر إصدار", "You are up to date"))
                    }
                }, Modifier.fillMaxWidth()) { Text(t("فحص التحديثات", "Check for updates")) }
                Spacer(Modifier.height(6.dp))
                OutlinedButton({ ticket = ""; dialog = "ticket" }, Modifier.fillMaxWidth()) { Text(t("تواصل مع الدعم", "Contact support")) }
            }
        }
        item { Button({ repo.logout() }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(t("تسجيل الخروج", "Log out")) } }
        item { Copyright() }
    }

    when (dialog) {
        "export", "import" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(t("كلمة سر النسخة", "Backup password")) },
            text = { OutlinedTextField(pw, { pw = it }, visualTransformation = PasswordVisualTransformation(), singleLine = true, label = { Text(t("٦ أحرف على الأقل", "At least 6 characters")) }) },
            confirmButton = {
                TextButton({
                    if (pw.length < 6) toast(t("كلمة السر قصيرة", "Password too short"))
                    else { val d = dialog; dialog = null; if (d == "export") createDoc.launch("mylife-backup.mlb") else openDoc.launch(arrayOf("*/*")) }
                }) { Text(t("متابعة", "Continue")) }
            },
            dismissButton = { TextButton({ dialog = null }) { Text(t("إلغاء", "Cancel")) } })
        "ticket" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(t("اكتب مشكلتك", "Describe your issue")) },
            text = { OutlinedTextField(ticket, { ticket = it }, minLines = 3) },
            confirmButton = {
                TextButton({
                    val m = ticket.trim()
                    if (m.isNotEmpty()) scope.launch {
                        runCatching { repo.sendTicket(session.name, m) }
                            .onSuccess { toast(t("وصلت للمسؤول", "Sent to support")) }.onFailure { toast(t("تعذر الإرسال", "Could not send")) }
                    }
                    dialog = null
                }) { Text(t("إرسال", "Send")) }
            },
            dismissButton = { TextButton({ dialog = null }) { Text(t("إلغاء", "Cancel")) } })
    }
}
