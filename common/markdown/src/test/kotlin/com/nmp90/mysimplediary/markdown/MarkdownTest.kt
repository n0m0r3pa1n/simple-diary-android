package com.nmp90.mysimplediary.markdown

import org.junit.Assert.*
import org.junit.Test
import com.nmp90.mysimplediary.markdown.Markdown.Kind.*
import kotlin.random.Random

class MarkdownTest {
    private fun kinds(t: String) = Markdown.spans(t).filter { it.kind != MARKER }.map { it.kind to t.substring(it.start, it.end) }

    @Test fun bulgarianInline() = assertEquals(listOf(BOLD to "дълга разходка", ITALIC to "студено и ясно", STRIKE to "без кафе"), kinds("Имах **дълга разходка**, беше *студено и ясно*, ~~без кафе~~."))
    @Test fun nested() = assertEquals(listOf(BOLD to "много *тих* ден", ITALIC to "тих"), kinds("**много *тих* ден**"))
    @Test fun notMarkup() { for (t in listOf("2 * 3 * 4", "a ** b", "#таг", "-5 градуса", "**", "****", "цена 3.50", "http://a.b/_x_")) assertEquals(t, emptyList<Any>(), kinds(t)) }
    @Test fun blocks() = assertEquals(listOf(H1, BULLET, CHECK_OPEN, CHECK_DONE, NUMBER, QUOTE, PHOTO), Markdown.spans("# А\n- б\n- [ ] в\n- [x] г\n12. д\n> е\n![парк](photo:1)").map { it.kind }.filter { it != MARKER })
    @Test fun prefixOnOffSwap() {
        val on = Markdown.togglePrefix("един\nдва", 7, 7, "- "); assertEquals(Markdown.Edit("един\n- два", 9), on)
        assertEquals(Markdown.Edit("един\nдва", 7), Markdown.togglePrefix(on.text, 9, 9, "- "))
        assertEquals("един\n- [ ] два", Markdown.togglePrefix(on.text, 9, 9, "- [ ] ").text)
        assertEquals(Markdown.Edit("- ", 2), Markdown.togglePrefix("", 0, 0, "- "))
    }
    @Test fun wrapWordAndBack() {
        val w = Markdown.toggleWrap("тих ден", 5, 5, "**"); assertEquals(Markdown.Edit("тих **ден**", 7), w)
        assertEquals(Markdown.Edit("тих ден", 5), Markdown.toggleWrap(w.text, 7, 7, "**"))
        assertEquals("тих ***ден***", Markdown.toggleWrap(w.text, 7, 7, "*").text)
        assertEquals(Markdown.Edit("****", 2), Markdown.toggleWrap("", 0, 0, "**"))
    }
    @Test fun enterInLists() {
        fun enter(t: String) = Markdown.afterNewline(t + "\n", t.length)
        assertEquals("- хляб\n- ", enter("- хляб")!!.text); assertEquals("- [x] хляб\n- [ ] ", enter("- [x] хляб")!!.text)
        assertEquals("9. а\n10. ", enter("9. а")!!.text); assertEquals("- а\n", enter("- а\n- ")!!.text); assertNull(enter("обикновен ред"))
    }
    @Test fun checkAndPhoto() {
        assertEquals("a\n- [x] б", Markdown.toggleCheck("a\n- [ ] б", 8)); assertEquals("a\n- [ ] б", Markdown.toggleCheck("a\n- [x] б", 2)); assertNull(Markdown.toggleCheck("а", 0))
        assertEquals("а\n\n![](photo:7)\n\nб", Markdown.insertPhoto("а\nб", 1, "7").text); assertEquals("![](photo:7)\n\n", Markdown.insertPhoto("", 0, "7").text)
    }
    /** Anything a person can type must parse without a crash, with spans inside the text and markers not overlapping. */
    @Test fun fuzz() {
        val r = Random(7); val bits = listOf("*", "**", "~~", "# ", "- ", "- [ ] ", "- [x] ", "> ", "1. ", "\n", " ", "ден", "я", "a", "🙂", "![", "](", ")", "[", "]")
        repeat(60_000) {
            val t = (0 until r.nextInt(14)).joinToString("") { bits[r.nextInt(bits.size)] }; var last = 0
            for (s in Markdown.spans(t)) { assertTrue(t, s.start in 0..s.end && s.end <= t.length); if (s.kind == MARKER) { assertTrue("overlap in <$t>", s.start >= last); last = s.end } }
            val i = r.nextInt(t.length + 1); Markdown.togglePrefix(t, i, i, "- "); Markdown.toggleWrap(t, i, i, "**"); Markdown.toggleCheck(t, i); Markdown.insertPhoto(t, i, "1")
        }
    }

    @org.junit.Test fun plainTextHasNoMarks() {
        org.junit.Assert.assertEquals("Ден\nбеше тих и ясен\nхляб\nкафе\n1. едно\nтишина", Markdown.plain("# Ден\n\nбеше **тих** и *ясен*\n![x](photo:1)\n- хляб\n- [x] кафе\n1. едно\n> тишина"))
        org.junit.Assert.assertEquals("", Markdown.plain("![x](photo:1)\n\n")); org.junit.Assert.assertEquals("a * b", Markdown.plain("a * b"))
    }
    @org.junit.Test fun onlyAFirstHeadingIsATitle() {
        org.junit.Assert.assertEquals("Тих ден", Markdown.title("\n# **Тих** ден\nтекст")); org.junit.Assert.assertEquals("текст\n# друго", Markdown.body("# Ден\nтекст\n# друго")); org.junit.Assert.assertEquals("", Markdown.body("# Ден"))
        for (t in listOf("", "  ", "текст\n# после", "## малко", "#sport", "# ")) { org.junit.Assert.assertNull(t, Markdown.title(t)); org.junit.Assert.assertEquals(t, Markdown.body(t)) }
    }
    @org.junit.Test fun aChecklistKnowsHowFarItIs() {
        org.junit.Assert.assertEquals(Markdown.Checklist(1, 3, "4 км в събота"), Markdown.checklist("# Цел\n- [x] обувки\n- [ ] **4 км** в събота\n- [ ] 5 км\n- не е кутия"))
        org.junit.Assert.assertEquals(Markdown.Checklist(1, 1, null), Markdown.checklist("- [X] готово")); org.junit.Assert.assertNull(Markdown.checklist("- хляб"))
    }
}
