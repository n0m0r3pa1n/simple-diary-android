package com.nmp90.mysimplediary.e2e

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.FrameLayout

/** A home screen with one widget of the diary on it. A real one would have to be dragged to, and each phone's is different. */
class HomeScreen : Activity() {
    private val host by lazy { AppWidgetHost(applicationContext, 7) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); val manager = AppWidgetManager.getInstance(this); val id = host.allocateAppWidgetId(); val d = resources.displayMetrics.density
        check(manager.bindAppWidgetIdIfAllowed(id, ComponentName(APP, "com.nmp90.mysimplediary.widget.impl.ui.FacesReceiver"))) { "the phone does not let the test place a widget" }
        val size = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 340); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 340); putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140); putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 140) }; manager.updateAppWidgetOptions(id, size)
        setContentView(FrameLayout(this).apply { setPadding(0, (200 * d).toInt(), 0, 0); addView(host.createView(applicationContext, id, manager.getAppWidgetInfo(id)), FrameLayout.LayoutParams((340 * d).toInt(), (140 * d).toInt())) })
    }
    override fun onStart() { super.onStart(); host.startListening() }
    override fun onStop() { host.stopListening(); super.onStop() }
    override fun onDestroy() { host.deleteHost(); super.onDestroy() }
}
