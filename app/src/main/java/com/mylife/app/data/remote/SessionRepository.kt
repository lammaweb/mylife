package com.mylife.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** حالة الحساب كما يحددها المسؤول: تفعيل/إيقاف + أقسام مسموحة (clock, calendar, notes, tasks, work, finance, heart). */
data class Session(
    val name: String = "", val active: Boolean = true, val role: String = "user",
    val flags: Map<String, Boolean> = emptyMap()
) {
    fun on(key: String): Boolean = flags[key] != false
    val clock: Boolean get() = on("clock")
    val calendar: Boolean get() = on("calendar")
}

object SessionRepository {
    fun observe(uid: String): Flow<Session> = callbackFlow {
        val reg = FirebaseFirestore.getInstance().collection("users").document(uid)
            .addSnapshotListener { s, _ ->
                val f = (s?.get("features") as? Map<*, *>)?.entries
                    ?.mapNotNull { (k, v) -> (k as? String)?.let { it to (v != false) } }?.toMap() ?: emptyMap()
                trySend(Session(s?.getString("name") ?: "", s?.getBoolean("active") != false, s?.getString("role") ?: "user", f))
            }
        awaitClose { reg.remove() }
    }
}
