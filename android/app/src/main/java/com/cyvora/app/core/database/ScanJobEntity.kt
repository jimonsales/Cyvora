package com.cyvora.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_jobs")
data class ScanJobEntity(
    @PrimaryKey val jobId: String,
    val scanType: String,
    val status: String,
    val scanId: String?,
    val createdAt: String?,
    val errorCode: String?,
)
