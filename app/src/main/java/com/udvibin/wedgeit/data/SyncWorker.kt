package com.udvibin.wedgeit.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.diagnostics.DiagnosticCategory
import com.udvibin.wedgeit.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? WedgeItApp ?: return Result.failure()
        return runCatching {
            app.container.diagnostics.record(DiagnosticCategory.SYSTEM, "worker_sync_start")
            app.container.syncRepository.syncAll(force = false)
            WidgetUpdater.updateAll(applicationContext)
            Result.success()
        }.getOrElse { t ->
            app.container.diagnostics.record(DiagnosticCategory.SYSTEM, "worker_sync_fail", t.message.orEmpty())
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "wedgeit_periodic_sync"

        fun schedule(context: Context, intervalMinutes: Int) {
            val wm = WorkManager.getInstance(context)
            if (intervalMinutes <= 0) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
            val req = PeriodicWorkRequestBuilder<SyncWorker>(safeMinutes, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }
    }
}
