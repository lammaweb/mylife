package com.mylife.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Note::class, TaskItem::class, FinanceTransaction::class,
        WorkSession::class, HealthRecord::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notes(): NoteDao
    abstract fun tasks(): TaskDao
    abstract fun transactions(): TransactionDao
    abstract fun work(): WorkDao
    abstract fun health(): HealthDao

    companion object {
        @Volatile private var inst: AppDatabase? = null
        fun get(ctx: Context): AppDatabase = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "mylife.db")
                .fallbackToDestructiveMigration().build().also { inst = it }
        }
    }
}
