package com.nmp90.mysimplediary.photos.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.base.MainDispatcherRule
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.photos.api.FakePhotos
import com.nmp90.mysimplediary.photos.api.ui.AddPhotoKey
import com.nmp90.mysimplediary.photos.impl.domain.Camera
import com.nmp90.mysimplediary.photos.impl.domain.Size
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class AddPhotoSheetPictureTest : PictureTest() {
    @Composable private fun Sheet(state: AddPhotoState) = Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) { AddPhotoSheet(state, true, {}, {}) }
    @Test fun add() = picture("add-photo") { Sheet(AddPhotoState()) }
    @Test fun `no room`() = picture("add-photo-failed", Views.take(1)) { Sheet(AddPhotoState(failed = Outcome.Reason.NoSpace)) }
}

class AddPhotoViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val photos = FakePhotos(); private var cleared = 0
    private val model = AddPhotoViewModel(AddPhotoKey("here"), photos, object : Camera { override val there = false; override fun film() = "content://film"; override fun clear() { cleared++ } })

    @Test fun `what is chosen is handed to its place`() = runBlocking<Unit> { var done = 0; assertThat(model.canTake).isFalse(); model.add(model.film()) { done++ }; assertThat(done).isEqualTo(1); assertThat(photos.added).containsExactly("content://film"); assertThat(photos.chosenFor("here").first()).isEqualTo("p1"); assertThat(cleared).isEqualTo(1) }
    @Test fun `what cannot be added is said and can be tried again`() { var done = 0; photos.next = Outcome.Failed(Outcome.Reason.NoSpace); model.add("x") { done++ }; assertThat(model.state.value).isEqualTo(AddPhotoState(failed = Outcome.Reason.NoSpace)); photos.next = Outcome.Done("p2"); model.add("x") { done++ }; assertThat(done).isEqualTo(1) }
    @Test fun `sizes`() { assertThat(Size.fit(4000, 3000)).isEqualTo(2048 to 1536); assertThat(Size.fit(3000, 4000)).isEqualTo(1536 to 2048); assertThat(Size.fit(20_000, 3)).isEqualTo(2048 to 1); assertThat(Size.fit(100, 50)).isEqualTo(100 to 50); assertThat(listOf(2048, 4095, 4096, 12_000).map { Size.sample(it, 10) }).containsExactly(1, 1, 2, 4).inOrder() }
}
