package app.portaria.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.portaria.PortariaApp

class SyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? PortariaApp ?: return Result.failure()
        return try {
            val state = app.container.repository.syncNow()
            if (state.lastError == null) Result.success() else Result.retry()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
