package com.cyvora.app.feature.scanner

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cyvora.app.data.repository.CyvoraRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ScanPollingWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted parameters: WorkerParameters,
    private val repository: CyvoraRepository,
) : CoroutineWorker(appContext, parameters) {
    override suspend fun doWork(): Result {
        val jobId = inputData.getString(JOB_ID) ?: return Result.failure()
        return try {
            val job = repository.refreshScanJob(jobId)
            when (job.status.lowercase()) {
                "queued", "pending", "running", "processing" ->
                    if (runAttemptCount >= MAX_RETRIES) {
                        repository.markScanPollUnavailable(jobId)
                        Result.failure()
                    } else {
                        Result.retry()
                    }
                "completed", "failed", "cancelled" -> Result.success()
                else -> {
                    repository.markScanPollUnavailable(jobId)
                    Result.failure()
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount >= MAX_RETRIES) {
                repository.markScanPollUnavailable(jobId)
                Result.failure()
            } else {
                Result.retry()
            }
        }
    }

    companion object {
        const val JOB_ID = "scan_job_id"
        private const val MAX_RETRIES = 60
    }
}
