package com.nmp90.mysimplediary.ondeviceai

import kotlinx.coroutines.flow.Flow
import java.io.File

/** Turns a text into numbers that are close to those of another text with a close meaning. It cannot write. */
interface Reader : AutoCloseable {
    /** A vector of length one. */
    suspend fun read(text: String): FloatArray
}

/** Writes an answer from what it is given and nothing else. It remembers nothing between two calls. */
interface Writer : AutoCloseable {
    /** Piece by piece. It stops as soon as nobody collects. */
    fun write(rules: String, text: String): Flow<String>
}

/** Starts a model. It takes seconds and a lot of memory, so whoever starts one also closes it. Null when this phone cannot run it. */
interface Engines {
    suspend fun reader(model: File): Reader?
    suspend fun writer(model: File): Writer?
}
