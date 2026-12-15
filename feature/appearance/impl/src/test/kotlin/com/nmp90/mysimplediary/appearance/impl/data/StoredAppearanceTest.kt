package com.nmp90.mysimplediary.appearance.impl.data

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.appearance.api.domain.Look
import com.nmp90.mysimplediary.appearance.api.domain.LookMode
import com.nmp90.mysimplediary.appearance.api.domain.LookPalette
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import com.nmp90.mysimplediary.preferences.Preference
import com.nmp90.mysimplediary.preferences.Preferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoredAppearanceTest {
    private val preferences = InMemoryPreferences()
    private val appearance = StoredAppearance(preferences)

    @Test fun `starts in Sage with the system and asks once`() = runTest { assertThat(appearance.look.first()).isEqualTo(Look()); assertThat(appearance.chosen.first()).isFalse(); appearance.finishChoosing(); assertThat(appearance.chosen.first()).isTrue() }
    @Test fun `keeps every part of the choice`() = runTest { val look = Look(LookPalette.Rose, LookMode.Dark, true); appearance.change { look }; assertThat(StoredAppearance(preferences).look.first()).isEqualTo(look) }

    @Test fun `the words on the phone never change`() = runTest {
        appearance.change { Look(LookPalette.Rose, LookMode.Light, true) }; appearance.finishChoosing()
        assertThat(preferences.watch(Preference.text("look.palette", "")).first()).isEqualTo("rose"); assertThat(preferences.watch(Preference.text("look.mode", "")).first()).isEqualTo("light")
        assertThat(preferences.watch(Preference.switch("look.wallpaper", false)).first()).isTrue(); assertThat(preferences.watch(Preference.switch("look.chosen", false)).first()).isTrue()
    }

    @Test fun `a choice is kept when the person leaves right after the tap`() = runTest {
        val slow = StoredAppearance(object : Preferences by preferences { override suspend fun <T : Any> set(preference: Preference<T>, value: T) { delay(50); preferences.set(preference, value) } })
        val screen = launch { slow.change { it.copy(palette = LookPalette.Rose) } }
        runCurrent(); screen.cancel(); screen.join()
        assertThat(appearance.look.first().palette).isEqualTo(LookPalette.Rose)
    }
}
