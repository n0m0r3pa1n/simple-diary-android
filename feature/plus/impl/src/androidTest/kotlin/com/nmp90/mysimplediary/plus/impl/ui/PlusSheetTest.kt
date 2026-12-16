package com.nmp90.mysimplediary.plus.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.uitesting.Dressed
import com.nmp90.mysimplediary.uitesting.View
import com.nmp90.mysimplediary.uitesting.checkAccessible
import org.junit.Rule
import org.junit.Test

class PlusSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun itSaysWhatIsFreeAndCloses() {
        var wanted by mutableStateOf(Wanted.Place); var closed = 0; compose.setContent { Dressed { PlusSheet(wanted) { closed++ } } }
        for ((w, t) in mapOf(Wanted.Place to "Quiet hills", Wanted.Background to "six pictures", Wanted.Font to "Literata")) { wanted = w; compose.onNodeWithText(t, substring = true).assertExists() }
        compose.onNodeWithText("All right").performClick(); assertThat(closed).isEqualTo(1)
    }
    @Test fun largeAndInBulgarian() { compose.setContent { Dressed(View("bg", language = "bg", letters = 2f)) { PlusSheet(Wanted.Font) {} } }; compose.onNodeWithText("Добре").performScrollTo(); compose.checkAccessible() }
}
