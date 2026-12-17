package com.nmp90.mysimplediary.backup.impl.data

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

/**
 * Locks files with AES-256-GCM: whoever has them can neither read them nor change a letter unnoticed.
 *
 * The key is random. It is itself locked twice, once with the password and once with the eight words, and lies beside the copies in that form.
 * So a new password does not mean sending everything again.
 */
internal object Sealing {
    private val MARK = "DIARY1".encodeToByteArray()
    private const val NONCE = 12; private const val TAG = 16
    private val random = SecureRandom()
    fun bytes(n: Int) = ByteArray(n).also(random::nextBytes)

    /** The [name] is locked in too, so that one file cannot be put in the place of another. */
    fun seal(key: ByteArray, name: String, open: ByteArray): ByteArray { val nonce = bytes(NONCE); return MARK + nonce + gcm(Cipher.ENCRYPT_MODE, key, nonce, name.encodeToByteArray(), open) }
    /** Null when the key is another, or when the file has been changed or cut. */
    fun open(key: ByteArray, name: String, sealed: ByteArray): ByteArray? {
        if (sealed.size < MARK.size + NONCE + TAG || !sealed.copyOf(MARK.size).contentEquals(MARK)) return null
        return try { gcm(Cipher.DECRYPT_MODE, key, sealed.copyOfRange(MARK.size, MARK.size + NONCE), name.encodeToByteArray(), sealed.copyOfRange(MARK.size + NONCE, sealed.size)) } catch (_: GeneralSecurityException) { null }
    }
    fun gcm(mode: Int, key: ByteArray, nonce: ByteArray, about: ByteArray, text: ByteArray): ByteArray = Cipher.getInstance("AES/GCM/NoPadding").run { init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG * 8, nonce)); updateAAD(about); doFinal(text) }

    /**
     * PBKDF2 with HMAC-SHA256, 32 bytes. Written out, because Android 7 does not have it, and others do not agree on how letters outside English become bytes.
     */
    fun stretch(secret: ByteArray, salt: ByteArray, rounds: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(if (secret.isEmpty()) ByteArray(1) else secret, "HmacSHA256")) }
        mac.update(salt); var u = mac.doFinal(byteArrayOf(0, 0, 0, 1)); val out = u.copyOf()
        repeat(rounds - 1) { u = mac.doFinal(u); for (i in out.indices) out[i] = (out[i].toInt() xor u[i].toInt()).toByte() }
        return out
    }
}

/** The key, locked with one secret. */
@Serializable internal data class Locked(val salt: String, val rounds: Int, val box: String) {
    fun open(secret: String): ByteArray? = runCatching { Sealing.open(Sealing.stretch(secret.encodeToByteArray(), salt.unbase(), rounds.also { require(it in 1..MOST) }), NAME, box.unbase()) }.getOrNull()
    companion object {
        private const val NAME = "key"; private const val MOST = 5_000_000
        fun of(key: ByteArray, secret: String, rounds: Int): Locked { val salt = Sealing.bytes(16); return Locked(salt.base(), rounds, Sealing.seal(Sealing.stretch(secret.encodeToByteArray(), salt, rounds), NAME, key).base()) }
        private fun ByteArray.base() = Base64.encode(this)
        private fun String.unbase() = Base64.decode(this)
    }
}

/** What lies beside the copies: the same key twice, behind two doors. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable internal data class KeyFile(@EncodeDefault val version: Int = 1, val password: Locked, val words: Locked) {
    fun write(): ByteArray = Json.encodeToString(serializer(), this).encodeToByteArray()
    /** One field on the screen takes both, so both doors are tried. */
    fun open(secret: String): ByteArray? { val w = words(secret); return (if (w.split(' ').size == WORDS) words.open(w) else null) ?: password.open(password(secret)) }

    companion object {
        const val WORDS = 8
        private val json = Json { ignoreUnknownKeys = true }
        fun read(bytes: ByteArray): KeyFile? = runCatching { json.decodeFromString(serializer(), bytes.decodeToString()) }.getOrNull()
        fun of(key: ByteArray, password: String, words: List<String>, rounds: Int) = KeyFile(password = Locked.of(key, password(password), rounds), words = Locked.of(key, words(words.joinToString(" ")), rounds))
        /** The same letters may be written in two ways inside a phone; here there is one. */
        fun password(typed: String): String = Normalizer.normalize(typed.trim(), Normalizer.Form.NFC)
        /** As people copy them from paper: with capitals, commas, numbers or new lines. */
        fun words(typed: String): String = Regex("\\p{L}+").findAll(typed.lowercase()).joinToString(" ") { it.value }
    }
}
