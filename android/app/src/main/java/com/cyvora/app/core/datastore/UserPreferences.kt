package com.cyvora.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore by preferencesDataStore(
    name = "user_preferences",
)

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val darkTheme: Flow<Boolean> = context.userPreferencesDataStore.data
        .map { preferences -> preferences[DARK_THEME] ?: true }

    val consentRecorded: Flow<Boolean> = context.userPreferencesDataStore.data
        .map { preferences -> preferences[CONSENT_RECORDED] ?: false }

    val installedAppReviewAllowed: Flow<Boolean> = context.userPreferencesDataStore.data
        .map { preferences -> preferences[INSTALLED_APP_REVIEW_ALLOWED] ?: false }

    suspend fun isInstalledAppReviewAllowed(): Boolean =
        context.userPreferencesDataStore.data.first()[INSTALLED_APP_REVIEW_ALLOWED] ?: false

    suspend fun setDarkTheme(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[DARK_THEME] = enabled }
    }

    suspend fun setConsentRecorded(recorded: Boolean) {
        context.userPreferencesDataStore.edit { it[CONSENT_RECORDED] = recorded }
    }

    suspend fun setInstalledAppReviewAllowed(allowed: Boolean) {
        context.userPreferencesDataStore.edit {
            it[INSTALLED_APP_REVIEW_ALLOWED] = allowed
        }
    }

    private companion object {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val CONSENT_RECORDED = booleanPreferencesKey("consent_recorded")
        val INSTALLED_APP_REVIEW_ALLOWED =
            booleanPreferencesKey("installed_app_review_allowed")
    }
}
