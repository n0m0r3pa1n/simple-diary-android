package com.nmp90.mysimplediary.widget.impl.ui

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.material3.ColorProviders
import androidx.navigation3.runtime.NavKey
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.navigation.FrontDoor
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.ui.Palette
import com.nmp90.mysimplediary.ui.colorsFor
import com.nmp90.mysimplediary.widget.impl.domain.Asked
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** The widget as the phone's home screen gets it. */
class FacesPictureTest : PictureTest() {
    private val feeling = Tracker("feeling", Words.Plain("Feeling"), Words.Plain("How are you feeling?"), "cat"); private val door = object : FrontDoor { override fun intent(key: NavKey?) = Intent(compose.activity, compose.activity.javaClass) }
    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private fun shown(name: String, size: DpSize, asked: Asked, look: DiaryLook = DiaryLook()): List<String> {
        val views = runBlocking { GlanceRemoteViews().compose(compose.activity, size) { GlanceTheme(ColorProviders(colorsFor(look))) { Faces(asked, door) } }.remoteViews }; val said = ArrayList<String>(); val d = compose.activity.resources.displayMetrics.density
        compose.runOnUiThread { val frame = FrameLayout(compose.activity); frame.addView(views.apply(compose.activity, frame)); compose.activity.setContentView(frame, ViewGroup.LayoutParams((size.width.value * d).toInt(), (size.height.value * d).toInt())) }; compose.waitForIdle()
        fun look(v: View) { v.contentDescription?.let { said += it.toString() }; if (v is ViewGroup) for (i in 0 until v.childCount) look(v.getChildAt(i)) }; val frame = compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0); look(frame); frame.captureRoboImage("src/test/pictures/$name.png"); return said
    }
    @Test fun `five faces, each with its word`() { assertThat(shown("widget", FacesWidget.TALL, Asked(feeling, 4, Look()))).containsExactly("Tell it instead of writing", "Awful", "Bad", "Okay", "Good, chosen today", "Great").inOrder() }
    @Test fun `small and in another look`() { assertThat(shown("widget-small", FacesWidget.SMALL, Asked(feeling, null, Look()), DiaryLook(Palette.Rose, true))).hasSize(5) }
    @Test fun `with nothing to follow one can still write`() { assertThat(shown("widget-write", FacesWidget.TALL, Asked(null, null, Look()))).containsExactly("Tell it instead of writing") }
}
