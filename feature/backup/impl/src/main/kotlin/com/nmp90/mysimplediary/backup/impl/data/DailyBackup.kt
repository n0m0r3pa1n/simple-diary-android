package com.nmp90.mysimplediary.backup.impl.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nmp90.mysimplediary.backup.impl.domain.Backup
import com.nmp90.mysimplediary.backup.impl.domain.Schedule
import com.nmp90.mysimplediary.base.GraphOwner
import com.nmp90.mysimplediary.base.Outcome
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import java.util.concurrent.TimeUnit

@Inject @ContributesBinding(AppScope::class)
class WorkSchedule(private val context: Context) : Schedule {
    override fun daily(wifiOnly: Boolean) {
        val net = Constraints.Builder().setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS).setConstraints(net).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES).build())
    }
    override fun stop() { WorkManager.getInstance(context).cancelUniqueWork(NAME) }
    internal companion object { const val NAME = "backup" }
}

/** What the worker takes from the app. */
@ContributesTo(AppScope::class) interface BackupPart { val backup: Backup }

/** Made by Android once a day. What went wrong is on the screen of the backup; only a lost connection is tried again soon. */
class BackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = ((applicationContext as GraphOwner).graph as BackupPart).backup.now().let { if (it == Outcome.Failed(Outcome.Reason.NoConnection)) Result.retry() else Result.success() }
}
