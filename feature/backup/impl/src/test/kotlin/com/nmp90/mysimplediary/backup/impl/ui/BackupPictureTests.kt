package com.nmp90.mysimplediary.backup.impl.ui

import com.nmp90.mysimplediary.backup.impl.Eight
import com.nmp90.mysimplediary.backup.impl.Three
import com.nmp90.mysimplediary.backup.impl.domain.BackupState
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Test

private val monday = LocalDate(2026, 12, 14)
private val shown = Three.map { Shown(it, it.made.toLocalDateTime(TimeZone.of("Europe/Sofia"))) }

class BackupScreenPictureTest : PictureTest() {
    private val home = BackupPage(Step.Home, BackupState(true, Three[0]), shown[0].at, monday, true, Eight)
    private fun shot(name: String, page: BackupPage, views: Int = 1) = picture(name, if (views == 1) Views.take(1) else if (views == 3) listOf(Views[0], Views[2], Views.last()) else Views) { BackupScreen(page, BackupActions()) }
    @Test fun password() = shot("backup-password", home.copy(step = Step.Password, backup = BackupState()), 3)
    @Test fun `with plus`() = shot("backup-plus", home.copy(step = Step.Password, backup = BackupState(), plus = false))
    @Test fun words() = shot("backup-words", home.copy(step = Step.Words), 3)
    @Test fun found() = shot("backup-found", home.copy(step = Step.Found, copies = shown))
    @Test fun home() = shot("backup", home, 7)
    @Test fun broken() = shot("backup-broken", home.copy(backup = home.backup.copy(problem = Outcome.Reason.NotAllowed)), 3)
    @Test fun `without plus any more`() = shot("backup-over", home.copy(plus = false))
    @Test fun copies() = shot("backup-copies", home.copy(step = Step.Copies, copies = shown))
    @Test fun keys() = shot("backup-keys", home.copy(step = Step.Keys))
}

class RestoreScreenPictureTest : PictureTest() {
    private val found = RestoreState(monday, shown, "copy-0")
    @Test fun start() = picture("restore-start", Views.take(1)) { RestoreScreen(RestoreState(monday), {}, {}, {}, {}, {}) }
    @Test fun found() = picture("restore") { RestoreScreen(found, {}, {}, {}, {}, {}) }
    @Test fun wrong() = picture("restore-wrong", Views.take(1)) { RestoreScreen(found.copy(wrong = true), {}, {}, {}, {}, {}) }
    @Test fun done() = picture("restore-done", Views.take(1)) { RestoreScreen(found.copy(entries = 214), {}, {}, {}, {}, {}) }
}
