package com.nmp90.mysimplediary.app

import android.content.Context
import com.nmp90.mysimplediary.ai.impl.data.ThisPhone
import com.nmp90.mysimplediary.ai.impl.domain.Helper
import com.nmp90.mysimplediary.ai.impl.domain.PhoneFacts
import com.nmp90.mysimplediary.ondeviceai.Engines
import com.nmp90.mysimplediary.ondeviceai.Reader
import com.nmp90.mysimplediary.ondeviceai.Weights
import com.nmp90.mysimplediary.ondeviceai.Writer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
import java.security.MessageDigest

/** Models that know a few words and answer at once. Their files are three megabytes that the tests serve from a port of the same phone, so that bringing them is as real as it can be. */
class TestEngines : Engines {
    override suspend fun reader(model: File): Reader? = if (!whole(model)) null else object : Reader {
        override suspend fun read(text: String): FloatArray { val words = text.substringAfter("query: ").substringAfter("text: ").lowercase(); val about = MEANINGS.indexOfFirst { m -> m.any { it in words } }; return FloatArray(256).also { it[if (about >= 0) about else 10 + Math.floorMod(words.hashCode(), 240)] = 1f } }
        override fun close() = Unit
    }
    override suspend fun writer(model: File): Writer? = if (!whole(model)) null else object : Writer {
        override fun write(rules: String, text: String): Flow<String> = flow { given += text; val entries = Regex("\\]\\n(.+)").findAll(text).map { it.groupValues[1] }.toList(); emit("You wrote ${entries.size} ${if (entries.size == 1) "entry" else "entries"}."); for (e in entries) { delay(150); emit(" $e") } }
        override fun close() = Unit
    }
    private fun whole(f: File) = f.length() == BYTES.toLong()

    companion object {
        const val BYTES = 3_000_000
        private val MEANINGS = listOf(listOf("worried", "checking my phone", "lay awake"), listOf("hungry", "soup", "pancakes"))
        /** Everything the writer was ever given, to see what it was not. */
        val given = ArrayList<String>()
        private val sum by lazy { MessageDigest.getInstance("SHA-256").digest(ByteArray(BYTES) { (it * 31 % 251).toByte() }).joinToString("") { "%02x".format(it) } }
        fun weights(h: Helper) = Weights(h.model.name, "http://127.0.0.1:18765/${h.model.name}", BYTES.toLong(), sum)
    }
}

/** With memory enough for everything, whatever the emulator has. */
class TestPhone(context: Context) : PhoneFacts { private val real = ThisPhone(context); override val memory = 12_000_000_000L; override val known = true; override val hot = false; override val language get() = real.language }
