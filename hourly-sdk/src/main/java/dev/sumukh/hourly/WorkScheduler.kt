package dev.sumukh.hourly

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * WorkManager check layer.
 * Fast-loop note: a chained one-time job at the duty interval stands in for the
 * 15-minute periodic job, because WorkManager's periodic minimum does not compress.
 */
object WorkScheduler {
    private const val TAG = "hourly-checkin"

    fun ensure(ctx: Context, intervalMs: Long) {
        val store = StateStore.get(ctx)
        if (store.workScheduled) return
        val request = OneTimeWorkRequestBuilder<CheckinWorker>()
            .setInitialDelay(intervalMs, TimeUnit.MILLISECONDS)
            .addTag(TAG)
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(
            "hourly-checkin-${System.nanoTime()}",
            ExistingWorkPolicy.KEEP,
            request,
        )
        store.workScheduled = true
    }

    fun cancel(ctx: Context) {
        val store = StateStore.get(ctx)
        WorkManager.getInstance(ctx).cancelAllWorkByTag(TAG)
        store.workScheduled = false
    }

    fun reset(ctx: Context) {
        cancel(ctx)
    }
}

class CheckinWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val app = applicationContext
        StateStore.get(app).workScheduled = false
        Engine.wake(app, "work")
        return Result.success()
    }
}
