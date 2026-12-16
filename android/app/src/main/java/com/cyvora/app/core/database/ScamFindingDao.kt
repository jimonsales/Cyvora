package com.cyvora.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ScamFindingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(finding: ScamFindingEntity)

    @Query(
        "SELECT * FROM scam_findings WHERE detectedAt >= :sinceMillis " +
            "ORDER BY detectedAt DESC LIMIT :limit",
    )
    suspend fun recentSince(sinceMillis: Long, limit: Int): List<ScamFindingEntity>

    @Query("DELETE FROM scam_findings WHERE detectedAt < :beforeMillis")
    suspend fun deleteBefore(beforeMillis: Long)
}
