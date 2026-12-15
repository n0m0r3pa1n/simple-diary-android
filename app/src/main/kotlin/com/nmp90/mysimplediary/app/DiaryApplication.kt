package com.nmp90.mysimplediary.app

import android.app.Application
import dev.zacsweers.metro.createGraphFactory

class DiaryApplication : Application() {
    /** Receivers, workers and the widget take what they need from here, because Android makes them and not we. */
    val graph: AppGraph by lazy { createGraphFactory<AppGraph.Factory>().create(this) }
}
