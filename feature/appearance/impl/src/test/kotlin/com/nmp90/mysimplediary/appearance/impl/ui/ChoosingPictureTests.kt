package com.nmp90.mysimplediary.appearance.impl.ui

import androidx.test.core.app.ApplicationProvider
import com.nmp90.mysimplediary.appearance.impl.domain.AppIcon
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.BackdropPictures
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test

internal val sample = Sample(LocalDate(2026, 12, 13), "Calm Sunday", "Slept in and went for a long walk in the park. Студено и ясно, градът най-сетне беше тих.")

class PlaceScreenPictureTest : PictureTest() {
    @Test fun place() = picture("place") { PlaceScreen(PlaceState(Place.Hills, false), {}, {}) {} }
    @Test fun `with plus nothing is locked`() = picture("place-plus", Views.take(1)) { PlaceScreen(PlaceState(Place.Sea, true), {}, {}) {} }
}

class AppIconScreenPictureTest : PictureTest() {
    @Test fun icons() = picture("icons") { AppIconScreen(AppIconState(AppIcon.House, false), {}, {}) {} }
    @Test fun `with plus`() = picture("icons-plus", Views.take(1)) { AppIconScreen(AppIconState(AppIcon.Dog, true), {}, {}) {} }
}

class BackgroundScreenPictureTest : PictureTest() {
    private val fox = Backdrop.of("scene:animal-fox")
    @Before fun load() { for (p in Backdrop.pictures) BackdropPictures.load(ApplicationProvider.getApplicationContext(), p, true); BackdropPictures.load(ApplicationProvider.getApplicationContext(), fox as Backdrop.Picture, false) }
    @Test fun background() = picture("background") { BackgroundScreen(EntryLook(sample, fox, EntryFont.Friendly, 17, false), {}, {}) {} }
    @Test fun colors() = picture("background-colors", Views.take(3)) { BackgroundScreen(EntryLook(sample, Backdrop.of("color:dusk"), EntryFont.Handwritten, 17, false), {}, {}) {} }
}

class FontScreenPictureTest : PictureTest() {
    @Test fun font() = picture("font") { FontScreen(EntryLook(sample, null, EntryFont.Handwritten, 17, false), true, {}, {}) { _, _, _ -> } }
    @Test fun `from settings on a dark backdrop`() = picture("font-settings", Views.take(1)) { FontScreen(EntryLook(Sample(), Backdrop.of("color:forest"), EntryFont.Bookish, 21, true), false, {}, {}) { _, _, _ -> } }
}
