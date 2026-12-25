package com.hueknew

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.util.concurrent.TimeUnit

class HueKnewApp : Application(), Configuration.Provider {
    val store by lazy { QuestionStore(this) }

    /** WorkManager starts on first use; its automatic startup is switched off in the manifest. */
    override val workManagerConfiguration = Configuration.Builder().build()
}

/** Checks for new questions about once a week, whenever the phone is online. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as HueKnewApp).store.refresh()
        Result.success()
    } catch (e: IOException) {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
}

private const val WORK_NAME = "refresh-questions"

fun scheduleRefresh(context: Context, url: String) {
    if (url.isBlank()) return
    val request = PeriodicWorkRequestBuilder<RefreshWorker>(7, TimeUnit.DAYS)
        .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
        .build()
    WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
}

fun cancelRefresh(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
}
