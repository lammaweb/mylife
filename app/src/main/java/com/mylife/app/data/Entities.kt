package com.mylife.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val category: String = "عام",
    val pinned: Boolean = false,
    val attachmentUri: String? = null,
    val isVoice: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val details: String = "",
    val dueAt: Long? = null,
    val priority: Int = 1,              // 0 منخفضة, 1 عادية, 2 عالية
    val repeat: String = "NONE",        // NONE, DAILY, WEEKLY, MONTHLY
    val remindBeforeMin: Int = 10,
    val done: Boolean = false
)

@Entity(tableName = "transactions")
data class FinanceTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val type: String,                   // INCOME, EXPENSE, DEBT, SAVING
    val category: String = "عام",
    val note: String = "",
    val receiptUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "work_sessions")
data class WorkSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startAt: Long,
    val endAt: Long? = null,
    val lateMinutes: Int = 0
)

@Entity(tableName = "health_records")
data class HealthRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,                   // BPM, BP, SUGAR, STEPS, WATER, WEIGHT, SLEEP
    val value: Double,                  // BP: الانقباضي
    val value2: Double = 0.0,           // BP: الانبساطي
    val tag: String = "",               // SUGAR: f صايم / p بعد الأكل

    val createdAt: Long = System.currentTimeMillis()
)
