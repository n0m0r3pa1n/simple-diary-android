package com.nmp90.mysimplediary.richtext

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.markdown.Markdown.Kind

/** One line of an entry, ready to be read. [at] is where it begins in the source. */
internal class Line(val kind: Kind?, val at: Int, val words: AnnotatedString, val number: String? = null, val photo: Pair<String, String>? = null)

/**
 * An entry for reading. It looks as it did while it was written, line by line, and nothing of the source is lost: what this does not know is shown as typed.
 * [upTo] lines of it and [rows] rows of each are enough for a list, and [compact] leaves out empty lines and photos. [onCheck] gets the place of a pressed box in the source. [photo] draws a photo by its id and the words under it.
 */
@Composable fun EntryText(
    text: String, modifier: Modifier = Modifier, font: EntryFont = EntryFont.Friendly, size: Int = EntryFont.DEFAULT_SIZE, inks: Inks = Inks.on(null),
    compact: Boolean = false, upTo: Int = Int.MAX_VALUE, rows: Int = Int.MAX_VALUE, onCheck: ((Int) -> Unit)? = null, photo: @Composable (String, String) -> Unit = { _, _ -> },
) {
    val lines = remember(text, inks, compact) { linesOf(text, inks).let { all -> if (compact) all.filter { it.photo == null && (it.words.isNotBlank() || it.number != null || it.kind in LISTS) } else all } }; val style = font.text(size); val em = with(LocalDensity.current) { style.fontSize.toPx() }; val indent = with(LocalDensity.current) { ListSigns.indent(em).toDp() }
    Column(modifier) {
        for (line in lines.take(upTo)) {
            val quiet = line.kind == Kind.CHECK_DONE || line.kind == Kind.QUOTE
            @Composable fun Words(s: TextStyle = style, m: Modifier = Modifier) = Text(line.words, m, color = if (quiet) inks.quiet else inks.text, style = s, maxLines = rows, overflow = TextOverflow.Ellipsis)
            when (line.kind) {
                Kind.H1, Kind.H2, Kind.H3 -> Words(font.heading(size, line.kind.ordinal + 1), Modifier.semantics { heading() })
                Kind.PHOTO -> line.photo?.let { (id, words) -> photo(id, words) }
                Kind.TABLE -> Words(style.copy(fontFamily = FontFamily.Monospace, fontSize = style.fontSize * .85f))
                Kind.BULLET, Kind.CHECK_OPEN, Kind.CHECK_DONE, Kind.NUMBER -> ListLine(line, inks, em, style, onCheck, indent) { Words(m = it) }
                else -> if (line.words.isEmpty()) Spacer(Modifier.height(with(LocalDensity.current) { style.lineHeight.toDp() } / 2)) else Words()
            }
        }
    }
}

@Composable private fun ListLine(line: Line, inks: Inks, em: Float, style: TextStyle, onCheck: ((Int) -> Unit)?, indent: Dp, words: @Composable (Modifier) -> Unit) {
    val done = line.kind == Kind.CHECK_DONE; val box = done || line.kind == Kind.CHECK_OPEN
    val state = if (box) stringResource(if (done) R.string.richtext_done else R.string.richtext_not_done) else null
    val press = if (box && onCheck != null) Modifier.toggleable(done, role = Role.Checkbox) { onCheck(line.at) }.heightIn(min = 48.dp) else if (state != null) Modifier.semantics(mergeDescendants = true) { stateDescription = state } else Modifier
    Row(Modifier.fillMaxWidth().then(press), verticalAlignment = Alignment.CenterVertically) {
        if (line.number != null) Text(line.number, Modifier.widthIn(min = indent).alignByBaseline(), color = inks.text, style = style)
        else {
            // An empty word, only to stand on the same line as the first row of the others.
            var base by remember { mutableFloatStateOf(0f) }
            Text("", Modifier.width(indent).alignByBaseline().clearAndSetSemantics {}.drawBehind { drawIntoCanvas { if (box) ListSigns.box(it.nativeCanvas, 0f, base, em, done, inks) else ListSigns.bullet(it.nativeCanvas, 0f, base, em, inks) } }, style = style, onTextLayout = { base = it.firstBaseline })
        }
        words(Modifier.weight(1f).alignByBaseline())
    }
}

internal fun linesOf(text: String, inks: Inks): List<Line> = buildList {
    Markdown.forEachLine(text) { s, e ->
        val spans = ArrayList<Markdown.Span>().also { Markdown.lineSpans(text, s, e, it) }; val kind = spans.firstOrNull()?.kind?.takeIf { it in BLOCKS }
        val source = text.substring(s, e)
        if (kind == Kind.PHOTO) add(Line(kind, s, AnnotatedString(""), photo = Markdown.photo(source))) else {
            // Headings and quotes have their signs among the hidden marks; a list has them drawn.
            val skip = if (kind in LISTS) Markdown.prefixLength(source) else 0; val hidden = spans.filter { it.kind == Kind.MARKER }
            fun shown(at: Int) = at - s - skip - hidden.sumOf { (at - it.start).coerceIn(0, it.end - it.start) }
            val words = AnnotatedString.Builder().apply {
                var i = s + skip; for (h in hidden) { append(text, i, maxOf(i, h.start)); i = h.end }; append(text, i, e)
                for (p in spans) when (p.kind) {
                    Kind.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), shown(p.start), shown(p.end))
                    Kind.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), shown(p.start), shown(p.end))
                    Kind.STRIKE -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), shown(p.start), shown(p.end))
                    Kind.LINK -> addLink(LinkAnnotation.Url(Markdown.address(text, p), TextLinkStyles(SpanStyle(color = inks.accent, textDecoration = TextDecoration.Underline))), shown(p.start), shown(p.end))
                    else -> Unit
                }
            }.toAnnotatedString()
            add(Line(kind, s, words, if (kind == Kind.NUMBER) source.take(skip) else null))
        }
    }
}
private val LISTS = setOf(Kind.BULLET, Kind.CHECK_OPEN, Kind.CHECK_DONE, Kind.NUMBER)
private val BLOCKS = LISTS + setOf(Kind.H1, Kind.H2, Kind.H3, Kind.QUOTE, Kind.PHOTO, Kind.TABLE)
