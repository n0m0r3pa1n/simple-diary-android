package com.nmp90.mysimplediary.notes.impl.ui

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import org.junit.Test

class RescueScreenPictureTest : PictureTest() {
    @Test fun rescue() = picture("rescue") { RescueScreen(RescueState(saved = RescueState.Saved.Yes), {}, {}) }
    @Test fun `without space, trying`() = picture("rescue-no-space", Views.take(1)) { RescueScreen(RescueState(Outcome.Reason.NoSpace, trying = true), {}, {}) }
}
