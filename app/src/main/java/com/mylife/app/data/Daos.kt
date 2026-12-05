package com.mylife.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<Note>>
    @Query("SELECT * FROM notes WHERE title LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%'")
    fun search(q: String): Flow<List<Note>>
    @Upsert suspend fun upsert(note: Note)
    @Delete suspend fun delete(note: Note)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY done ASC, dueAt ASC")
    fun observeAll(): Flow<List<TaskItem>>
    @Upsert suspend fun upsert(task: TaskItem)
    @Delete suspend fun delete(task: TaskItem)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FinanceTransaction>>
    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type = :type AND createdAt >= :from")
    fun sumSince(type: String, from: Long): Flow<Double>
    @Upsert suspend fun upsert(t: FinanceTransaction)
    @Delete suspend fun delete(t: FinanceTransaction)
}

@Dao
interface WorkDao {
    @Query("SELECT * FROM work_sessions ORDER BY startAt DESC")
    fun observeAll(): Flow<List<WorkSession>>
    @Query("SELECT * FROM work_sessions WHERE startAt BETWEEN :from AND :to ORDER BY startAt")
    fun observeRange(from: Long, to: Long): Flow<List<WorkSession>>
    @Query("SELECT * FROM work_sessions WHERE endAt IS NULL ORDER BY startAt DESC LIMIT 1")
    fun observeOpen(): Flow<WorkSession?>
    @Query("DELETE FROM work_sessions WHERE startAt BETWEEN :from AND :to")
    suspend fun deleteRange(from: Long, to: Long)
    @Upsert suspend fun upsert(s: WorkSession)
    @Delete suspend fun delete(s: WorkSession)
}

@Dao
interface HealthDao {
    @Query("SELECT * FROM health_records WHERE type = :type ORDER BY createdAt DESC")
    fun observeByType(type: String): Flow<List<HealthRecord>>
    @Query("SELECT COALESCE(SUM(value),0) FROM health_records WHERE type = :type AND createdAt >= :from")
    fun sumSince(type: String, from: Long): Flow<Double>
    @Upsert suspend fun upsert(r: HealthRecord)
    @Delete suspend fun delete(r: HealthRecord)
}
