package com.nmp90.mysimplediary.appearance.impl.domain

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

class FontFileTest {
    private val ours = File("../../../common/richtext/src/main/res/font").listFiles()!!.sorted()
    @Test fun `the fonts of the app are whole and have both alphabets`() { assertThat(ours).isNotEmpty(); for (f in ours) FontFile.read(f.readBytes())!!.run { assertWithMessage(f.name).that(cyrillic && latin).isTrue(); assertThat(scale).isIn(com.google.common.collect.Range.closed(.8f, 1.35f)) } }
    @Test fun `a font without Cyrillic is recognised`() { FontFile.read(bytes("latin.ttf"))!!.run { assertThat(latin).isTrue(); assertThat(cyrillic).isFalse() }; assertThat(FontFile.read(bytes("both.ttf"))!!.cyrillic).isTrue() }
    @Test fun `anything else is refused and nothing breaks`() {
        val whole = bytes("both.ttf"); for (size in listOf(0, 3, 12, 60, 500, whole.size / 2, whole.size - 200)) assertWithMessage("$size").that(FontFile.read(whole.copyOf(size))).isNull()
        assertThat(FontFile.read("<html>not a font</html>".encodeToByteArray())).isNull(); assertThat(FontFile.read(ByteArray(5_000) { -1 })).isNull(); assertThat(FontFile.read(byteArrayOf(0, 1, 0, 0) + ByteArray(5_000) { -1 })).isNull()
        // A few bits wrong anywhere: refused or read, but never a crash.
        val random = kotlin.random.Random(7); repeat(400) { FontFile.read(whole.copyOf().also { b -> repeat(6) { b[random.nextInt(600)] = random.nextInt().toByte() } })?.cyrillic }
    }
    companion object { fun bytes(name: String): ByteArray = FontFileTest::class.java.getResourceAsStream("/letters/$name")!!.readBytes() }
}
