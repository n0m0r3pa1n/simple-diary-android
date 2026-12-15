package com.nmp90.mysimplediary.e2e

import org.junit.Rule
import org.junit.Test

/**
 * Scenario 1 in docs/IMPLEMENTATION.md. In phase 0 it proves that the new app installs over the old one and opens.
 * From phase 1 on it also checks that every old note is there.
 */
class UpgradeTest {
    @get:Rule val phone = Phone()

    @Test fun theNewAppInstallsOverTheOldOne() {
        phone.shell("pm uninstall $APP"); phone.install("old-app-1.5.apk"); phone.open(); phone.see("Your new note here in Markdown"); phone.stop()
        // The new package is put there by the runner, see e2e/run.sh.
        phone.shell("pm install -r /data/local/tmp/diary-new.apk").let { check("Success" in it) { it } }
        phone.open(); phone.see("Choose your look"); phone.press("Continue"); phone.see("Theme")
    }
}
