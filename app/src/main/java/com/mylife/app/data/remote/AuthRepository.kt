package com.mylife.app.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.mylife.app.BuildConfig
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class Profile(
    val name: String, val email: String, val age: Int?, val sex: String,
    val heightCm: Int?, val weightKg: Int?, val conditions: List<String>
)

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    val currentUid: String? get() = auth.currentUser?.uid

    suspend fun login(email: String, pass: String) {
        val r = auth.signInWithEmailAndPassword(email.trim(), pass).await()
        val doc = db.collection("users").document(r.user!!.uid).get().await()
        if (doc.getBoolean("active") == false) {
            auth.signOut()
            throw IllegalStateException("الحساب موقوف. تواصل مع المسؤول.")
        }
    }

    suspend fun register(p: Profile, pass: String) {
        val r = auth.createUserWithEmailAndPassword(p.email.trim(), pass).await()
        db.collection("users").document(r.user!!.uid).set(
            mapOf(
                "name" to p.name, "email" to p.email.trim(), "age" to p.age, "sex" to p.sex,
                "heightCm" to p.heightCm, "weightKg" to p.weightKg, "conditions" to p.conditions,
                "role" to "user", "active" to true,
                "features" to mapOf("clock" to true, "calendar" to true),
                "consentAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun sendTicket(name: String, message: String) {
        db.collection("tickets").add(
            mapOf(
                "uid" to auth.currentUser!!.uid, "name" to name, "message" to message,
                "status" to "open", "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    /** لو حساب Auth موجود بدون مستند بيانات (فشل الحفظ وقت التسجيل) نكوّن مستنداً افتراضياً. */
    suspend fun ensureProfile() {
        val u = auth.currentUser ?: return
        val ref = db.collection("users").document(u.uid)
        if (ref.get().await().exists()) {
            // يسجّل آخر ظهور وإصدار التطبيق ليعرف المسؤول مين محتاج تحديث
            ref.update(mapOf("lastSeen" to FieldValue.serverTimestamp(), "appVersion" to BuildConfig.VERSION_NAME)).await()
            return
        }
        ref.set(mapOf(
            "name" to (u.displayName ?: u.email?.substringBefore('@') ?: ""), "email" to (u.email ?: ""),
            "role" to "user", "active" to true, "features" to mapOf("clock" to true, "calendar" to true),
            "createdAt" to FieldValue.serverTimestamp(), "lastSeen" to FieldValue.serverTimestamp(), "appVersion" to BuildConfig.VERSION_NAME
        )).await()
    }

    suspend fun resetPassword(email: String) { auth.sendPasswordResetEmail(email.trim()).await() }
    fun logout() = auth.signOut()
}
