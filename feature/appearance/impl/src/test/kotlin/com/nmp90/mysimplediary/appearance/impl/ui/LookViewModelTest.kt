package com.nmp90.mysimplediary.appearance.impl.ui

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.FakeAppearance
import com.nmp90.mysimplediary.appearance.api.FakeHouse
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.appearance.impl.R
import com.nmp90.mysimplediary.appearance.impl.di.describe
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Words
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class LookViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val appearance = FakeAppearance(chosen = false)
    private val model by lazy { LookViewModel(appearance, FakeHouse()) }

    @Test fun `each choice changes only its own part`() = runTest {
        model.look.test {
            assertThat(expectMostRecentItem()).isEqualTo(Look())
            model.mode(LookMode.Dark); assertThat(awaitItem()).isEqualTo(Look(mode = LookMode.Dark))
            model.wallpaper(true); assertThat(awaitItem()).isEqualTo(Look(mode = LookMode.Dark, wallpaper = true))
            model.palette(LookPalette.Rose); assertThat(awaitItem()).isEqualTo(Look(LookPalette.Rose, LookMode.Dark))
        }
    }
    @Test fun `continue ends the first choice`() { model.finish(); assertThat(appearance.chosen.value).isTrue() }
    @Test fun `the settings tell the choice in words`() {
        assertThat(describe(Look())).isEqualTo(Words.Res(R.string.look_now_system, listOf(Words.Res(R.string.look_sage))))
        assertThat(describe(Look(LookPalette.Rose, LookMode.Dark))).isEqualTo(Words.Res(R.string.look_now_dark, listOf(Words.Res(R.string.look_rose))))
        assertThat(describe(Look(LookPalette.Rose, LookMode.Light, true))).isEqualTo(Words.Res(R.string.look_now_light, listOf(Words.Res(R.string.look_wallpaper_colors))))
    }
}
