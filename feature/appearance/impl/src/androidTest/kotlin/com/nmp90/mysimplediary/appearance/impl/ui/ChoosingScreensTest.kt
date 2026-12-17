package com.nmp90.mysimplediary.appearance.impl.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.nmp90.mysimplediary.appearance.impl.data.StoredFontShelf
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcon
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcons
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.richtext.OwnFonts
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.Note
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

private val large = View("bg", language = "bg", letters = 2f)
private val entry = Note(7, LocalDate(2026, 12, 13), null, "# Calm Sunday\nA long walk", changed = Instant.fromEpochMilliseconds(0))

private val here: Context get() = ApplicationProvider.getApplicationContext()
private fun look(notes: FakeNotes, letters: FakeLetters, plus: Boolean = false, photos: FakePhotos = FakePhotos()) = EntryLookViewModel(7, notes, letters, photos, StoredFontShelf(here, DiaryDispatchers()), DiaryDispatchers(), FakePlus(plus))

class AppIconScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>(); private val icons = object : AppIcons { override val now = MutableStateFlow(AppIcon.House); override suspend fun use(icon: AppIcon) { now.value = icon } }
    private fun show(plus: Boolean, view: View = View("sage")) { val m = AppIconViewModel(icons, FakePlus(plus)); compose.setContent { Dressed(view) { AppIconRoute({ went += "back" }, { went += "plus" }, m) } } }
    private fun tile(name: String) = compose.onNodeWithContentDescription(name)
    @Test fun withPlusAnyIconIsChosen() { show(true); tile("House").assertIsSelected(); compose.onNodeWithText("Keep this one").assertIsDisplayed(); tile("Dog").performScrollTo().performClick().assertIsSelected(); compose.onNodeWithText("Use this one").performClick(); compose.runOnIdle { assertThat(icons.now.value).isEqualTo(AppIcon.Dog); assertThat(went).containsExactly("back") } }
    @Test fun withoutPlusItLeadsThere() { show(false); tile("Cat, with Plus").performScrollTo().performClick(); compose.onNodeWithText("Use it with Plus").performClick(); assertThat(went).containsExactly("plus"); assertThat(icons.now.value).isEqualTo(AppIcon.House) }
    @Test fun canBeUsedByEveryone() { show(true, large); compose.checkAccessible(); tile("Обикновена").performScrollTo().performClick(); compose.onNodeWithText("Използвай тази").performClick(); compose.runOnIdle { assertThat(icons.now.value).isEqualTo(AppIcon.Plain) } }
}

class PlaceScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String>()
    private fun show(state: PlaceState = PlaceState(Place.Hills, false), view: View = View("sage")) = compose.setContent { Dressed(view) { PlaceScreen(state, { went += "back" }, { went += "plus" }) { went += it.id } } }
    private fun tile(name: String) = compose.onNodeWithContentDescription(name)

    @Test fun theHillsAreFree() { show(); tile("Quiet hills, with Plus").assertDoesNotExist(); compose.onNodeWithText("Live here").performClick(); assertThat(went).containsExactly("hills") }
    @Test fun aLockedPlaceCanBeSeenButLeadsToPlus() { show(); tile("By the sea, with Plus").performScrollTo().performClick().assertIsSelected(); compose.onNodeWithText("Live here with Plus").performClick(); assertThat(went).containsExactly("plus") }
    @Test fun everyPlaceIsThere() { show(); for (n in listOf("By the sea", "Forest lake", "City roofs", "Spring", "Summer", "Autumn", "Winter")) tile("$n, with Plus").performScrollTo().assertIsDisplayed() }
    @Test fun withPlusEveryPlaceIsOpen() { show(PlaceState(Place.Hills, true)); compose.onAllNodesWithContentDescription("Winter").onFirst().performScrollTo().performClick(); compose.onNodeWithText("Live here").performClick(); assertThat(went).containsExactly("winter") }
    @Test fun theHomeStaysOpenWhenPlusEnds() { show(PlaceState(Place.Sea, false)); compose.onNodeWithText("Live here").performClick(); assertThat(went).containsExactly("sea") }
    @Test fun dayAndNight() { show(); compose.onNodeWithText("See it at night").performClick(); compose.onNodeWithText("See it by day").performClick(); compose.onNodeWithText("See it at night").assertIsDisplayed() }
    @Test fun theChoiceSurvivesTurningThePhone() { val restore = StateRestorationTester(compose); restore.setContent { Dressed { PlaceScreen(PlaceState(Place.Hills, true), {}, {}) { went += it.id } } }; compose.onAllNodesWithContentDescription("City roofs").onFirst().performScrollTo().performClick(); restore.emulateSavedInstanceStateRestore(); compose.onNodeWithText("Live here").performClick(); assertThat(went).containsExactly("city") }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(); tile("Зима, с Plus").performScrollTo().performClick(); compose.onNodeWithText("Живей тук с Plus").assertIsDisplayed(); compose.onNodeWithContentDescription("Назад").performScrollTo().performClick(); assertThat(went).containsExactly("back") }
    @Test fun theRealViewModelMovesTheHouse() { val house = FakeHouse(); val model = PlaceViewModel(house, FakePlus(true)); compose.setContent { Dressed { PlaceRoute({ went += "back" }, { went += "plus" }, model) } }; compose.onAllNodesWithContentDescription("Forest lake").onFirst().performScrollTo().performClick(); compose.onNodeWithText("Live here").performClick(); compose.runOnIdle { assertThat(house.place.value).isEqualTo("lake"); assertThat(went).containsExactly("back") } }
}

class BackgroundScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<String?>()
    private fun show(backdrop: Backdrop? = null, plus: Boolean = false, view: View = View("sage")) = compose.setContent { Dressed(view) { BackgroundScreen(EntryLook(sampleOf(), backdrop, EntryFont.Friendly, 17, plus), { went += "close" }, { went += "plus" }) { went += it?.id } } }
    private fun sampleOf() = Sample(entry.day, "Calm Sunday", "A long walk")
    private fun tile(name: String) = compose.onNodeWithContentDescription(name)

    @Test fun aColorIsApplied() { show(); tile("None").assertIsSelected(); tile("Mint").performScrollTo().performClick().assertIsSelected(); compose.onNodeWithText("Mint, only for this entry").assertIsDisplayed(); compose.onNodeWithText("Apply").performClick(); assertThat(went).containsExactly("color:mint") }
    @Test fun aFreePictureIsApplied() { show(); compose.onNodeWithText("Nature").performClick(); tile("Misty hills").performClick(); compose.onNodeWithText("Apply").performClick(); assertThat(went).containsExactly("scene:calm-mist") }
    @Test fun aLockedPictureIsTriedOnAndLeadsToPlus() { show(); compose.onNodeWithText("Animals").performClick(); tile("Moon owl, with Plus").performScrollTo().performClick(); compose.onNodeWithText("Moon owl, try it here before you unlock it").assertIsDisplayed(); compose.onAllNodesWithText("Apply").assertCountEquals(0); compose.onNodeWithText("Unlock with Plus").performClick(); assertThat(went).containsExactly("plus") }
    @Test fun itOpensAtTheChosenOneAndCanBeTakenOff() { show(Backdrop.of("scene:animal-fox")); tile("Sleeping fox").assertIsSelected(); compose.onNodeWithText("Color").performClick(); tile("None").performClick(); compose.onNodeWithText("Apply").performClick(); assertThat(went).containsExactly(null) }
    @Test fun whatWasChosenWithPlusStaysOpen() { show(Backdrop.of("scene:animal-whale")); tile("Cloud whale").assertIsSelected(); compose.onNodeWithText("Apply").assertIsDisplayed() }
    @Test fun allPicturesAreThere() { show(); for ((tab, n) in listOf("Seasons" to 6, "Animals" to 6, "Nature" to 4)) { compose.onNodeWithText(tab).performClick(); compose.waitForIdle(); assertThat(Backdrop.pictures.count { it.group.name == tab }).isEqualTo(n) }; tile("Night camp, with Plus").performScrollTo().assertIsDisplayed() }
    @Test fun closingChangesNothing() { show(); tile("Sky").performScrollTo().performClick(); tile("Close").performClick(); assertThat(went).containsExactly("close") }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(); compose.onNodeWithText("Животни").performClick(); compose.checkAccessible(); compose.onNodeWithText("Приложи").performClick(); assertThat(went).hasSize(1) }
    @Test fun anOwnPhotoIsMadeReadableAndApplied() {
        val file = File(here.cacheDir, "own.png").apply { outputStream().use { Bitmap.createBitmap(300, 600, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFF0E8D0.toInt()) }.compress(Bitmap.CompressFormat.PNG, 100, it) } }; val photos = FakePhotos(mapOf("p" to file.path)); val notes = FakeNotes(listOf(entry)); val model = look(notes, FakeLetters(), true, photos)
        compose.setContent { Dressed { BackgroundRoute(7, { went += "back" }, { went += it.name }, { went += it }, "n", model) } }; compose.onNodeWithText("Your own photo").performClick(); assertThat(went).containsExactly("n"); photos.hand("n", "p"); compose.waitUntil(5_000) { compose.onAllNodesWithText("easy to read", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Apply").performClick(); compose.waitUntil(5_000) { went.size == 2 }; assertThat(notes.all.value.single().background).startsWith("photo:p:light:")
    }
    @Test fun anOwnPhotoComesWithPlus() { val model = look(FakeNotes(listOf(entry)), FakeLetters()); compose.setContent { Dressed { BackgroundRoute(7, {}, { went += it.name }, { went += it }, "n", model) } }; compose.onNodeWithText("Your own photo").performClick(); assertThat(went).containsExactly("OwnPhoto") }
    @Test fun theRealViewModelWritesToTheEntry() { val notes = FakeNotes(listOf(entry)); val model = look(notes, FakeLetters()); compose.setContent { Dressed { BackgroundRoute(7, { went += "back" }, { went += it.name }, { went += "photo" }, "n", model) } }; tile("Sage").performScrollTo().performClick(); compose.onNodeWithText("Apply").performClick(); compose.runOnIdle { assertThat(notes.all.value.single().background).isEqualTo("color:sage"); assertThat(went).containsExactly("back") } }
}

class FontScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val went = ArrayList<Any>()
    private fun show(size: Int = 17, ofEntry: Boolean = true, view: View = View("sage")) = compose.setContent { Dressed(view) { FontScreen(EntryLook(Sample(), null, EntryFont.Friendly, size, false), ofEntry, { went += "close" }, { went += "plus" }) { f, s, all -> went += Triple(f.id, s, all) } } }
    private fun tile(name: String) = compose.onNodeWithContentDescription(name)

    @Test fun aFontASizeAndForAll() { show(); tile("Caveat").performScrollTo().performClick().assertIsSelected(); repeat(2) { tile("Larger text").performScrollTo().performClick() }; tile("Size 19").assertExists(); compose.onNodeWithText("Use for all new entries").performScrollTo().performClick(); compose.onNodeWithText("Apply").performClick(); assertThat(went).containsExactly(Triple("caveat", 19, true)) }
    @Test fun aLockedFontIsTriedOnAndLeadsToPlus() { show(); tile("Lora, with Plus").performScrollTo().performClick(); compose.onNodeWithText("Unlock with Plus").performClick(); assertThat(went).containsExactly("plus") }
    @Test fun theSizeHasItsEnds() { show(21); tile("Larger text").performScrollTo().assertIsNotEnabled(); repeat(7) { tile("Smaller text").performClick() }; tile("Smaller text").assertIsNotEnabled(); compose.onNodeWithText("Apply").performClick(); assertThat(went).containsExactly(Triple("nunito", 14, false)) }
    @Test fun fromSettingsItIsForThoseToCome() { show(ofEntry = false); compose.onAllNodesWithText("Use for all new entries").assertCountEquals(0) }
    @Test fun everyFontIsThere() { show(); for (f in EntryFont.entries) tile(if (f.free) f.label else "${f.label}, with Plus").performScrollTo().assertIsDisplayed() }
    @Test fun canBeUsedByEveryone() { show(view = large); compose.checkAccessible(); tile("JetBrains Mono, с Plus").performScrollTo().performClick(); tile("Затвори").performClick(); assertThat(went).containsExactly("close") }
    @Test fun anOwnFontIsWrittenWithAndRemoved() {
        OwnFonts.keepIn(File(here.filesDir, "fonts-test").apply { deleteRecursively() }); val file = File(here.cacheDir, "Letters.ttf").apply { writeBytes(FontScreenTest::class.java.getResourceAsStream("/letters/latin.ttf")!!.readBytes()) }; val notes = FakeNotes(listOf(entry)); val model = look(notes, FakeLetters(), true)
        compose.setContent { Dressed { FontRoute(7, { went += "back" }, {}, model) } }; model.addFont(file.toUri().toString()); compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Letters").fetchSemanticsNodes().isNotEmpty() }
        tile("Letters").performScrollTo().assertIsSelected(); compose.onNodeWithText("This font has no Cyrillic.", substring = true).performScrollTo().assertIsDisplayed(); compose.onNodeWithText("Apply").performClick(); compose.waitUntil(5_000) { went.isNotEmpty() }; assertThat(notes.all.value.single().font).startsWith("own:")
        compose.onNodeWithText("Remove Letters").performScrollTo().performClick(); compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Letters").fetchSemanticsNodes().isEmpty() }; tile("Nunito").performScrollTo().assertIsSelected()
    }
    @Test fun anOwnFontComesWithPlus() { val model = look(FakeNotes(listOf(entry)), FakeLetters()); compose.setContent { Dressed { FontRoute(7, {}, { went += it.name }, model) } }; compose.onNodeWithText("Add your own font").performScrollTo().performClick(); assertThat(went).containsExactly("OwnFont") }
    @Test fun theRealViewModelKeepsTheFont() { val notes = FakeNotes(listOf(entry)); val letters = FakeLetters(); val model = look(notes, letters); compose.setContent { Dressed { FontRoute(7, { went += "back" }, {}, model) } }; tile("Literata").performScrollTo().performClick(); compose.onNodeWithText("Apply").performClick(); compose.runOnIdle { assertThat(notes.all.value.single().font).isEqualTo("literata"); assertThat(letters.forNewEntries.value).isNull() } }
}
