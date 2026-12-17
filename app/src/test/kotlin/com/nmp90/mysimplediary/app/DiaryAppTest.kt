package com.nmp90.mysimplediary.app

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.ui.LookKey
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.journal.api.ui.JournalKey
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The whole app put together, with the real graph and every feature. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [35], qualifiers = "w390dp-h844dp-440dpi")
class DiaryAppTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<DiaryApplication>()
    private fun wait(text: String) = try { compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() } } catch (e: Throwable) { throw AssertionError("no \"$text\" in " + compose.onAllNodes(androidx.compose.ui.test.hasText("", substring = true)).fetchSemanticsNodes().map { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text) }, e) }

    @Test fun `the first time asks for a look and never again`() {
        ActivityScenario.launch(DiaryActivity::class.java).use { wait("Choose your look"); compose.checkAccessible(); compose.onNodeWithText("Continue").performClick(); wait("What happened today?"); compose.checkAccessible() }
        app.graph.stacks.restore("")
        ActivityScenario.launch(DiaryActivity::class.java).use { wait("What happened today?"); compose.onAllNodesWithText("Continue").assertCountEquals(0) }
    }

    @Test fun `settings lead to the theme, the choice shows at once and back returns`() {
        ActivityScenario.launch(DiaryActivity::class.java).use { s ->
            wait("Continue"); compose.onNodeWithText("Continue").performClick(); wait("What happened today?"); compose.onNodeWithText("Settings").performClick(); wait("Theme")
            compose.onNodeWithText("Sage, light or dark with the system", useUnmergedTree = true).assertExists()
            compose.onNodeWithText("Theme").performClick(); wait("Choose your look")
            compose.onNodeWithText("Dark").performScrollTo().performClick(); compose.onNodeWithText("Rose").performClick()
            s.onActivity { it.onBackPressedDispatcher.onBackPressed() }; wait("Rose, dark")
        }
    }

    @Test fun `the place is kept when the system closes the app`() {
        ActivityScenario.launch(DiaryActivity::class.java).use { s -> wait("Continue"); compose.onNodeWithText("Continue").performClick(); wait("What happened today?"); compose.onNodeWithText("Settings").performClick(); wait("Theme"); compose.onNodeWithText("Theme").performClick(); wait("Choose your look"); s.recreate(); wait("Choose your look"); assertThat(app.graph.stacks.current).isEqualTo(LookKey()) }
    }

    @Test fun `a notification opens its screen and back leads to the first tab`() {
        val open = Intent(app, DiaryActivity::class.java).putExtra(DiaryActivity.OPEN, app.graph.stacks.write(LookKey()))
        ActivityScenario.launch<DiaryActivity>(open).use { s ->
            wait("Continue"); compose.onNodeWithText("Continue").performClick(); compose.waitUntil(5_000) { compose.runOnIdle { app.graph.stacks.gated == null } }
            assertThat(app.graph.stacks.current).isEqualTo(LookKey()); s.onActivity { it.onBackPressedDispatcher.onBackPressed() }; wait("What happened today?"); assertThat(app.graph.stacks.current).isEqualTo(JournalKey)
        }
    }

    @Test fun `an entry is dressed, deleted and brought back over the real screens`() {
        ActivityScenario.launch(DiaryActivity::class.java).use { s ->
            wait("Continue"); compose.onNodeWithText("Continue").performClick(); wait("What happened today?"); compose.onNodeWithText("Settings").performClick(); wait("Theme"); compose.runOnIdle { app.graph.stacks.goTo(EditorKey()) }; wait("Save")
            fun type(text: String) = s.onActivity { a -> field(a.window.decorView)!!.append(text) }
            type("ден"); compose.onNodeWithContentDescription("More").performClick(); wait("Background"); compose.onNodeWithText("Background").performClick(); wait("Apply"); compose.onNodeWithContentDescription("Mint").performScrollTo().performClick(); compose.onNodeWithText("Apply").performClick(); wait("Save")
            type(" и още"); compose.onNodeWithText("Save").performClick(); wait("Theme"); compose.waitUntil(5_000) { found().singleOrNull()?.run { text to background } == ("ден и още" to "color:mint") }
            compose.runOnIdle { app.graph.stacks.goTo(EditorKey(found().single().id)) }; wait("Save"); compose.onNodeWithContentDescription("More").performClick(); wait("Delete entry"); compose.onNodeWithText("Delete entry").performScrollTo().performClick()
            wait("Entry deleted"); compose.waitUntil(5_000) { found().isEmpty() }; compose.onNodeWithText("Undo").performClick(); compose.waitUntil(5_000) { found().size == 1 }
        }
    }
    /** Bugs 5 and 7 of the old app: the debug build kept the notes only in memory, and a turned phone forgot what was chosen. */
    @Test fun `entries are in a file in every build, and a turned phone forgets nothing`() {
        ActivityScenario.launch(DiaryActivity::class.java).use { s ->
            wait("Continue"); compose.onNodeWithText("Continue").performClick(); wait("What happened today?"); runBlocking { app.graph.notes.save(NoteDraft(text = "остава")) }; assertThat(app.getDatabasePath("notes.db").length()).isGreaterThan(0)
            compose.onNodeWithText("Calendar").performClick(); compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Earlier month").fetchSemanticsNodes().isNotEmpty() }; compose.onNodeWithContentDescription("Earlier month").performClick(); compose.waitForIdle(); s.recreate(); compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Later month").fetchSemanticsNodes().isNotEmpty() }; compose.onNodeWithContentDescription("Later month").assertIsEnabled()
        }
    }
    private fun found() = runBlocking { app.graph.search.search(SearchQuery(to = LocalDate(9999, 1, 1))).first().map { it.note } }
    private fun field(v: View): EditText? = v as? EditText ?: (v as? ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { field(g.getChildAt(it)) } }

    @Test @Config(application = PhoneWithOldNotes::class) fun `old notes are brought over before anything is shown`() {
        ActivityScenario.launch(DiaryActivity::class.java).use { wait("Continue"); assertThat(app.graph.opening.state.value).isEqualTo(DiaryOpening.State.Ready); assertThat(File(app.noBackupFilesDir, "before-2.0/notes.db").exists()).isTrue() }
    }

    @Test @Config(application = PhoneWithDamagedNotes::class) fun `a diary that cannot be opened says so and opens on the next try`() {
        val file = app.getDatabasePath("notes.db")
        ActivityScenario.launch(DiaryActivity::class.java).use {
            wait("Your notes are safe"); compose.onNodeWithText("Try again").performClick(); compose.waitForIdle(); wait("Your notes are safe"); assertThat(file.length()).isEqualTo(8192)
            file.delete(); wait("Try again"); compose.onNodeWithText("Try again").performClick(); wait("Choose your look")
        }
    }

    @Test fun `an address nobody knows opens the diary as usual`() { ActivityScenario.launch<DiaryActivity>(Intent(app, DiaryActivity::class.java).putExtra(DiaryActivity.OPEN, "{\"name\":\"gone\",\"value\":{}}")).use { wait("Continue"); compose.onNodeWithText("Continue").assertIsDisplayed() } }
}

/** The files are there before the app starts, as they are after an update. */
class PhoneWithOldNotes : DiaryApplication() { override fun onCreate() { File("../common/database/fixtures/v1/three_notes.db").copyTo(getDatabasePath("notes.db").also { it.parentFile!!.mkdirs() }); super.onCreate() } }
class PhoneWithDamagedNotes : DiaryApplication() { override fun onCreate() { getDatabasePath("notes.db").run { parentFile!!.mkdirs(); writeBytes(ByteArray(8192) { 7 }) }; super.onCreate() } }
