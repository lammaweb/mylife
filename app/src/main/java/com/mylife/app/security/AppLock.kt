package com.mylife.app.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object AppLock {
    private fun prefs(c: Context) = c.getSharedPreferences("mylife_prefs", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("lock", false)
    fun setEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean("lock", v).apply()
    private const val AUTH = BIOMETRIC_STRONG or DEVICE_CREDENTIAL

    fun available(c: Context) = BiometricManager.from(c).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS

    fun prompt(a: FragmentActivity, onOk: () -> Unit) {
        if (!available(a)) { onOk(); return }   // الجهاز بلا قفل شاشة
        val p = BiometricPrompt(a, ContextCompat.getMainExecutor(a), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOk()
        })
        p.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("فتح MyLife").setAllowedAuthenticators(AUTH).build())
    }
}
