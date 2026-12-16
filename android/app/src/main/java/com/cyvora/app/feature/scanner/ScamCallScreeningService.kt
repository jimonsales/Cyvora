package com.cyvora.app.feature.scanner

import android.Manifest
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.cyvora.app.core.database.ScamFindingDao
import com.cyvora.app.core.database.ScamFindingEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.util.UUID

@AndroidEntryPoint
class ScamCallScreeningService : CallScreeningService() {
    @Inject lateinit var findingDao: ScamFindingDao

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        respondToCall(
            callDetails,
            CallResponse.Builder()
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build(),
        )

        val number = callDetails.handle?.takeIf { it.scheme == "tel" }?.schemeSpecificPart
        val hasContactPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
        serviceScope.launch {
            val category: String
            val severity: String
            val summary: String
            if (number.isNullOrBlank()) {
                category = "Hidden caller ID"
                severity = "WARNING"
                summary = "Caller ID was withheld; Cyvora cannot verify this caller."
            } else {
                if (!hasContactPermission || isKnownContact(number)) return@launch
                category = "Unverified caller"
                severity = "INFO"
                summary = "This incoming number is not saved in Contacts. That alone does not mean it is a scam."
            }
            findingDao.save(
                ScamFindingEntity(
                    id = UUID.randomUUID().toString(),
                    source = "Phone",
                    category = category,
                    severity = severity,
                    summary = summary,
                    detectedAt = System.currentTimeMillis(),
                ),
            )
            findingDao.deleteBefore(System.currentTimeMillis() - FINDING_RETENTION_MILLIS)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun isKnownContact(number: String): Boolean {
        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number),
        )
        return contentResolver.query(
            lookupUri,
            arrayOf(ContactsContract.PhoneLookup._ID),
            null,
            null,
            null,
        )?.use { cursor -> cursor.moveToFirst() } == true
    }

    private companion object {
        const val FINDING_RETENTION_MILLIS = 30 * 24 * 60 * 60 * 1000L
    }
}
