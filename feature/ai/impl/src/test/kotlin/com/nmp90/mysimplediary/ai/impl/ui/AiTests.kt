package com.nmp90.mysimplediary.ai.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.ai.impl.FakeHelpers
import com.nmp90.mysimplediary.ai.impl.FakeStill
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.HelperState
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.plus.api.FakePlus
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

private fun state(m: HelperState, a: HelperState, plus: Boolean = false, left: Int = 0) = AiState(listOf(HelperLine(Helper.Meaning, m, Helper.Meaning.model.bytes), HelperLine(Helper.Answers, a, Helper.Answers.model.bytes)), plus, left)

class AiScreenPictureTest : PictureTest() {
    private fun shot(name: String, s: AiState) = picture(name, Views.take(1)) { AiScreen(s, AiActions()) }
    @Test fun one() = picture("ai") { AiScreen(state(HelperState.On, HelperState.Off()), AiActions()) }
    @Test fun coming() = shot("ai-coming", state(HelperState.Coming(.42f), HelperState.Waiting(.1f), true))
    @Test fun reading() = shot("ai-reading", state(HelperState.On, HelperState.Checking, true, 120))
    @Test fun failed() = shot("ai-failed", state(HelperState.Off(failed = Outcome.Reason.Damaged), HelperState.Off(.3f, Outcome.Reason.NoSpace), true))
    @Test fun unfit() = shot("ai-unfit", state(HelperState.Unfit(HelperState.Why.Phone), HelperState.Unfit(HelperState.Why.Language, here = true)))
}
class RemoveSheetPictureTest : PictureTest() { @Test fun remove() = picture("ai-remove", Views.take(1)) { RemoveSheet(HelperLine(Helper.Answers, HelperState.On, Helper.Answers.model.bytes), {}) {} } }

class AiViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val helpers = FakeHelpers(); private val plus = FakePlus(false); private val still = FakeStill(); private val m by lazy { AiViewModel(helpers, plus, still) { it.model } }
    @Test fun `gigabytes come only to those who can use them`() { var more = 0; m.bring(Helper.Meaning) { more++ }; m.bring(Helper.Answers) { more++ }; assertThat(helpers.told).containsExactly("bring Meaning"); assertThat(more).isEqualTo(1); plus.active.value = true; m.bring(Helper.Answers) { more++ }; assertThat(helpers.told).containsExactly("bring Meaning", "bring Answers"); assertThat(more).isEqualTo(1) }
    @Test fun `it shows how far each is`() = runBlocking<Unit> { still.left.value = 7; m.state.first { it != null }!!.run { assertThat(lines.map { it.helper }).containsExactly(Helper.Meaning, Helper.Answers).inOrder(); assertThat(left).isEqualTo(7); assertThat(lines[0].bytes).isEqualTo(164_626_432) }; m.stop(Helper.Meaning); m.remove(Helper.Meaning); assertThat(helpers.told).containsExactly("stop Meaning", "remove Meaning").inOrder() }
}
