package com.nmp90.mysimplediary.plus.impl.ui

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.plus.impl.data.NobodyHasPlus
import com.nmp90.mysimplediary.testing.PictureTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class PlusSheetPictureTest : PictureTest() {
    @Test fun plus() = picture("plus-place") { PlusSheet(Wanted.Place) {} }
    @Test fun `nobody has it yet`() = runTest { assertThat(NobodyHasPlus().active.first()).isFalse() }
}
