package com.mylife.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** حالة الحساب كما يحددها المسؤول (تفعيل/إيقاف + مميزات الساعة والتقويم). */
data class Session(
    val name: String = "", val active: Boolean = true,
    val clock: Boolean = true, val calendar: Boolean = true, val role: String = "user"
)

object SessionRepository {
    fun observe(uid: String): Flow<Session> = callbackFlow {
        val reg = FirebaseFirestore.getInstance().collection("users").document(uid)
            .addSnapshotListener { s, _ ->
                val f = s?.get("features") as? Map<*, *>
                trySend(
                    Session(
                        name = s?.getString("name") ?: "", role = s?.getString("role") ?: "user",
                        active = s?.getBoolean("active") != false,
                        clock = f?.get("clock") != false,
                        calendar = f?.get("calendar") != false
                    )
                )
            }
        awaitClose { reg.remove() }
    }
}
