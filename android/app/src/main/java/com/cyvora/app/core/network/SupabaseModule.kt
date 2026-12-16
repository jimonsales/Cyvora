package com.cyvora.app.core.network

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cyvora.app.BuildConfig
import com.cyvora.app.core.database.CyvoraDatabase
import com.cyvora.app.core.database.ScamFindingDao
import com.cyvora.app.core.database.ScanJobDao
import com.cyvora.app.core.security.EncryptedSessionManager
import com.cyvora.app.core.security.EncryptedVault
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SupabaseModule {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `scam_findings` (" +
                    "`id` TEXT NOT NULL, `source` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                    "`severity` TEXT NOT NULL, `summary` TEXT NOT NULL, `detectedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_scam_findings_detectedAt` " +
                    "ON `scam_findings` (`detectedAt`)",
            )
        }
    }

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient = HttpClient(Android) {
        expectSuccess = true
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            requestTimeoutMillis = 5_000
            socketTimeoutMillis = 5_000
        }
    }

    @Provides
    @Singleton
    fun provideEncryptedVault(@ApplicationContext context: Context) =
        EncryptedVault(context)

    @Provides
    @Singleton
    fun provideSupabaseClient(
        sessionManager: EncryptedSessionManager,
    ): SupabaseClient = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
    ) {
        install(Auth) {
            flowType = FlowType.PKCE
            scheme = "cyvora"
            host = "auth-callback"
            this.sessionManager = sessionManager
            codeVerifierCache = sessionManager
        }
        install(Functions)
        install(Postgrest)
        install(Storage)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CyvoraDatabase =
        Room.databaseBuilder(context, CyvoraDatabase::class.java, "cyvora.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideScanJobDao(database: CyvoraDatabase): ScanJobDao = database.scanJobDao()

    @Provides
    fun provideScamFindingDao(database: CyvoraDatabase): ScamFindingDao = database.scamFindingDao()
}
