package com.nmp90.mysimplediary.preferences

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StoredPreferencesTest {
    private enum class Look(val id: String) { Sage("sage"), Rose("rose") }
    @get:Rule val folder = TemporaryFolder()
    private val look = Preference.choice("look", Look.Sage, Look.entries, Look::id)

    /** Opens the file, uses it and closes it again, like one run of the app. */
    private suspend fun <T> run(file: File, use: suspend (Preferences) -> T): T { val job = Job(); try { return use(StoredPreferences(file, CoroutineScope(job))) } finally { job.cancelAndJoin() } }
    private fun file() = File(folder.root, "settings.preferences_pb")

    @Test fun `starts from the defaults`() = runTest { run(file()) { assertThat(it.watch(look).first()).isEqualTo(Look.Sage); assertThat(it.watch(Preference.switch("on", true)).first()).isTrue() } }

    @Test fun `every kind survives a restart`() = runTest {
        val on = Preference.switch("on", false); val size = Preference.number("size", 17); val name = Preference.text("name", ""); val tags = Preference.texts("tags")
        run(file()) { it.set(look, Look.Rose); it.set(on, true); it.set(size, 20); it.set(name, "Къща"); it.set(tags, setOf("#море", "#walk")) }
        run(file()) {
            assertThat(it.watch(look).first()).isEqualTo(Look.Rose); assertThat(it.watch(on).first()).isTrue(); assertThat(it.watch(size).first()).isEqualTo(20)
            assertThat(it.watch(name).first()).isEqualTo("Къща"); assertThat(it.watch(tags).first()).containsExactly("#море", "#walk")
        }
    }

    @Test fun `all that was chosen is taken out and put where nothing is chosen yet`() = runTest {
        val on = Preference.switch("on", false); val size = Preference.number("size", 17); val name = Preference.text("name", ""); val tags = Preference.texts("tags"); val none = Preference.texts("none", setOf("x"))
        val saved = run(file()) { it.set(look, Look.Rose); it.set(on, true); it.set(size, 20); it.set(name, "bКъща"); it.set(tags, setOf("#море", "#walk")); it.set(none, emptySet()); it.all() }; assertThat(saved).hasSize(6)
        run(File(folder.root, "other.preferences_pb")) { it.set(size, 14); it.fill(saved + mapOf("broken" to "nабв", "" to "", "strange" to "?x")); assertThat(it.watch(size).first()).isEqualTo(14); assertThat(it.watch(look).first()).isEqualTo(Look.Rose); assertThat(it.watch(on).first()).isTrue(); assertThat(it.watch(name).first()).isEqualTo("bКъща"); assertThat(it.watch(tags).first()).containsExactly("#море", "#walk"); assertThat(it.watch(none).first()).isEmpty(); assertThat(it.all().keys).doesNotContain("broken") }
    }

    @Test fun `a value nobody knows reads as the default`() = runTest {
        run(file()) { it.set(Preference.text("look", ""), "lavender"); it.set(Preference.text("size", ""), "big") }
        run(file()) { assertThat(it.watch(look).first()).isEqualTo(Look.Sage); assertThat(it.watch(Preference.number("size", 17)).first()).isEqualTo(17) }
    }

    @Test fun `a damaged file starts over`() = runTest { file().writeBytes(ByteArray(64) { -1 }); run(file()) { assertThat(it.watch(look).first()).isEqualTo(Look.Sage); it.set(look, Look.Rose); assertThat(it.watch(look).first()).isEqualTo(Look.Rose) } }

    @Test fun `watching tells of changes to this setting only`() = runTest {
        run(file()) { p -> p.watch(look).test { assertThat(awaitItem()).isEqualTo(Look.Sage); p.set(Preference.switch("on", false), true); p.set(look, Look.Rose); assertThat(awaitItem()).isEqualTo(Look.Rose); cancelAndIgnoreRemainingEvents() } }
    }
}
