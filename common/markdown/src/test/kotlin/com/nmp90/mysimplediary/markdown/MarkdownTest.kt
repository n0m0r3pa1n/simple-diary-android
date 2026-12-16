package com.nmp90.mysimplediary.markdown

import com.nmp90.mysimplediary.markdown.Markdown.Block
import com.nmp90.mysimplediary.markdown.Markdown.Mark
import org.junit.Assert.*
import org.junit.Test
import com.nmp90.mysimplediary.markdown.Markdown.Kind.*
import kotlin.random.Random

class MarkdownTest {
    private fun kinds(t: String) = Markdown.spans(t).filter { it.kind != MARKER }.map { it.kind to t.substring(it.start, it.end) }

    @Test fun bulgarianInline() = assertEquals(listOf(BOLD to "дълга разходка", ITALIC to "студено и ясно", STRIKE to "без кафе"), kinds("Имах **дълга разходка**, беше *студено и ясно*, ~~без кафе~~."))
    @Test fun nested() = assertEquals(listOf(BOLD to "много *тих* ден", ITALIC to "тих"), kinds("**много *тих* ден**"))
    @Test fun notMarkup() { for (t in listOf("2 * 3 * 4", "a ** b", "#таг", "-5 градуса", "**", "****", "цена 3.50")) assertEquals(t, emptyList<Any>(), kinds(t)) }
    @Test fun blocks() = assertEquals(listOf(H1, BULLET, CHECK_OPEN, CHECK_DONE, NUMBER, QUOTE, PHOTO), Markdown.spans("# А\n- б\n- [ ] в\n- [x] г\n12. д\n> е\n![парк](photo:1)").map { it.kind }.filter { it != MARKER })
    private fun at(t: String): Triple<String, Int, Int> { val a = t.indexOf('|'); val b = t.lastIndexOf('|'); return if (a == b) Triple(t.removeRange(a, a + 1), a, a) else Triple(t.removeRange(b, b + 1).removeRange(a, a + 1), a, b - 1) }
    private fun Markdown.Edit.shown() = if (selStart == selEnd) StringBuilder(text).insert(selStart, "|").toString() else StringBuilder(text).insert(selEnd, "|").insert(selStart, "|").toString()
    /** "|" is the cursor, two of them are a selection. */
    private fun press(b: Block, t: String) = at(t).let { (x, s, e) -> Markdown.toggle(x, s, e, b).shown() }
    private fun press(m: Mark, t: String) = at(t).let { (x, s, e) -> Markdown.toggle(x, s, e, m).shown() }

