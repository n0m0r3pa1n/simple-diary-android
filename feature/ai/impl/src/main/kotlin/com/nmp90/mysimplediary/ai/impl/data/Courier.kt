package com.nmp90.mysimplediary.ai.impl.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.base.GraphOwner
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import java.util.concurrent.TimeUnit

/** Brings a model when there is a network that nobody pays for by the megabyte. */
interface Courier { fun send(helper: Helper); fun recall(helper: Helper) }

@Inject @ContributesBinding(AppScope::class)
class WorkCourier(private val context: Context) : Courier {
    override fun send(helper: Helper) {
        val work = OneTimeWorkRequestBuilder<FetchWorker>().setInputData(workDataOf(WHAT to helper.name)).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresStorageNotLow(true).build()).setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork(name(helper), ExistingWorkPolicy.REPLACE, work)
    }
    override fun recall(helper: Helper) { WorkManager.getInstance(context).cancelUniqueWork(name(helper)) }
    internal companion object { const val WHAT = "helper"; fun name(h: Helper) = "ai.${h.name}" }
}

/** What the worker takes from the app. */
@ContributesTo(AppScope::class) interface FetchPart { val storedHelpers: StoredHelpers }

/** Android may stop it after ten minutes or when the Wi-Fi is gone, and starts it again by itself. What has come stays. */
class FetchWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result { val helper = Helper.entries.firstOrNull { it.name == inputData.getString(WorkCourier.WHAT) } ?: return Result.failure(); return if (((applicationContext as GraphOwner).graph as FetchPart).storedHelpers.fetch(helper)) Result.success() else Result.retry() }
}
