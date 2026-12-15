package com.nmp90.mysimplediary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.uitesting.Dressed
import org.junit.Test

class ComponentsPictureTest : PictureTest() {
    @Test fun looks() = picture("components") {
        Column(Modifier.background(Diary.colors.room).fillMaxWidth().padding(16.dp), Arrangement.spacedBy(12.dp)) {
            BackButton({}); SectionTitle("Как изглежда")
            DiaryCard { DiaryRow("Theme", detail = "Sage, light or dark with the system", icon = DiaryIcons.Palette, onClick = {}); DiaryRow("Къде е къщата", detail = "Тихи хълмове", icon = DiaryIcons.Home, divided = true, onClick = {}); DiaryRow("App lock", divided = true, checked = true); DiaryRow("Hide in recent apps", divided = true, checked = false) }
            ChoiceBar(listOf("System", "Light", "Тъмно"), "Light", {}) { it }
            ChoiceDot(true); ChoiceDot(false); MainButton("Continue", {}); MainButton("Продължи", {}, enabled = false)
        }
    }

    @Test fun `everything answers to a press`() {
        val on = mutableStateOf(false); val choice = mutableStateOf("Light"); var opened = 0; var back = 0
        compose.setContent { Dressed { Column { BackButton({ back++ }); DiaryRow("Open", onClick = { opened++ }); DiaryRow("Lock", checked = on.value, onChecked = { on.value = it }); ChoiceBar(listOf("System", "Light"), choice.value, { choice.value = it }) { it } } } }
        compose.onNodeWithContentDescription("Back").performClick(); compose.onNodeWithText("Open").performClick()
        compose.onNodeWithText("Lock").assertIsOff().performClick(); compose.onNodeWithText("Lock").assertIsOn()
        compose.onNodeWithText("System").performClick().assertIsSelected()
        assertThat(listOf(back, opened)).isEqualTo(listOf(1, 1))
    }
}