    @Test fun aLineBecomesAListAndBack() {
        assertEquals("един\n- два|", press(Block.Bullet, "един\nдва|")); assertEquals("един\nдва|", press(Block.Bullet, "един\n- два|"))
        assertEquals("- [ ] д|ва", press(Block.Check, "- д|ва")); assertEquals("- |", press(Block.Bullet, "|")); assertEquals("д|ва", press(Block.Check, "- [x] д|ва"))
        assertEquals("> т|их", press(Block.Quote, "т|их")); assertEquals("- |х", press(Block.Check, "- |х").replace("[ ] ", ""))
    }
    @Test fun theFirstHeadingIsTheTitle() { assertEquals("# Ден|", press(Block.Heading, "Ден|")); assertEquals("# Ден\n## Пар|к", press(Block.Heading, "# Ден\nПар|к")); assertEquals("Пар|к", press(Block.Heading, "### Пар|к")) }
    @Test fun numbersFollowTheLineAbove() { assertEquals("1. а|", press(Block.Number, "а|")); assertEquals("4. а\n5. б|", press(Block.Number, "4. а\nб|")); assertEquals("1. а\n\n2. б\n3. в", Markdown.toggle("а\n\nб\nв", 0, 6, Block.Number).text) }
    @Test fun severalLinesChangeTogether() {
        assertEquals("|- а\n\n- б|\nв", press(Block.Bullet, "|а\n\nб|\nв").replace("- |а", "|- а")); assertEquals("а\nб", Markdown.toggle("- а\n- б", 0, 7, Block.Bullet).text); assertEquals("- а\n- б", Markdown.toggle("- а\nб", 0, 5, Block.Bullet).text)
        assertEquals("- а\nб", Markdown.toggle("а\nб", 0, 2, Block.Bullet).text)
    }
    @Test fun aWordIsMarkedAndUnmarked() {
        assertEquals("тих **ден|**", press(Mark.Bold, "тих ден|")); assertEquals("тих де|н", press(Mark.Bold, "тих **де|н**")); assertEquals("тих ***ден|***", press(Mark.Italic, "тих **ден|**")); assertEquals("тих **де|н**", press(Mark.Italic, "тих ***де|н***")); assertEquals("тих *де|н*", press(Mark.Bold, "тих ***де|н***"))
        assertEquals("**|**", press(Mark.Bold, "|")); assertEquals("|", press(Mark.Bold, "**|**")); assertEquals("*|*", press(Mark.Italic, "|")); assertEquals("|", press(Mark.Italic, "*|*"))
    }
    @Test fun whenTheBoldWordsAreWrittenTheButtonEndsThem() {
        assertEquals("**ден**|", press(Mark.Bold, "**ден|**")); assertEquals("ден|", press(Mark.Bold, "**ден**|")); assertEquals("*ден*| тих", press(Mark.Italic, "*ден|* тих")); assertEquals("**ден** |", press(Mark.Bold, "**ден |**")); assertEquals("а **б в**  | г", press(Mark.Bold, "а **б в  |** г"))
        assertEquals("***ден***|", press(Mark.Bold, "***ден*|**"))
    }
    @Test fun insideLongerBoldTheMarkComesOff() { assertEquals("имах дълга раз|ходка днес", press(Mark.Bold, "имах **дълга раз|ходка** днес")); assertEquals("имах дълга раз|ходка", press(Mark.Italic, "имах _дълга раз|ходка_")) }
    @Test fun aSelectionIsMarkedLineByLine() {
        assertEquals("**|един|** два", press(Mark.Bold, "|един| два")); assertEquals("**|един|** два", press(Mark.Bold, "|един |два").replace("един** |", "един|** ")); assertEquals("|един| два", press(Mark.Bold, "**|един|** два"))
        assertEquals("- **хляб**\n- **мляко**", Markdown.toggle("- хляб\n- мляко", 0, 14, Mark.Bold).text); assertEquals("- хляб\n- мляко", Markdown.toggle("- **хляб**\n- **мляко**", 0, 22, Mark.Bold).text)
        assertEquals("**един два** три", Markdown.toggle("**един** два три", 2, 12, Mark.Bold).text)
        assertEquals("- **хляб**", Markdown.toggle("- хляб", 0, 0, Mark.Bold).text)
    }
    @Test fun theButtonsKnowWhereTheCursorIs() {
        fun shape(t: String) = at(t).let { (x, s, e) -> Markdown.shape(x, s, e) }
        assertEquals(Markdown.Shape(Block.Check, setOf(Mark.Bold)), shape("- [x] а **б|** в")); assertEquals(Markdown.Shape(Block.Heading), shape("## а|")); assertEquals(Markdown.Shape(), shape("а **б** в|")); assertEquals(Markdown.Shape(Block.Number, setOf(Mark.Bold, Mark.Italic)), shape("1. ***а|***"))
        assertEquals(Markdown.Shape(Block.Quote), shape("> |")); assertEquals(Markdown.Shape(Block.Bullet), shape("- а\n- б|").also { })
    }
    @Test fun underscoresAndLinksOfOldNotes() {
        assertEquals(listOf(ITALIC to "тихо", BOLD to "много"), kinds("беше _тихо_ и __много__.")); for (t in listOf("^_^ и ^_^", "-_- , -_-", "#дълъг_таг_2", "a_b_c", "____")) assertEquals(t, emptyList<Any>(), kinds(t))
        assertEquals(listOf(LINK to "парка"), kinds("виж [парка](https://x.bg/a_b_c)!")); assertEquals(listOf(LINK to "https://x.bg/*a*"), kinds("виж https://x.bg/*a*.")); assertEquals(listOf(LINK to "снимка"), kinds("![снимка](https://x.bg/1.jpg)")); assertEquals(emptyList<Any>(), kinds("[не](javascript:alert)"))
        for ((t, a) in mapOf("[парка](https://x.bg)" to "https://x.bg", "https://x.bg." to "https://x.bg")) assertEquals(a, Markdown.address(t, Markdown.spans(t).first { it.kind == LINK }))
        assertEquals("виж парка!", Markdown.plain("виж [парка](https://x.bg)!")); assertEquals(listOf(TABLE to "| а | **б** |"), kinds("| а | **б** |"))
    }
    @Test fun readableForOthers() = assertEquals("Ден\n\nбеше тих, виж парка (https://x.bg)\nПътеката\n\n• хляб\n☐ кафе\n☑ сол\n1. едно\nтишина", Markdown.readable("# Ден\n\n\n\nбеше **тих**, виж [парка](https://x.bg)\n![Пътеката](photo:1)\n![](photo:2)\n\n- хляб\n- [ ] кафе\n- [x] *сол*\n1. едно\n> тишина\n"))
    @Test fun wordsNeverShareALineWithAPhoto() {
        fun apart(t: String) = at(t).let { (x, s, _) -> Markdown.apart(x, s)?.shown() }
        assertEquals("а\n![п](photo:1)\nб|", apart("а\n![п](photo:1)б|")); assertEquals("б|\n![п](photo:1)", apart("б|![п](photo:1)")); assertEquals("а\n![](photo:1)\nб|", apart("а![](photo:1)б|")); assertNull(apart("![](photo:1)|")); assertNull(apart("а|\n![](photo:1)"))
    }
    @Test fun aPhotoIsRenamedAndTakenAway() {
        assertEquals("а\n\n![парк зад блока](photo:1)\n\nб", Markdown.caption("а\n\n![п](photo:1)\n\nб", 4, " парк\nзад блока ")); assertNull(Markdown.caption("а", 0, "x"))
        assertEquals(Markdown.Edit("а\n\nб", 1), Markdown.withoutPhoto("а\n\n![п](photo:1)\n\nб", 5)); assertEquals("", Markdown.withoutPhoto("![](photo:1)\n\n", 0)!!.text); assertNull(Markdown.withoutPhoto("а", 0)); assertEquals(2, Markdown.photos("![](photo:1)\nа ![](photo:3)\n![x](photo:2)"))
    }
    @Test fun aPhotoKnowsItsWords() { assertEquals("7" to "парк", Markdown.photo("![парк](photo:7)")); assertNull(Markdown.photo("парк")) }
    @Test fun enterInLists() {
        fun enter(t: String) = Markdown.afterNewline(t + "\n", t.length)
        assertEquals("- хляб\n- ", enter("- хляб")!!.text); assertEquals("- [x] хляб\n- [ ] ", enter("- [x] хляб")!!.text)
        assertEquals("9. а\n10. ", enter("9. а")!!.text); assertEquals("- а\n", enter("- а\n- ")!!.text); assertNull(enter("обикновен ред"))
        assertEquals("1. а\n2. \n3. б\n4. в\n9. г", Markdown.afterNewline("1. а\n\n2. б\n3. в\n9. г", 4)!!.text); assertEquals("> тих\n> ", enter("> тих")!!.text)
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
            val i = r.nextInt(t.length + 1); val j = i + r.nextInt(t.length - i + 1); val bare = t.filterNot { it in "*" }
            for (b in Block.entries) Markdown.toggle(t, i, j, b).run { assertTrue("$b in <$t>", selStart in 0..selEnd && selEnd <= text.length) }
            for (m in Mark.entries) Markdown.toggle(t, i, j, m).run { assertTrue("$m in <$t>", selStart in 0..selEnd && selEnd <= text.length); assertEquals("words of <$t>", bare, text.filterNot { it in "*" }) }
            Markdown.shape(t, i, j); Markdown.toggleCheck(t, i); Markdown.insertPhoto(t, i, "1"); Markdown.plain(t); Markdown.readable(t); t.indexOf('\n').let { if (it >= 0) Markdown.afterNewline(t, it) }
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
