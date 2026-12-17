package com.nmp90.mysimplediary.appearance.impl.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.nmp90.mysimplediary.appearance.impl.data.Entrances
import com.nmp90.mysimplediary.appearance.impl.data.StoredFontShelf
import com.nmp90.mysimplediary.appearance.impl.data.SystemAppIcons
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcon
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcons
import com.nmp90.mysimplediary.appearance.impl.domain.FontFileTest
import com.nmp90.mysimplediary.base.DiaryDispatchers
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.richtext.OwnFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.appearance.api.FakeLetters
import com.nmp90.mysimplediary.appearance.impl.data.StoredHouse
import com.nmp90.mysimplediary.appearance.impl.data.StoredLetters
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.notes.api.FakeNotes
import com.nmp90.mysimplediary.notes.api.domain.NoteDraft
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@RunWith(RobolectricTestRunner::class) @Config(sdk = [35])
// The same as for the pictures: the two ways of drawing cannot share one machine.
@GraphicsMode(GraphicsMode.Mode.NATIVE) @OptIn(ExperimentalCoroutinesApi::class)
class ChoosingViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val plus = FakePlus(); private val letters = FakeLetters(); private val notes = FakeNotes()
    private val photos = FakePhotos(); private val context: Context = ApplicationProvider.getApplicationContext(); private val shelf = StoredFontShelf(context, DiaryDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined)); private val folder = File(context.filesDir, "fonts")
    @Before fun begin() { folder.deleteRecursively(); OwnFonts.keepIn(folder) }
    private fun look(note: Long?) = EntryLookViewModel(note, notes, letters, photos, shelf, DiaryDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined), plus)
    private suspend fun note(text: String = "# Calm **Sunday**\nA *long* walk") = notes.save(NoteDraft(text = text))!!

    @Test fun `only the hills and the place where the house is are open`() { val s = PlaceState(Place.Sea, false); assertThat(Place.entries.filterNot(s::locked)).containsExactly(Place.Hills, Place.Sea); assertThat(Place.entries.filter(PlaceState(Place.Hills, true)::locked)).isEmpty() }
    @Test fun `the house moves and an unknown place is the hills`() = runTest { val house = FakeHouse("moon"); PlaceViewModel(house, plus).run { state.test { assertThat(expectMostRecentItem()).isEqualTo(PlaceState(Place.Hills, false)); move(Place.Lake); assertThat(awaitItem()!!.home).isEqualTo(Place.Lake); plus.active.value = true; assertThat(awaitItem()!!.plus).isTrue() } } }

    @Test fun `an entry is tried on as it is`() = runTest { val id = note(); notes.setBackground(id, "scene:animal-fox"); notes.setFont(id, "caveat"); look(id).state.test { expectMostRecentItem()!!.run { assertThat(this.sample).isEqualTo(Sample(notes.note(id).first()!!.day, "Calm Sunday", "A long walk")); assertThat(backdrop?.id).isEqualTo("scene:animal-fox"); assertThat(font).isEqualTo(EntryFont.Handwritten) } } }
    @Test fun `names this version does not know are shown as usual and kept`() = runTest { val id = note(); notes.setBackground(id, "scene:dragon"); notes.setFont(id, "papyrus"); look(id).state.test { expectMostRecentItem()!!.run { assertThat(backdrop).isNull(); assertThat(font).isEqualTo(EntryFont.Friendly) } }; assertThat(notes.note(id).first()!!.run { background to font }).isEqualTo("scene:dragon" to "papyrus") }
    @Test fun `what was chosen with plus stays when plus ends`() { val whale = Backdrop.of("scene:animal-whale"); val s = EntryLook(Sample(), whale, EntryFont.Elegant, 17, false); assertThat(s.locked(whale)).isFalse(); assertThat(s.locked(EntryFont.Elegant)).isFalse(); assertThat(s.locked(Backdrop.of("scene:animal-owl"))).isTrue(); assertThat(s.locked(EntryFont.Round)).isTrue(); assertThat(s.locked(null as Backdrop?)).isFalse(); assertThat(s.copy(plus = true).locked(EntryFont.Round)).isFalse() }

    @Test fun `a backdrop belongs to one entry and can be taken off`() = runTest { val a = note(); val b = note("other"); look(a).run { backdrop(Backdrop.of("color:sage")); assertThat(notes.note(a).first()!!.background).isEqualTo("color:sage"); assertThat(notes.note(b).first()!!.background).isNull(); backdrop(null); assertThat(notes.note(a).first()!!.background).isNull() } }
    @Test fun `a font is for this entry, for all to come, or for both`() = runTest {
        val id = note(); look(id).font(EntryFont.Bookish, 19, false); assertThat(notes.note(id).first()!!.font).isEqualTo("literata"); assertThat(letters.forNewEntries.value).isNull(); assertThat(letters.size.value).isEqualTo(19)
        look(id).font(EntryFont.Handwritten, 19, true); assertThat(letters.forNewEntries.value).isEqualTo("caveat")
        look(null).run { font(EntryFont.Friendly, 15, false); assertThat(letters.forNewEntries.value).isEqualTo("nunito"); assertThat(notes.note(id).first()!!.font).isEqualTo("caveat"); state.test { assertThat(expectMostRecentItem()!!.run { listOf(sample, font, size) }).isEqualTo(listOf(Sample(), EntryFont.Friendly, 15)) } }
    }
    @Test fun `the house and the letters survive a restart`() = runTest {
        val p = InMemoryPreferences(); assertThat(StoredHouse(p).place.first()).isEqualTo("hills"); StoredHouse(p).move("sea"); assertThat(StoredHouse(p).place.first()).isEqualTo("sea")
        StoredLetters(p).run { assertThat(forNewEntries.first()).isNull(); assertThat(size.first()).isEqualTo(17); useForNewEntries("caveat"); setSize(20) }; StoredLetters(p).run { assertThat(forNewEntries.first()).isEqualTo("caveat"); assertThat(size.first()).isEqualTo(20); useForNewEntries(null); assertThat(forNewEntries.first()).isNull() }
    }

    @Test fun `the icon of the house is free and one chosen with plus stays`() = runTest {
        val icons = FakeAppIcons(); AppIconViewModel(icons, plus).run { state.test { expectMostRecentItem()!!.run { assertThat(now).isEqualTo(AppIcon.House); assertThat(AppIcon.entries.filterNot(::locked)).containsExactly(AppIcon.House) }; use(AppIcon.Dog); awaitItem()!!.run { assertThat(now).isEqualTo(AppIcon.Dog); assertThat(AppIcon.entries.filterNot(::locked)).containsExactly(AppIcon.House, AppIcon.Dog) }; plus.active.value = true; assertThat(AppIcon.entries.filter(awaitItem()!!::locked)).isEmpty() } }
    }
    private fun on() = AppIcon.entries.filter { i -> context.packageManager.getComponentEnabledSetting(ComponentName(context.packageName, if (i == AppIcon.House) "com.nmp90.mysimplediary.MainActivity" else "com.nmp90.mysimplediary.icon.${i.id}")).let { it == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || it == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && i == AppIcon.House } }
    @Test fun `there is always exactly one icon, and it changes when the person leaves`() = runTest(UnconfinedTestDispatcher()) {
        val icons = SystemAppIcons(InMemoryPreferences()); assertThat(icons.now.first()).isEqualTo(AppIcon.House); val entrances = Entrances(context, icons); val job = launch { entrances.run() }; assertThat(on()).containsExactly(AppIcon.House)
        val screen = Robolectric.buildActivity(Activity::class.java).setup(); icons.use(AppIcon.Cat); assertThat(icons.now.first()).isEqualTo(AppIcon.Cat); assertThat(on()).containsExactly(AppIcon.House)
        screen.pause().stop(); assertThat(on()).containsExactly(AppIcon.Cat); for (i in listOf(AppIcon.Sun, AppIcon.House, AppIcon.House)) { entrances.open(i); assertThat(on()).containsExactly(i) }; job.cancel()
    }
    @Test fun `a photo becomes something to write on`() = runTest {
        val file = File(context.cacheDir, "p.png").apply { outputStream().use { Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF101830.toInt()) }.compress(Bitmap.CompressFormat.PNG, 100, it) } }; photos.paths = mapOf("sky" to file.path)
        look(note()).ownPhotos("here").test { photos.hand("here", "lost"); photos.hand("here", "sky"); val id = awaitItem(); assertThat(id).startsWith("photo:sky:dark:"); assertThat(EntryLook(Sample(), null, EntryFont.Friendly, 17, false).locked(Backdrop.of(id))).isTrue() }
    }
    @Test fun `a font of the person is added, said about, and removed`() = runTest {
        fun bring(name: String) = File(context.cacheDir, "My-Hand_${name.substringBefore('.')}.ttf").apply { writeBytes(FontFileTest.bytes(name)) }.toUri().toString()
        val m = look(null); m.addFont(bring("both.ttf")); val id = m.added.first(); m.state.test {
            expectMostRecentItem()!!.run { assertThat(fonts).hasSize(9); assertThat(fonts.last().label).isEqualTo("My Hand both"); assertThat(fonts.last().id).isEqualTo(id); assertThat(told).isNull(); assertThat(locked(fonts.last())).isTrue() }
            m.addFont(bring("latin.ttf")); assertThat(expectMostRecentItem()!!.told).isEqualTo(FontTold.NoCyrillic); m.font(EntryFont.of(id), 17, false); assertThat(letters.forNewEntries.value).isEqualTo(id)
            m.removeFont(EntryFont.of(id)); expectMostRecentItem()!!.run { assertThat(fonts).hasSize(9); assertThat(font).isEqualTo(EntryFont.Friendly) }
            m.addFont(File(context.cacheDir, "photo.ttf").apply { writeText("not a font at all") }.toUri().toString()); assertThat(expectMostRecentItem()!!.told).isEqualTo(FontTold.Damaged); m.addFont("file:///nowhere.ttf"); expectMostRecentItem()
        }
        // After a restart they are found again.
        OwnFonts.keepIn(folder); assertThat(OwnFonts.all().map { it.label }).containsExactly("My Hand latin"); assertThat(folder.listFiles()!!.single().name).endsWith(".font")
    }
}

class FakeAppIcons : AppIcons { override val now = MutableStateFlow(AppIcon.House); override suspend fun use(icon: AppIcon) { now.value = icon } }
