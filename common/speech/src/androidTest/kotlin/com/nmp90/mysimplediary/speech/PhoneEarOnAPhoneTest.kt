package com.nmp90.mysimplediary.speech

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Test

/** With the speech service that this phone really has. Words are not tried here: they need a voice. */
class PhoneEarOnAPhoneTest {
    private val ear = PhoneEar(ApplicationProvider.getApplicationContext<Context>())
    @Test fun itKnowsWhereALanguageIsHeard() = runBlocking<Unit> { for (l in listOf("bg-BG", "en-US")) assertThat(ear.hears(l)).isIn(Hearing.entries) }
    @Test fun withoutPermissionItEndsAndSaysWhy() = runBlocking<Unit> { val heard = withTimeoutOrNull(15_000) { ear.listen("en-US").toList() }; assertThat(heard).isNotNull(); assertThat(heard!!.last()).isInstanceOf(Heard.Ended::class.java); assertThat(heard.filterIsInstance<Heard.Surely>()).isEmpty() }
}
