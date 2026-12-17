package com.nmp90.mysimplediary.applock.impl.ui

import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import org.junit.Test

class LockScreenPictureTest : PictureTest() {
    @Test fun locked() = picture("lock") { LockScreen("hills", null, {}, null) }
    @Test fun proving() = picture("lock-proving", Views.take(1)) { LockScreen("sea", "Too many attempts", {}, {}) }
}
