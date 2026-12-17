package com.nmp90.mysimplediary.app

import android.app.Application
import android.util.Log
import com.nmp90.mysimplediary.base.GraphOwner
import com.nmp90.mysimplediary.base.StartTask
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.richtext.OwnFonts
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

open class DiaryApplication : Application(), GraphOwner {
    /** Receivers, workers and the widget take what they need from here, because Android makes them and not we. */
    override val graph: AppGraph by lazy { createGraphFactory<AppGraph.Factory>().create(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        OwnFonts.keepIn(File(filesDir, "fonts"))
        scope.launch { graph.opening.open() }
        // When the first try fails, this waits until the person has tried again and succeeded.
        scope.launch { graph.opening.state.first { it == DiaryOpening.State.Ready }; for (t in graph.startTasks) launch { surely(t) } }
    }

    /** A task that fails must not close the diary. It starts again the next time the app does. */
    private suspend fun surely(task: StartTask) = try { task.run() } catch (e: CancellationException) { throw e } catch (e: Exception) { Log.e("Diary", "${task::class.simpleName} failed", e); Unit }
}
