package com.nmp90.mysimplediary.applock.impl.domain

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.applock.impl.data.StoredLock
import com.nmp90.mysimplediary.applock.impl.domain.Guard.Door
import com.nmp90.mysimplediary.base.FakeClock
import com.nmp90.mysimplediary.preferences.InMemoryPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

class GuardTest {
    private val clock = FakeClock(); private val choice = StoredLock(InMemoryPreferences()); private var phoneLock = true
    private fun guard() = Guard(choice, object : PhoneLock { override val there get() = phoneLock }, clock)
    private fun test(body: suspend () -> Unit) = runBlocking { body() }

    @Test fun `without a lock the door is open`() = test { assertThat(guard().door.first()).isEqualTo(Door.Open) }
    @Test fun `it is closed each time the app starts and opens once`() = test { choice.set(true); val g = guard(); assertThat(g.door.first()).isEqualTo(Door.Closed); g.opened(); assertThat(g.door.first()).isEqualTo(Door.Open); assertThat(guard().door.first()).isEqualTo(Door.Closed) }
    @Test fun `a short walk away is forgiven and a long one is not`() = test { choice.set(true); val g = guard(); g.opened(); g.leaves(); clock.advance(59.seconds); g.comes(); assertThat(g.door.first()).isEqualTo(Door.Open); g.leaves(); clock.advance(60.seconds); g.comes(); assertThat(g.door.first()).isEqualTo(Door.Closed) }
    @Test fun `turning the clock back does not keep it open`() = test { choice.set(true); val g = guard(); g.opened(); g.leaves(); clock.advance((-2).hours); g.comes(); assertThat(g.door.first()).isEqualTo(Door.Closed) }
    @Test fun `it is switched on only by someone who can open it`() = test { val g = guard(); assertThat(g.prove()).isTrue(); assertThat(g.door.first()).isEqualTo(Door.Proving); assertThat(choice.on.first()).isFalse(); g.gaveUp(); assertThat(g.door.first()).isEqualTo(Door.Open); g.prove(); g.opened(); assertThat(choice.on.first()).isTrue(); assertThat(choice.hidden.first()).isTrue(); assertThat(g.door.first()).isEqualTo(Door.Open) }
    @Test fun `a phone without a lock cannot ask, and nobody is shut out when theirs is taken off`() = test { phoneLock = false; val g = guard(); assertThat(g.prove()).isFalse(); choice.set(true); assertThat(g.door.first()).isEqualTo(Door.Open) }
}
