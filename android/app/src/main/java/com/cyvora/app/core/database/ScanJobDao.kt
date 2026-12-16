package com.cyvora.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(job: ScanJobEntity)

    @Query("SELECT * FROM scan_jobs ORDER BY createdAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<ScanJobEntity>>

    @Query("SELECT * FROM scan_jobs WHERE jobId = :jobId LIMIT 1")
    suspend fun find(jobId: String): ScanJobEntity?
}
