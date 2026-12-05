package com.mylife.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mylife.app.data.remote.AuthRepository
import com.mylife.app.data.remote.Profile
import com.mylife.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(repo: AuthRepository) {
    var reg by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }; var age by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf("m") }; var h by remember { mutableStateOf("") }
    var w by remember { mutableStateOf("") }; var consent by remember { mutableStateOf(false) }
    val conds = remember { mutableStateListOf<String>() }
    var busy by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun num(v: String) = KeyboardOptions(keyboardType = KeyboardType.Number)

    Column(Modifier.fillMaxSize().screenBackground().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("MyLife", style = MaterialTheme.typography.headlineMedium)
        Text("حياتك في مكان واحد")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(!reg, { reg = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("تسجيل دخول") }
            SegmentedButton(reg, { reg = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("حساب جديد") }
        }
        if (reg) OutlinedTextField(name, { name = it }, label = { Text("الاسم") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(pass, { pass = it }, label = { Text("كلمة المرور (٦ أحرف على الأقل)") },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        if (reg) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(age, { age = it }, label = { Text("السن") }, modifier = Modifier.weight(1f), keyboardOptions = num(age))
                FilterChip(sex == "m", { sex = "m" }, { Text("ذكر") }); FilterChip(sex == "f", { sex = "f" }, { Text("أنثى") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(h, { h = it }, label = { Text("الطول (سم)") }, modifier = Modifier.weight(1f), keyboardOptions = num(h))
                OutlinedTextField(w, { w = it }, label = { Text("الوزن (كجم)") }, modifier = Modifier.weight(1f), keyboardOptions = num(w))
            }
            Text("حالتك الصحية (اختياري)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("bp" to "ضغط", "sg" to "سكر", "ht" to "قلب").forEach { (k, l) ->
                    FilterChip(k in conds, { if (k in conds) conds.remove(k) else conds.add(k) }, { Text(l) })
                }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(consent, { consent = it })
                Text("أوافق على استخدام بياناتي الصحية لتحسين النصائح.")
            }
        }
        msg?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            enabled = !busy, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SkyBlueDark, contentColor = Lime),
            onClick = {
                msg = null
                when {
                    !email.contains("@") || pass.length < 6 -> msg = "راجع البريد وكلمة المرور"
                    reg && name.isBlank() -> msg = "اكتب الاسم"
                    reg && !consent -> msg = "لازم توافق على استخدام البيانات"
                    else -> scope.launch {
                        busy = true
                        try {
                            if (reg) repo.register(Profile(name.trim(), email, age.toIntOrNull(), sex,
                                h.toIntOrNull(), w.toIntOrNull(), conds.toList()), pass)
                            else repo.login(email, pass)
                        } catch (e: Exception) { msg = e.message ?: "حصل خطأ، حاول تاني" }
                        busy = false
                    }
                }
            }
        ) { Text(if (reg) "إنشاء الحساب" else "دخول") }
        if (!reg) TextButton({
            if (!email.contains("@")) msg = "اكتب بريدك أولاً"
            else scope.launch { runCatching { repo.resetPassword(email) }; msg = "لو الحساب موجود هيوصلك رابط إعادة التعيين" }
        }) { Text("نسيت كلمة المرور؟") }
    }
}
