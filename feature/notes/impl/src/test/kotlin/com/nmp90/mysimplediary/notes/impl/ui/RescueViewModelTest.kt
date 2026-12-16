package com.nmp90.mysimplediary.notes.impl.ui

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening
import com.nmp90.mysimplediary.notes.api.domain.DiaryOpening.State
import com.nmp90.mysimplediary.notes.impl.domain.OutFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class RescueViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val written = HashMap<String, String>()
    private var next: State = State.Failed(Outcome.Reason.NoSpace); private var notes: Outcome<String> = Outcome.Done("## 2019\n\nx"); private var disk: Outcome<Unit> = Outcome.Done(Unit)
    private val opening = object : DiaryOpening { override val state = MutableStateFlow<State>(State.Failed(Outcome.Reason.Damaged)); override suspend fun open() { state.value = next }; override suspend fun oldNotes() = notes }
    private val model by lazy { RescueViewModel(opening, object : OutFile { override suspend fun write(address: String, text: String): Outcome<Unit> { if (disk is Outcome.Done) written[address] = text; return disk } }) }

    @Test fun `tells the reason and tries again`() = runTest { model.state.test { assertThat(expectMostRecentItem().reason).isEqualTo(Outcome.Reason.Damaged); model.tryAgain(); assertThat(expectMostRecentItem()).isEqualTo(RescueState(Outcome.Reason.NoSpace)); next = State.Ready; model.tryAgain(); assertThat(opening.state.value).isEqualTo(State.Ready) } }
    @Test fun `the notes go where the person said`() = runTest { model.state.test { model.save("content://x"); assertThat(expectMostRecentItem().saved).isEqualTo(RescueState.Saved.Yes); assertThat(written).containsExactly("content://x", "## 2019\n\nx") } }
    @Test fun `a changed mind saves nothing`() = runTest { model.state.test { model.save(null); assertThat(expectMostRecentItem().saved).isEqualTo(RescueState.Saved.No); assertThat(written).isEmpty() } }
    @Test fun `a failure is told`() = runTest { model.state.test { disk = Outcome.Failed(Outcome.Reason.NotAllowed); model.save("a"); assertThat(expectMostRecentItem().saved).isEqualTo(RescueState.Saved.Failed); notes = Outcome.Failed(Outcome.Reason.Damaged); disk = Outcome.Done(Unit); model.save("b"); assertThat(written).isEmpty() } }
}
