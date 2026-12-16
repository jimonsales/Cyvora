package com.cyvora.app.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scam_findings",
    indices = [Index("detectedAt")],
)
data class ScamFindingEntity(
    @PrimaryKey val id: String,
    val source: String,
    val category: String,
    val severity: String,
    val summary: String,
    val detectedAt: Long,
)
