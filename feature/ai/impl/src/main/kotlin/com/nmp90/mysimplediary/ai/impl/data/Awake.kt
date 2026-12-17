package com.nmp90.mysimplediary.ai.impl.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A model that is started when somebody needs it and closed when nobody has for [after]. A started one takes gigabytes. One at a time uses it. */
class Awake<T : AutoCloseable>(private val scope: CoroutineScope, private val after: Duration = 45.seconds, private val start: suspend () -> T?) {
    private val one = Mutex(); private var now: T? = null; private var bed: Job? = null

    /** Null when it could not be started. */
    suspend fun <R> use(work: suspend (T) -> R): R? = one.withLock {
        bed?.cancel(); try { (now ?: start().also { now = it })?.let { work(it) } } finally { bed = scope.launch { delay(after); sleep() } }
    }
    suspend fun sleep() = one.withLock { withContext(NonCancellable) { now?.close(); now = null } }
}
