package com.nmp90.mysimplediary.art

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.ui.Diary
import org.junit.Test
import org.robolectric.annotation.Config

class ArtPictureTest : PictureTest() {
    private val looks = Views.take(4)

    @Test fun characters() = picture("characters", looks.take(1) + looks[2], accessible = false) { Column { for (c in Character.entries) Row { for (l in Level.entries) Face(c, l, size = 70.dp) } } }
    @Test fun tints() = picture("tints", looks.take(1), accessible = false) { Column { for (c in Character.entries) Row { for (t in 0 until TINTS) Face(c, Level.Good, tint = t, size = 70.dp) } } }
    @Test fun places() = picture("places", looks, accessible = false) { FlowRow(maxItemsInEachRow = 2, verticalArrangement = Arrangement.spacedBy(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (p in Place.entries) HouseAt(p, Modifier.size(190.dp, 156.dp)) } }

    @Test @Config(qualifiers = "w600dp-h1400dp-320dpi") fun scenes() = picture("scenes", looks, accessible = false) { FlowRow(maxItemsInEachRow = 6, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { for (s in Scene.entries) Corner(s, Modifier.size(96.dp, 208.dp).background(Diary.colors.room)) } }

    @Test fun `every drawing can be read in every look`() {
        val shelf = ArtShelf(ApplicationProvider.getApplicationContext())
        for (c in Character.entries) for (l in Level.entries) for (t in 0 until TINTS) assertThat(shelf.face(c, l, t).width).isEqualTo(72f)
        for (dark in listOf(false, true)) for (rose in listOf(false, true)) { for (p in Place.entries) assertThat(shelf.place(p, dark, rose).width).isEqualTo(390f); for (s in Scene.entries) assertThat(shelf.scene(s, dark, rose).width).isEqualTo(390f) }
        assertThat(shelf.face(Character.Cat, Level.Good, 99)).isNotNull()
    }
}
