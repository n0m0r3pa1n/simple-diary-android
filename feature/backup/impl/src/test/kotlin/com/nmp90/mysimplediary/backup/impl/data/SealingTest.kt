package com.nmp90.mysimplediary.backup.impl.data

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import javax.crypto.Cipher

class SealingTest {
    private fun String.hex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private val key = ByteArray(32) { it.toByte() }

    @Test fun `AES-GCM gives the published answers`() {
        // "The Galois/Counter Mode of Operation", McGrew and Viega, test cases 13, 14 and 16.
        fun gcm(key: String, nonce: String, about: String, text: String) = Sealing.gcm(Cipher.ENCRYPT_MODE, key.hex(), nonce.hex(), about.hex(), text.hex()).hex()
        val zero = "00".repeat(32); assertThat(gcm(zero, "00".repeat(12), "", "")).isEqualTo("530f8afbc74536b9a963b4f1c4cb738b"); assertThat(gcm(zero, "00".repeat(12), "", "00".repeat(16))).isEqualTo("cea7403d4d606b6e074ec5d3baf39d18d0d1c8a799996bf0265b98b5d48ab919")
        assertThat(gcm("feffe9928665731c6d6a8f9467308308feffe9928665731c6d6a8f9467308308", "cafebabefacedbaddecaf888", "feedfacedeadbeeffeedfacedeadbeefabaddad2", "d9313225f88406e5a55909c5aff5269a86a7a9531534f7da2e4c303d8a318a721c3c0c95956809532fcf0e2449a6b525b16aedf5aa0de657ba637b39"))
            .isEqualTo("522dc1f099567d07f47f37a32a84427d643a8cdcbfe5c0c97598a2bd2555d1aa8cb08e48590dbb3da7b08b1056828838c5f61e6393ba7a0abcc9f662" + "76fc6ece0f4e1768cddf8853bb2d551b")
    }
    @Test fun `stretching gives the published answers`() {
        fun s(p: String, salt: String, n: Int) = Sealing.stretch(p.encodeToByteArray(), salt.encodeToByteArray(), n).hex()
        assertThat(s("password", "salt", 1)).isEqualTo("120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b"); assertThat(s("password", "salt", 4096)).isEqualTo("c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a")
        assertThat(s("passwordPASSWORDpassword", "saltSALTsaltSALTsaltSALTsaltSALTsalt", 4096)).startsWith("348c89dbcbd32b2f32d814b8116e84cf2b17347ebc1800181c4e2a1fb8dd53e1")
    }
    @Test fun `what is sealed opens only with its key, its name and unchanged`() {
        val text = "Дневник 🥣".encodeToByteArray(); val sealed = Sealing.seal(key, "a", text); assertThat(Sealing.open(key, "a", sealed)).isEqualTo(text); assertThat(Sealing.seal(key, "a", text)).isNotEqualTo(sealed); assertThat(sealed.decodeToString()).doesNotContain("Дневник")
        assertThat(Sealing.open(key, "b", sealed)).isNull(); assertThat(Sealing.open(ByteArray(32), "a", sealed)).isNull()
        for (i in sealed.indices) assertWithMessage("byte $i").that(Sealing.open(key, "a", sealed.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() })).isNull()
        for (n in listOf(0, 5, 20, sealed.size - 1)) assertWithMessage("cut at $n").that(Sealing.open(key, "a", sealed.copyOf(n))).isNull()
    }
    @Test fun `the key opens with the password or with the words, however they are typed`() {
        val words = listOf("pine", "lamp", "river", "teapot", "maple", "snow", "harbor", "candle"); val file = KeyFile.read(KeyFile.of(key, "Моята парола 1", words, 1_000).write())!!
        for (s in listOf("Моята парола 1", " Моята парола 1 ", words.joinToString(" "), "Pine, Lamp, River, Teapot\nMaple Snow Harbor Candle", "1. pine 2. lamp 3. river 4. teapot 5. maple 6. snow 7. harbor 8. candle")) assertWithMessage(s).that(file.open(s)).isEqualTo(key)
        for (s in listOf("моята парола 1", "", words.reversed().joinToString(" "), words.take(7).joinToString(" "), "pine")) assertWithMessage(s).that(file.open(s)).isNull()
        // "й" is one letter or two signs, depending on the keyboard.
        val composed = "йййййййййй"; assertThat(KeyFile.of(key, composed, words, 10).open("й".repeat(10))).isEqualTo(key)
    }
    @Test fun `a spoiled key file is nothing, not a crash`() {
        assertThat(KeyFile.read("{}".encodeToByteArray())).isNull(); assertThat(KeyFile.read(ByteArray(9))).isNull(); val locked = Locked.of(key, "a", 5); for (bad in listOf(locked.copy(salt = "***"), locked.copy(box = "AAAA"), locked.copy(rounds = 0), locked.copy(rounds = Int.MAX_VALUE))) assertThat(bad.open("a")).isNull()
    }
}
