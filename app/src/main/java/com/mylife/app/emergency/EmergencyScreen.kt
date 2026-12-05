package com.mylife.app.emergency

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mylife.app.ui.theme.screenBackground

/** معلومات الطوارئ تُحفظ محلياً بدون تشفير عشان تُعرض قبل فتح القفل: اكتب فقط ما تقبل أن يراه أي شخص. */
@Composable
fun EmergencyScreen(editable: Boolean, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val p = remember { ctx.getSharedPreferences("mylife_emergency", Context.MODE_PRIVATE) }
    var blood by remember { mutableStateOf(p.getString("blood", "") ?: "") }
    var notes by remember { mutableStateOf(p.getString("notes", "") ?: "") }
    var cName by remember { mutableStateOf(p.getString("cname", "") ?: "") }
    var cPhone by remember { mutableStateOf(p.getString("cphone", "") ?: "") }
    Column(Modifier.fillMaxSize().screenBackground().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("معلومات الطوارئ", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(blood, { blood = it }, label = { Text("فصيلة الدم") }, readOnly = !editable, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(notes, { notes = it }, label = { Text("أمراض / حساسية") }, readOnly = !editable, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(cName, { cName = it }, label = { Text("اسم جهة الاتصال") }, readOnly = !editable, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(cPhone, { cPhone = it }, label = { Text("رقم جهة الاتصال") }, readOnly = !editable, modifier = Modifier.fillMaxWidth())
        if (editable) Button({
            p.edit().putString("blood", blood).putString("notes", notes).putString("cname", cName).putString("cphone", cPhone).apply()
        }, Modifier.fillMaxWidth()) { Text("حفظ") }
        if (cPhone.isNotBlank()) Button({
            ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + cPhone.filter { it.isDigit() || it == '+' })))
        }, Modifier.fillMaxWidth()) { Text("اتصال بجهة الطوارئ") }
        TextButton(onBack) { Text("رجوع") }
    }
}
