package com.cyvora.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ScanJobEntity::class, ScamFindingEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class CyvoraDatabase : RoomDatabase() {
    abstract fun scanJobDao(): ScanJobDao
    abstract fun scamFindingDao(): ScamFindingDao
}
