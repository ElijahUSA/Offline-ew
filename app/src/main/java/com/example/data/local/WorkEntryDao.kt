package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkEntryDao {
    @Query("SELECT * FROM work_entries ORDER BY updatedAtMillis DESC")
    fun observeAllEntries(): Flow<List<WorkEntryEntity>>

    @Query("SELECT * FROM work_entries")
    suspend fun getAllEntriesOnce(): List<WorkEntryEntity>

    @Query("SELECT * FROM work_entries WHERE referenceCode = :referenceCode LIMIT 1")
    suspend fun getByReferenceCode(referenceCode: String): WorkEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WorkEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<WorkEntryEntity>)
}
