package xyz.physis.mobile.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import xyz.physis.mobile.data.api.PhysisClient
import xyz.physis.mobile.data.local.AppDatabase

class SyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.observationDao()
        val client = PhysisClient(applicationContext)
        val pending = dao.getAll().filter { !it.synced }
        var ok = true
        for (obs in pending) {
            client.observeRemote(obs.content, obs.kind).onSuccess { resp ->
                resp.id?.let { dao.markSynced(obs.id, it) }
            }.onFailure { ok = false }
        }
        return if (ok) Result.success() else Result.retry()
    }
}
