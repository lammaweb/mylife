package com.mylife.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.google.firebase.auth.FirebaseAuth
import com.mylife.app.data.remote.AuthRepository
import com.mylife.app.data.remote.Session
import com.mylife.app.data.remote.SessionRepository
import com.mylife.app.emergency.EmergencyScreen
import com.mylife.app.security.AppLock
import com.mylife.app.ui.auth.AuthScreen
import com.mylife.app.ui.nav.MyLifeRoot
import com.mylife.app.ui.theme.screenBackground

val LocalSession = compositionLocalOf { Session() }

/** القفل -> تسجيل الدخول -> حالة الحساب -> التطبيق */
@Composable
fun AppGate(activity: FragmentActivity) {
    val repo = remember { AuthRepository() }
    var uid by remember { mutableStateOf(repo.currentUid) }
    DisposableEffect(Unit) {
        val l = FirebaseAuth.AuthStateListener { uid = it.currentUser?.uid }
        FirebaseAuth.getInstance().addAuthStateListener(l)
        onDispose { FirebaseAuth.getInstance().removeAuthStateListener(l) }
    }
    var unlocked by remember { mutableStateOf(!AppLock.enabled(activity)) }
    if (!unlocked) { LockScreen(activity) { unlocked = true }; return }
    val id = uid
    if (id == null) { AuthScreen(repo); return }
    LaunchedEffect(id) { runCatching { repo.ensureProfile() } }
    val session by remember(id) { SessionRepository.observe(id) }.collectAsState(initial = Session())
    if (!session.active) {
        Column(Modifier.fillMaxSize().screenBackground().padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("الحساب موقوف", style = MaterialTheme.typography.headlineSmall)
            Text("تواصل مع المسؤول لتفعيل حسابك.")
            Spacer(Modifier.height(16.dp))
            Button({ repo.logout() }) { Text("تسجيل الخروج") }
        }
        return
    }
    CompositionLocalProvider(LocalSession provides session) {
        UpdatePrompt()
        MyLifeRoot()
    }
}

@Composable
fun LockScreen(activity: FragmentActivity, onUnlock: () -> Unit) {
    var emergency by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { AppLock.prompt(activity, onUnlock) }
    if (emergency) { EmergencyScreen(editable = false) { emergency = false }; return }
    Column(Modifier.fillMaxSize().screenBackground().padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("MyLife مقفول", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Button({ AppLock.prompt(activity, onUnlock) }) { Text("فتح بالبصمة / PIN") }
        TextButton({ emergency = true }) { Text("معلومات الطوارئ") }
    }
}
