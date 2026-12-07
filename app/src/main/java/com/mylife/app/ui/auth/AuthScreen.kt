package com.mylife.app.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.mylife.app.data.remote.AuthRepository
import com.mylife.app.data.remote.Profile
import com.mylife.app.t
import com.mylife.app.ui.theme.*
import kotlinx.coroutines.launch

private fun friendly(e: Exception): String = when (e) {
    is FirebaseNetworkException -> t("مفيش اتصال بالإنترنت", "No internet connection")
    is FirebaseAuthException -> when (e.errorCode) {
        "ERROR_INVALID_EMAIL" -> t("صيغة البريد غير صحيحة", "Invalid email")
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND" -> t("البريد أو كلمة المرور غير صحيحة", "Wrong email or password")
        "ERROR_EMAIL_ALREADY_IN_USE" -> t("البريد ده مسجل قبل كده", "Email already in use")
        "ERROR_WEAK_PASSWORD" -> t("كلمة المرور ضعيفة", "Password is too weak")
        "ERROR_TOO_MANY_REQUESTS" -> t("محاولات كتير، جرّب بعد شوية", "Too many attempts, try later")
        else -> t("تعذر تسجيل الدخول", "Could not sign in")
    }
    is FirebaseFirestoreException -> t("تم إنشاء الحساب لكن تعذر حفظ البيانات. راجع قواعد Firestore.", "Account created but saving data failed. Check Firestore rules.")
    else -> e.message ?: t("حصل خطأ، حاول تاني", "Something went wrong")
}

@Composable
fun AuthScreen(repo: AuthRepository) {
    var reg by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }; var age by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf("m") }; var h by remember { mutableStateOf("") }
    var w by remember { mutableStateOf("") }; var consent by remember { mutableStateOf(false) }
    val conds = remember { mutableStateListOf<String>() }
    var busy by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().screenBackground()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(48.dp))
            PulseHero()
            Text("MyLife", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            Text(t("حياتك في مكان واحد", "Your life in one place"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                ModeSwitch(reg) { reg = it; msg = null; info = null }
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnimatedVisibility(reg) { Field(name, { name = it }, t("الاسم", "Name")) }
                    Field(email, { email = it }, t("البريد الإلكتروني", "Email"), kb = KeyboardType.Email)
                    Field(pass, { pass = it }, t("كلمة المرور (٦ أحرف على الأقل)", "Password (min 6)"), password = true)
                    AnimatedVisibility(reg) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Field(age, { age = it }, t("السن", "Age"), Modifier.weight(1f), KeyboardType.Number)
                                FilterChip(sex == "m", { sex = "m" }, { Text(t("ذكر", "Male")) })
                                FilterChip(sex == "f", { sex = "f" }, { Text(t("أنثى", "Female")) })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Field(h, { h = it }, t("الطول (سم)", "Height cm"), Modifier.weight(1f), KeyboardType.Number)
                                Field(w, { w = it }, t("الوزن (كجم)", "Weight kg"), Modifier.weight(1f), KeyboardType.Number)
                            }
                            Text(t("حالتك الصحية (اختياري)", "Health conditions (optional)"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("bp" to t("ضغط", "Blood pressure"), "sg" to t("سكر", "Diabetes"), "ht" to t("قلب", "Heart")).forEach { (k, l) ->
                                    FilterChip(k in conds, { if (k in conds) conds.remove(k) else conds.add(k) }, { Text(l) })
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(consent, { consent = it })
                                Text(t("أوافق على استخدام بياناتي الصحية لتحسين النصائح.", "I agree to use my health data to personalize advice."), fontSize = 13.sp)
                            }
                        }
                    }
                }
                msg?.let { Spacer(Modifier.height(8.dp)); Pill(it, MaterialTheme.colorScheme.error) }
                info?.let { Spacer(Modifier.height(8.dp)); Pill(it, Color(0xFF3F9B2F)) }
                Spacer(Modifier.height(12.dp))
                Button(
                    enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlueDark, contentColor = Lime),
                    onClick = {
                        msg = null; info = null
                        when {
                            !email.contains("@") || pass.length < 6 -> msg = t("راجع البريد وكلمة المرور", "Check email and password")
                            reg && name.isBlank() -> msg = t("اكتب الاسم", "Enter your name")
                            reg && !consent -> msg = t("لازم توافق على استخدام البيانات", "Consent is required")
                            else -> scope.launch {
                                busy = true
                                try {
                                    if (reg) repo.register(Profile(name.trim(), email, age.toIntOrNull(), sex, h.toIntOrNull(), w.toIntOrNull(), conds.toList()), pass)
                                    else repo.login(email, pass)
                                } catch (e: Exception) { msg = friendly(e) }
                                busy = false
                            }
                        }
                    }
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = Lime, strokeWidth = 2.dp)
                    else Text(if (reg) t("إنشاء الحساب", "Create account") else t("دخول", "Log in"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                if (!reg) TextButton({
                    if (!email.contains("@")) msg = t("اكتب بريدك أولاً", "Enter your email first")
                    else scope.launch { runCatching { repo.resetPassword(email) }; info = t("لو الحساب موجود هيوصلك رابط إعادة التعيين", "If the account exists, a reset link was sent") }
                }, Modifier.align(Alignment.CenterHorizontally)) { Text(t("نسيت كلمة المرور؟", "Forgot password?")) }
            }
            Copyright()
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth(),
                  kb: KeyboardType = KeyboardType.Text, password: Boolean = false) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, modifier, label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else kb),
        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password) { { IconButton({ show = !show }) { Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null) } } } else null
    )
}

@Composable
private fun ModeSwitch(reg: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp)) {
        listOf(false to t("تسجيل دخول", "Log in"), true to t("حساب جديد", "Sign up")).forEach { (v, l) ->
            val sel = reg == v
            val bg by animateColorAsState(if (sel) SkyBlueDark else Color.Transparent, label = "seg")
            Box(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(bg).clickable { onChange(v) }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(l, color = if (sel) Lime else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PulseHero() {
    val inf = rememberInfiniteTransition(label = "hero")
    val p by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "ripple")
    val beat by inf.animateFloat(1f, 1.14f, infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beat")
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            for (k in 0..1) { val q = (p + k * .5f) % 1f; drawCircle(SkyBlue.copy(alpha = (1f - q) * .35f), radius = r * (.45f + q * .55f), style = Stroke(3.dp.toPx())) }
            drawCircle(Lime, radius = r * .42f)
        }
        Icon(Icons.Filled.Favorite, null, tint = SkyBlueDark, modifier = Modifier.size(52.dp).scale(beat))
    }
}
