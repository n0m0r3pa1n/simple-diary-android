package com.nmp90.mysimplediary.appearance.impl.ui

import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.Palette
import org.junit.Test

class LookScreenPictureTest : PictureTest() {
    @Test fun first() = picture("look-first") { val look = Diary.look; LookScreen(Look(if (look.palette == Palette.Rose) LookPalette.Rose else LookPalette.Sage, if (look.dark) LookMode.Dark else LookMode.Light), Place.Hills, true, true, LookActions()) }
    @Test fun `from settings, with the wallpaper`() = picture("look-wallpaper", Views.take(1)) { LookScreen(Look(mode = LookMode.Light, wallpaper = true), Place.Sea, false, true, LookActions()) }
}
