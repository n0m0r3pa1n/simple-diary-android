package com.nmp90.mysimplediary.yourdata.impl.domain

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import kotlin.random.Random

class PagesTest {
    private fun text(lines: Int, before: Float = 0f) = Piece(List(lines) { 10f }, before = before); private fun solid(h: Float) = Piece(listOf(h)); private val heading = Piece(listOf(20f), keep = true)
    private fun of(vararg p: Piece) = Pages.divide(p.toList(), 100f)

    @Test fun `a long entry goes on over the pages`() { assertThat(of(text(25))).containsExactly(listOf(Placed(0, 0, 10, 0f)), listOf(Placed(0, 10, 20, 0f)), listOf(Placed(0, 20, 25, 0f))).inOrder() }
    @Test fun `a photo at the end moves whole to the next page`() { assertThat(of(text(7), solid(60f))).containsExactly(listOf(Placed(0, 0, 7, 0f)), listOf(Placed(1, 0, 1, 0f))).inOrder(); assertThat(of(text(4), solid(60f))).hasSize(1); assertThat(of(text(3), solid(300f), text(2)).map { it.size }).containsExactly(1, 1, 1) }
    @Test fun `a heading never stays alone at the bottom`() { assertThat(of(text(7), heading, text(5))[1]).containsExactly(Placed(1, 0, 1, 0f), Placed(2, 0, 5, 20f)).inOrder(); assertThat(of(text(5), heading, text(5))[0].map { it.piece }).containsExactly(0, 1, 2); assertThat(of(text(5), heading, heading, solid(50f))[1].map { it.piece }).containsExactly(1, 2, 3).inOrder() }
    @Test fun `one line does not travel alone`() { assertThat(of(text(9), text(5)).map { p -> p.map { it.first to it.end } }).containsExactly(listOf(0 to 9), listOf(0 to 5)).inOrder(); assertThat(of(text(11)).map { it.single().run { end - first } }).containsExactly(9, 2).inOrder() }
    @Test fun `space stands only between things`() { assertThat(of(text(2), text(2, before = 15f))[0][1].top).isEqualTo(35f); assertThat(of(text(10), text(2, before = 15f))[1][0].top).isEqualTo(0f) }
    @Test fun `a month begins on a new page, and nothing makes no pages`() { assertThat(of(text(1), Piece(listOf(10f), newPage = true), Piece(listOf(10f))).map { it.size }).containsExactly(1, 2).inOrder(); assertThat(of()).isEmpty(); assertThat(of(Piece(emptyList()))).isEmpty() }
    @Test fun `whatever comes, every line is printed once, in order, and inside the page`() {
        val r = Random(5); repeat(300) { round ->
            val pieces = List(r.nextInt(1, 40)) { when (r.nextInt(4)) { 0 -> heading; 1 -> solid(r.nextInt(5, 130).toFloat()); else -> Piece(List(r.nextInt(1, 30)) { r.nextInt(4, 16).toFloat() }, before = r.nextInt(20).toFloat(), newPage = r.nextInt(12) == 0) } }
            val pages = Pages.divide(pieces, 100f); assertThat(pages.flatten().flatMap { p -> (p.first until p.end).map { p.piece to it } }).containsExactlyElementsIn(pieces.flatMapIndexed { i, p -> p.lines.indices.map { i to it } }).inOrder()
            for (page in pages) { var y = 0f; for (p in page) { val h = pieces[p.piece].lines.subList(p.first, p.end).sum(); assertWithMessage("round $round").that(p.top).isAtLeast(y - .01f); y = p.top + h }; assertWithMessage("round $round").that(y <= 100.01f || page.size == 1).isTrue() }
        }
    }
}
