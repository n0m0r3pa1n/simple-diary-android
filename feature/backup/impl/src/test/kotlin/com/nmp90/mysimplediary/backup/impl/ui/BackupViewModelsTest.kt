package com.nmp90.mysimplediary.backup.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.backup.impl.Eight
import com.nmp90.mysimplediary.backup.impl.FakeBackup
import com.nmp90.mysimplediary.backup.impl.FakeDrive
import com.nmp90.mysimplediary.backup.impl.Three
import com.nmp90.mysimplediary.backup.impl.domain.Passwords
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Outcome.Reason
import com.nmp90.mysimplediary.drive.Door
import com.nmp90.mysimplediary.plus.api.FakePlus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class BackupViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val drive = FakeDrive(); private val plus = FakePlus(true)
    private fun open(b: FakeBackup) = BackupViewModel(b, drive, plus, FakeClock(), CoroutineScope(main.dispatcher)); private suspend fun BackupViewModel.now() = page.first { it != null }!!
    private fun run(test: suspend () -> Unit) = runBlocking { test() }

    @Test fun `password, words, and it is on`() = run { val b = FakeBackup(); val m = open(b); assertThat(m.now().step).isEqualTo(Step.Password); m.password("дълга парола", null); m.now().run { assertThat(step).isEqualTo(Step.Words); assertThat(words).isEqualTo(Eight) }; assertThat(b.did).isEmpty(); m.turnOn(); assertThat(b.did).containsExactly("on дълга парола"); m.now().run { assertThat(step).isEqualTo(Step.Home); assertThat(last!!.hour).isEqualTo(21); assertThat(failed).isNull() } }
    @Test fun `copies from another phone are not lost by mistake`() = run { val b = FakeBackup(there = Three); val m = open(b); m.password("дълга парола", null); assertThat(m.now().step).isEqualTo(Step.Found); assertThat(m.now().copies).hasSize(3); assertThat(m.back()).isTrue(); assertThat(m.now().step).isEqualTo(Step.Password); m.password("дълга парола", null); m.startOver(); assertThat(m.now().step).isEqualTo(Step.Words) }
    @Test fun `a closed door is said and nothing begins`() = run { val b = FakeBackup(); val m = open(b); for (r in listOf(Reason.NotAllowed, Reason.NoConnection)) { drive.door = Door.Closed(r); m.password("дълга парола", null); m.now().run { assertThat(failed).isEqualTo(r); assertThat(step).isEqualTo(Step.Password); assertThat(busy).isFalse() } }; drive.door = Door.Open; b.trouble = Reason.NoSpace; m.password("x", null); assertThat(m.now().failed).isEqualTo(Reason.NoSpace) }
    @Test fun `a broken connection is mended`() = run { val b = FakeBackup(on = true); val m = open(b); b.trouble = Reason.NotAllowed; m.send(); assertThat(m.now().failed).isEqualTo(Reason.NotAllowed); assertThat(m.now().backup.problem).isEqualTo(Reason.NotAllowed); b.trouble = null; m.connectAgain(null); m.now().run { assertThat(failed).isNull(); assertThat(backup.problem).isNull() } }
    @Test fun `earlier copies, a new password, new words and turning off`() = run {
        val b = FakeBackup(on = true, there = Three); val m = open(b); m.copies(); assertThat(m.now().copies).hasSize(3); m.bringBack(Three[1]); assertThat(m.now().done).isTrue(); m.back(); m.go(Step.Keys); assertThat(m.now().words).isEqualTo(Eight); m.go(Step.NewPassword); m.change("нова парола 1"); m.now().run { assertThat(step).isEqualTo(Step.Keys); assertThat(done).isTrue() }; m.go(Step.NewWords); m.changeWords(); m.wifiOnly(false); assertThat(m.now().backup.wifiOnly).isFalse()
        assertThat(m.back()).isTrue(); assertThat(m.back()).isFalse(); b.trouble = Reason.NoConnection; m.turnOff(); assertThat(m.now().step).isEqualTo(Step.Home); b.trouble = null; m.turnOff(); assertThat(m.now().step).isEqualTo(Step.Password); assertThat(b.did).containsExactly("bring copy-1", "change нова парола 1 null", "change null 8", "wifi false", "off", "off").inOrder()
    }
    @Test fun `bringing a diary back`() = run {
        val b = FakeBackup(there = Three); val m = RestoreViewModel(b, drive, FakeClock()); drive.door = Door.Closed(Reason.NotAllowed); m.look(null); assertThat(m.state.value.failed).isEqualTo(Reason.NotAllowed); drive.door = Door.Open; b.trouble = Reason.NoConnection; m.look(null); assertThat(m.state.value.failed).isEqualTo(Reason.NoConnection); b.trouble = null; m.look(null); m.state.value.run { assertThat(failed).isNull(); assertThat(chosen).isEqualTo("copy-0") }
        m.choose(Three[2]); m.bring("грешна"); m.state.value.run { assertThat(wrong).isTrue(); assertThat(entries).isNull(); assertThat(busy).isFalse() }; b.trouble = Reason.Damaged; m.bring(b.secret); m.state.value.run { assertThat(wrong).isFalse(); assertThat(failed).isEqualTo(Reason.Damaged) }; b.trouble = null; m.bring(Eight.joinToString(" ")); assertThat(m.state.value.entries).isEqualTo(212)
    }
    @Test fun `a password has ten letters`() { assertThat(Passwords.goodEnough("123456789")).isFalse(); assertThat(Passwords.goodEnough("   1234567   ")).isFalse(); assertThat(Passwords.goodEnough("парола1234")).isTrue() }
}
