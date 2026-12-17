package com.nmp90.mysimplediary.editor.impl.ui

import kotlinx.coroutines.flow.first
import androidx.compose.ui.test.performTextReplacement
import com.nmp90.mysimplediary.editor.impl.domain.Asked
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.editor.impl.data.StoredQuestions
import com.nmp90.mysimplediary.navigation.Notices
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.FakeTrash
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import com.nmp90.mysimplediary.tracking.api.FakeTrackers
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

private val sunday = LocalDate(2026, 12, 13)
private val monday = LocalDate(2026, 12, 14)
private val large = View("bg", language = "bg", letters = 2f)

class EditorScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<Any?>()
    private fun show(state: EditorState, text: String = "", view: View = View("sage")) = compose.setContent { Dressed(view) { EditorScreen(state, EditorActions({ text }, { went += it }, { went += "back" }, { went += "save" }, { went += it }, { went += it }, { went += it; true }, { went += "another" }, { went += it }, { went += "background" }, { went += "font" }, { went += "pin" }, { went += "share" }, { went += "delete" })) } }
    private val words get() = compose.activity.findViewById<EntryField>(R.id.entry_field)
    private fun icon(name: String) = compose.onNodeWithContentDescription(name)
    private fun text(words: String) = compose.onNodeWithText(words)
    private val cat = Tracker("feeling", Words.Plain("Feeling"), Words.Plain("How are you?"), "cat")
    private val written = EditorState(sunday, monday, LocalTime(21, 10), listOf("#walk"), known = listOf("#walk", "@Ana"), blank = false)

    @Test fun aNewEntryIsReadyForWriting() { show(EditorState(monday, monday, question = Asked(monday, 15), fresh = true)); compose.waitUntil(5_000) { compose.runOnUiThread { words.isFocused } }; text("What made you smile today?").assertIsDisplayed(); assertThat(words.hint.toString()).isEqualTo("Write anything") }
    @Test fun anOldEntryIsFirstRead() { show(written, "# Ден\n**тих**"); compose.waitForIdle(); compose.runOnUiThread { assertThat(words.isFocused).isFalse(); assertThat(words.shown()).isEqualTo("Ден\nтих") }; compose.onAllNodesWithText("What made you smile today?").assertCountEquals(0) }
    @Test fun theQuestionGoesIntoTheEntry() { show(EditorState(monday, monday, question = Asked(monday, 15))); icon("Another question").performClick(); text("What made you smile today?").performClick(); compose.waitForIdle(); compose.runOnUiThread { assertThat(words.words).isEqualTo("> What made you smile today?\n\n"); assertThat(words.start).isEqualTo(words.length()) }; assertThat(went.first()).isEqualTo("another") }
    @Test fun aNewPageBeginsWithATemplate() {
        show(EditorState(monday, monday, question = Asked(monday, 15), fresh = true, plus = true, templates = listOf("# Мой\n- [ ] "))); text("Begin with a template").performClick(); text("Мой").assertIsDisplayed(); text("Three good things").performClick(); compose.waitForIdle()
        compose.runOnUiThread { assertThat(words.words).startsWith("# Three good things\n1. \n2. "); assertThat(words.start).isEqualTo("# Three good things\n1. ".length) }
    }
    @Test fun aTemplateOfTheDiaryComesWithPlusAndOnesOwnIsAlwaysThere() {
        route(EditorKey()); text("Begin with a template").performClick(); compose.onAllNodesWithText("PLUS", useUnmergedTree = true).assertCountEquals(3); text("This evening").performClick(); compose.waitForIdle(); assertThat(went).containsExactly("plus")
    }
    @Test fun theButtonsShowWhereTheCursorIs() {
        show(written, "ден"); compose.runOnUiThread { words.requestFocus(); words.setSelection(1) }; for (b in listOf("List", "Checklist", "Heading", "Numbered list", "Quote")) { icon(b).performScrollTo().assertIsOff().performClick(); icon(b).assertIsOn() }
        icon("Quote").performClick(); icon("Bold").performScrollTo().performClick().assertIsOn(); icon("Italic").performClick().assertIsOn(); assertThat(went.last()).isEqualTo("***ден***")
    }
    @Test fun withoutACursorAButtonWritesAtTheEnd() { show(written, "едно\nдве"); icon("List").performClick(); compose.waitForIdle(); assertThat(went.last()).isEqualTo("едно\n- две") }
    @Test fun asMarkdownAndBack() { show(written, "# Ден"); icon("Show as Markdown").assertIsOff().performClick().assertIsOn(); compose.runOnIdle { assertThat(words.shown()).isEqualTo("# Ден") }; icon("Show as Markdown").performClick(); compose.runOnIdle { assertThat(words.shown()).isEqualTo("Ден") } }
    @Test fun theDayIsChanged() { show(written); text("Sun, Dec 13").performClick(); text("When was this?").assertIsDisplayed(); icon("Tuesday, December 8, 2026").performScrollTo().performClick(); assertThat(went).containsExactly(LocalDate(2026, 12, 8)); text("Done").performScrollTo().performClick(); compose.waitForIdle(); compose.onAllNodesWithText("When was this?").assertCountEquals(0) }
    @Test fun aFaceIsPickedInTheRow() {
        show(written.copy(tracker = cat)); icon("How was it?").performClick(); text("Great").performClick(); assertThat(went).containsExactly(5); compose.onAllNodesWithText("Awful").assertCountEquals(0)
    }
    @Test fun aPickedFaceIsSaidWithItsName() { show(written.copy(tracker = cat.copy(id = "sleep", name = Words.Plain("Sleep")), level = 4)); icon("Sleep: Sleep, good").assertIsDisplayed() }
    @Test fun tagsAreOpenedFromTheRow() { show(written); text("#walk").performClick(); text("@Ana").performClick(); assertThat(went).containsExactly("@Ana") }
    @Test fun theMenuClosesBeforeAnythingElseHappens() { show(written); for ((row, what) in listOf("Background" to "background", "Font and text size" to "font", "Keep in sight" to "pin", "Share as text" to "share", "Delete entry" to "delete")) { icon("More").performClick(); text(row).performScrollTo().performClick(); compose.waitForIdle(); compose.onAllNodesWithText("This entry").assertCountEquals(0); assertThat(went.last()).isEqualTo(what) } }
    @Test fun savingAndGoingBack() { show(written); text("Save").performClick(); icon("Back").performClick(); assertThat(went).containsExactly("save", "back").inOrder() }
    @Test fun whatIsNotSavedIsSaidAloud() { show(written.copy(stuck = true)); compose.onNodeWithText("Your last words are not saved yet", substring = true).assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { show(written.copy(question = Asked(monday, 2), blank = true), view = large); compose.checkAccessible(); icon("Още").performClick(); compose.checkAccessible(); /* a sheet is a window of its own and speaks the language of the phone here; its own tests are in Bulgarian */ text("Background").performScrollTo().assertIsDisplayed() }

    // ----- the route with the real view model
    private val notes = FakeNotes(listOf(Note(7, sunday, LocalTime(21, 10), "# Ден\nтих", listOf("#walk"), changed = Instant.fromEpochMilliseconds(0)))); private val trash = FakeTrash(notes); private val notices = Notices(); private val photos = FakePhotos()
    private fun model(key: EditorKey) = EditorViewModel(key, "n1", notes, trash, FakeLetters(), FakeTrackers(), StoredQuestions(InMemoryPreferences()), photos, FakePlus(), FakeClock(), CoroutineScope(Dispatchers.Main.immediate))
    private fun route(key: EditorKey) = model(key).also { m -> compose.setContent { Dressed { EditorRoute(key, notices, { went += "back" }, { went += "background $it" }, { went += "font $it" }, { went += "photo $it"; photos.hand(it, "p1") }, { went += "more photos" }, { went += "versions $it" }, { went += "plus" }, { went += "tell $it"; notes.all.value = notes.all.value.map { n -> if (n.id == it) n.copy(text = n.text + "\n\nРазказано.") else n } }, "n1", m) } } }
    private fun type(text: String) { compose.waitForIdle(); compose.runOnUiThread { words.append(text) } }

    @Test fun whatIsTypedIsSaved() { route(EditorKey()); type("здравей"); text("Save").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(notes.all.value.last().text).isEqualTo("здравей"); assertThat(went).containsExactly("back") }
    @Test fun anEmptyPageCanBeginWithItsBackground() { route(EditorKey()); icon("More").performClick(); text("Background").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(went).containsExactly("background 8") }
    @Test fun aDeletedEntryCanComeBack() {
        route(EditorKey(7)); type("!"); icon("More").performClick(); text("Delete entry").performScrollTo().performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(notes.all.value).isEmpty(); val n = notices.current.value!!; assertThat(n.text).isEqualTo(Words.Res(R.string.editor_deleted))
        compose.runOnUiThread { n.onAction() }; compose.waitForIdle(); assertThat(notes.all.value.single().text).isEqualTo("# Ден\nтих!")
    }
    @Test fun aPhotoComesWhereTheCursorIs() {
        route(EditorKey(7)); compose.waitForIdle(); compose.runOnUiThread { words.requestFocus(); words.setSelection(5) }; icon("Photo").performClick(); compose.waitUntil(5_000) { compose.runOnUiThread { "photo:p1" in words.words } }; compose.runOnUiThread { assertThat(words.words).isEqualTo("# Ден\n\n![](photo:p1)\n\nтих") }
        icon("Photo").performClick(); compose.waitUntil(5_000) { went.size == 2 }; assertThat(went).containsExactly("photo n1", "more photos").inOrder()
    }
    @Test fun whatWasToldIsOnThePageAfterwards() { route(EditorKey(7)); type("!"); icon("Tell it").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(went).containsExactly("tell 7"); compose.waitForIdle(); type("?"); text("Save").performClick(); compose.waitUntil(5_000) { went.size == 2 }; assertThat(notes.all.value.single().text).isEqualTo("# Ден\nтих!\n\nРазказано.?") }
    @Test fun anOlderVersionThatWasBroughtBackIsOnThePage() { route(EditorKey(7)); compose.waitForIdle(); compose.runOnUiThread { notes.all.value = notes.all.value.map { it.copy(text = "старо") } }; compose.waitForIdle(); icon("More").performClick(); text("Previous versions").performScrollTo().performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(went).containsExactly("versions 7"); assertThat(notes.all.value.single().text).isEqualTo("старо") }
    @Test fun anEntryThatIsGoneClosesTheScreen() { route(EditorKey(99)); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(went).containsExactly("back") }
    @Test fun aFullPhoneKeepsTheScreenOpen() { route(EditorKey(7)); notes.full = true; type("!"); text("Save").performClick(); compose.waitUntil(5_000) { compose.onAllNodesWithText("Your last words", substring = true).fetchSemanticsNodes().isNotEmpty() }; compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }; compose.waitForIdle(); assertThat(went).isEmpty(); notes.full = false; text("Save").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(notes.all.value.single().text).endsWith("тих!") }
}

class StartersScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>(); private val questions = StoredQuestions(InMemoryPreferences())
    private fun show(plus: Boolean, view: View = View("sage")) { val m = StartersViewModel(questions, FakePlus(plus)); compose.setContent { Dressed(view) { StartersRoute({ went += "back" }, { went += it.name }, m) } } }
    private fun text(words: String) = compose.onNodeWithText(words)
    private fun <T> now(flow: kotlinx.coroutines.flow.Flow<T>): T = kotlinx.coroutines.runBlocking { flow.first() }
    @Test fun ownQuestionsAreAddedChangedAndRemoved() {
        show(true); text("Add your own question").performScrollTo().performClick(); text("Keep").assertIsNotEnabled(); compose.onNode(hasSetTextAction()).performTextInput("Пих ли вода?"); text("Keep").performClick(); text("Пих ли вода?").performScrollTo().performClick(); compose.onNode(hasSetTextAction()).performTextReplacement("Спах ли?"); text("Keep").performClick()
        compose.waitForIdle(); assertThat(now(questions.questions)).containsExactly("Спах ли?"); text("Спах ли?").performScrollTo().performClick(); text("Remove").performClick(); compose.waitForIdle(); assertThat(now(questions.questions)).isEmpty()
    }
    @Test fun anOwnTemplateIsAdded() { show(true); text("Add your own template").performScrollTo().performClick(); compose.onNode(hasSetTextAction()).performTextInput("# Тренировка\n- [ ] загрявка"); text("Keep").performClick(); text("Тренировка").performScrollTo().assertIsDisplayed(); assertThat(now(questions.templates)).containsExactly("# Тренировка\n- [ ] загрявка") }
    @Test fun ownOnesComeWithPlus() { show(false); text("Add your own question").performScrollTo().performClick(); text("Add your own template").performScrollTo().performClick(); assertThat(went).containsExactly("Questions", "Templates").inOrder() }
    @Test fun theQuestionIsSwitchedOff() { show(false); text("Ask me a question").assertIsOn().performClick().assertIsOff(); assertThat(now(questions.on)).isFalse() }
    @Test fun canBeUsedByEveryone() { show(false, large); compose.checkAccessible(); text("Моята цел").performScrollTo().assertIsDisplayed(); compose.onNodeWithContentDescription("Назад").performClick(); assertThat(went).containsExactly("back") }
}

class TemplatesSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun lockedOnesCanBeReadAndPressed() { val picked = ArrayList<String>(); compose.setContent { Dressed(large) { TemplatesSheet(listOf("# Мой\nтекст"), false) { picked += it } } }; compose.checkAccessible(); compose.onNodeWithText("Мой").performScrollTo().performClick(); compose.onNodeWithText("Тази вечер").performScrollTo().performClick(); assertThat(picked).hasSize(2); assertThat(picked[1]).startsWith("# Тази вечер\n**") }
}

class VersionsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val notes = FakeNotes(listOf(Note(7, sunday, null, "сега", changed = Instant.fromEpochMilliseconds(1_797_000_000_000)))); private var back = 0
    private fun version(id: Long, text: String) = com.nmp90.mysimplediary.notes.api.domain.NoteVersion(id, text, Instant.fromEpochMilliseconds(1_797_000_000_000 - id * 3_600_000))
    private fun show(vararg versions: com.nmp90.mysimplediary.notes.api.domain.NoteVersion, view: View = View("sage")) { val key = com.nmp90.mysimplediary.editor.api.ui.VersionsKey(7); val m = VersionsViewModel(key, notes, com.nmp90.mysimplediary.notes.api.FakeVersions(notes, versions.toList()), FakeClock()); compose.setContent { Dressed(view) { VersionsRoute(key, { back++ }, m) } } }
    @Test fun anOlderTextIsReadAndBroughtBack() { show(version(1, "едно две три"), version(2, "")); compose.onNodeWithText("едно две три").assertIsDisplayed(); compose.onNodeWithText("2 more words", substring = true, useUnmergedTree = true).assertExists(); compose.onNodeWithText("Current", substring = true).performClick(); compose.onNodeWithText("сега").assertIsDisplayed(); compose.onAllNodesWithText("Restore this version").assertCountEquals(0); compose.onNodeWithText("2 more words", substring = true).performClick(); compose.onNodeWithText("Restore this version").performClick(); compose.waitUntil(5_000) { back == 1 }; assertThat(notes.all.value.single().text).isEqualTo("едно две три") }
    @Test fun withoutVersionsItSaysWhenTheyCome() { show(); compose.onNodeWithText("There are none yet.", substring = true).assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { show(version(1, "едно две"), view = large); compose.checkAccessible(); compose.onNodeWithText("Върни тази версия").performClick(); compose.waitUntil(5_000) { back == 1 } }
}

class PhotoSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>()
    private fun show(view: View = View("sage")) = compose.setContent { Dressed(view) { PhotoSheet("парк", { went += it }, { went += "remove" }) } }
    @Test fun theWordsAreChanged() { show(); compose.onNode(hasSetTextAction()).performTextInput("ът "); compose.onNodeWithText("Done").performScrollTo().performClick(); assertThat(went.single()).contains("ът") }
    @Test fun itIsTakenOut() { show(); compose.onNodeWithText("Take it out of the entry").performScrollTo().performClick(); assertThat(went).containsExactly("remove") }
    @Test fun canBeUsedByEveryone() { show(large); compose.checkAccessible(); compose.onNodeWithText("Готово").performScrollTo().performClick(); assertThat(went).containsExactly("парк") }
}

class TagsSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>()
    private fun show(tags: List<String> = listOf("#walk"), inText: Set<String> = emptySet(), known: List<String> = listOf("@Ana", "#walk", "#sport"), view: View = View("sage")) = compose.setContent { Dressed(view) { TagsSheet(tags, inText, known, { went += it }, { typed -> (typed != "12").also { if (it) went += "new $typed" } }, { went += "done" }) } }

    @Test fun aTagIsPressedOnAndOff() { show(); compose.onNodeWithText("#walk").assertIsOn().performClick(); compose.onNodeWithText("#sport").assertIsOff().performClick(); compose.onNodeWithText("@Ana").performClick(); assertThat(went).containsExactly("#walk", "#sport", "@Ana").inOrder() }
    @Test fun aTagOfTheTextIsChangedInTheText() { show(inText = setOf("#walk")); compose.onNodeWithText("#walk").assertIsOn().assertIsNotEnabled(); compose.onNodeWithText("A tag written in the text", substring = true).assertIsDisplayed() }
    @Test fun aNewTagIsAdded() { show(); compose.onNode(hasSetTextAction()).performTextInput("дълга разходка"); compose.onNode(hasSetTextAction()).performImeAction(); compose.onNode(hasSetTextAction()).performTextInput("12"); compose.onNodeWithContentDescription("Add").performClick(); compose.onNodeWithText("12").assertExists(); assertThat(went).containsExactly("new дълга разходка") }
    @Test fun whatIsTypedIsNotForgottenByDone() { show(emptyList(), known = emptyList()); compose.onNode(hasSetTextAction()).performTextInput("@Мама"); compose.onNodeWithText("Done").performScrollTo().performClick(); assertThat(went).containsExactly("new @Мама", "done").inOrder() }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(); compose.onNodeWithText("Готово").performScrollTo().performClick(); assertThat(went).containsExactly("done") }
}

class EntrySheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>()
    private fun show(blank: Boolean = false, pinned: Boolean = false, view: View = View("sage")) = compose.setContent { Dressed(view) { EntrySheet(blank, pinned, { went += "background" }, { went += "font" }, { went += "pin" }, { went += "versions" }, { went += "share" }, { went += "delete" }) } }

    @Test fun everyRowDoesItsThing() { show(); for (r in listOf("Background", "Font and text size", "Keep in sight", "Previous versions", "Share as text", "Delete entry")) compose.onNodeWithText(r).performScrollTo().performClick(); assertThat(went).containsExactly("background", "font", "pin", "versions", "share", "delete").inOrder() }
    @Test fun anEmptyPageCanOnlyBeDressed() { show(blank = true); compose.onNodeWithText("Background").assertIsDisplayed(); for (r in listOf("Keep in sight", "Share as text", "Delete entry")) compose.onAllNodesWithText(r).assertCountEquals(0) }
    @Test fun aPinnedOneIsLetGo() { show(pinned = true); compose.onAllNodesWithText("Keep in sight").assertCountEquals(0); compose.onNodeWithText("No longer keep in sight").performClick(); assertThat(went).containsExactly("pin") }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(); compose.onNodeWithText("Изтрий записа").performScrollTo().assertIsDisplayed() }
}

class DaySheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<Any>()
    private fun show(day: LocalDate = sunday, view: View = View("sage")) = compose.setContent { Dressed(view) { DaySheet(day, monday, null, { went += it }, { went += "done" }) } }
    private fun day(name: String) = compose.onNodeWithContentDescription(name)

    @Test fun thePastCanBeChosenAndTheFutureCannot() { show(); day("Sunday, December 13, 2026").assertIsSelected(); day("Monday, December 14, 2026").performClick(); day("Tuesday, December 15, 2026").assertIsNotEnabled(); assertThat(went).containsExactly(monday) }
    @Test fun otherMonths() { show(); day("Later month").assertIsNotEnabled(); repeat(10) { day("Earlier month").performClick() }; compose.onNodeWithText("February 2026").assertIsDisplayed(); compose.onAllNodesWithContentDescription("2026", substring = true).assertCountEquals(28); day("Saturday, February 28, 2026").performClick(); assertThat(went).containsExactly(LocalDate(2026, 2, 28)) }
    @Test fun anOldEntryOpensAtItsMonth() { show(LocalDate(2019, 2, 28)); compose.onNodeWithText("February 2019").assertIsDisplayed(); day("Later month").performClick(); compose.onNodeWithText("March 2019").assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(minimum = 40f); compose.onNodeWithText("Готово").performScrollTo().performClick(); assertThat(went).containsExactly("done") }
}
