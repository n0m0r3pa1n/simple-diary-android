package com.nmp90.mysimplediary.backup.impl.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.backup.impl.FakeBackup
import com.nmp90.mysimplediary.backup.impl.domain.Backup
import com.nmp90.mysimplediary.base.GraphOwner
import com.nmp90.mysimplediary.base.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val fake = FakeBackup(on = true)
class AppWithBackup : Application(), GraphOwner { override val graph: Any = object : BackupPart { override val backup: Backup = fake } }

@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = AppWithBackup::class)
class DailyBackupTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    @Test fun `once a day, on the network that the person allows, and never twice`() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app); val s = WorkSchedule(app); fun work() = WorkManager.getInstance(app).getWorkInfosForUniqueWork(WorkSchedule.NAME).get()
        s.daily(true); s.daily(true); work().single().run { assertThat(constraints.requiredNetworkType).isEqualTo(NetworkType.UNMETERED); assertThat(periodicityInfo!!.repeatIntervalMillis).isEqualTo(86_400_000) }; s.daily(false); assertThat(work().single().constraints.requiredNetworkType).isEqualTo(NetworkType.CONNECTED); s.stop(); assertThat(work().single().state).isEqualTo(WorkInfo.State.CANCELLED)
    }
    @Test fun `only a lost connection is tried again soon`() = runBlocking<Unit> { for ((why, result) in mapOf(null to Result.success(), Outcome.Reason.NoConnection to Result.retry(), Outcome.Reason.NotAllowed to Result.success())) { fake.trouble = why; assertThat(TestListenableWorkerBuilder<BackupWorker>(app).build().doWork()).isEqualTo(result) } }
}
