package com.nmp90.mysimplediary.applock.impl.domain

import com.nmp90.mysimplediary.applock.api.domain.AppLock
import com.nmp90.mysimplediary.base.DiaryClock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What the phone itself can ask: a finger, a face or its PIN. The diary has no password of its own that could be forgotten. */
interface PhoneLock { val there: Boolean }

interface LockChoice : AppLock { suspend fun set(on: Boolean); suspend fun hide(on: Boolean) }

/** Remembers whether the person has shown who they are. It begins closed each time the app starts. */
@Inject @SingleIn(AppScope::class)
class Guard(private val choice: LockChoice, private val phone: PhoneLock, private val clock: DiaryClock) {
    enum class Door { Open, Closed, /** The lock is being switched on, and the person proves first that they can open it. */ Proving }
    private val shown = MutableStateFlow(false); private val proving = MutableStateFlow(false); private var left: Instant? = null

    val door: Flow<Door> = combine(choice.on, shown, proving) { on, open, proof -> when { proof -> Door.Proving; on && !open && phone.there -> Door.Closed; else -> Door.Open } }.distinctUntilChanged()

    fun leaves() { left = clock.now() }
    /** Someone who only took a photo or answered a message is not asked again. */
    fun comes() { val away = left?.let { clock.now() - it }; left = null; if (away != null && (away >= PATIENCE || away < Duration.ZERO)) shown.value = false }

    /** False when the phone has no lock of its own to ask with. */
    fun prove(): Boolean { if (!phone.there) return false; proving.value = true; return true }
    suspend fun opened() { if (proving.value) { choice.set(true); choice.hide(true) }; shown.value = true; proving.value = false }
    fun gaveUp() { proving.value = false }

    companion object { val PATIENCE = 1.minutes }
}
