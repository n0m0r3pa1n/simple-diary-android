package com.nmp90.mysimplediary.testing

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.nmp90.mysimplediary.ui.DiaryLook
import com.nmp90.mysimplediary.ui.Palette
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every screen is pictured in these views. The first three match the pages of the design. */
val Views = listOf(
    View("sage"), View("rose", DiaryLook(Palette.Rose)), View("dark", DiaryLook(dark = true)), View("dark-rose", DiaryLook(Palette.Rose, true)),
    View("bulgarian", language = "bg"), View("large", letters = 2f), View("bulgarian-large", language = "bg", letters = 2f))

/** Base of the tests that keep pictures in src/test/pictures. `recordRoborazziDebug` writes them, `verifyRoborazziDebug` compares. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-440dpi")
abstract class PictureTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    protected fun picture(name: String, views: List<View> = Views, accessible: Boolean = true, content: @Composable () -> Unit) {
        var view by mutableStateOf(views.first())
        compose.setContent { key(view) { Dressed(view) { Box { content() } } } }
        for (v in views) {
            view = v; compose.waitForIdle()
            if (accessible) compose.checkAccessible()
            compose.onRoot().captureRoboImage("src/test/pictures/$name.${v.name}.png", RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = .4), compareOptions = RoborazziOptions.CompareOptions(changeThreshold = .002f)))
        }
    }
}
