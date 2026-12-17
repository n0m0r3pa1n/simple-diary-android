package com.nmp90.mysimplediary.editor.impl.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.widget.ScrollView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.Inks
import com.nmp90.mysimplediary.richtext.PhotoPictures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the buttons around the page write with. Remembers where the cursor was when the screen is made again. */
@Stable internal class Pen(private var start: Int = -1, private var end: Int = -1, private var writing: Boolean = false) {
    internal var field: EntryField? = null; private set
    /** What the line and the words under the cursor are. */
    var shape by mutableStateOf(Markdown.Shape()); private set
    /** How high the words stand, in pixels. */
    var height by mutableIntStateOf(0); private set

    fun block(block: Markdown.Block) = change { Markdown.toggle(it.words, it.start, it.end, block) }
    fun mark(mark: Markdown.Mark) = change { Markdown.toggle(it.words, it.start, it.end, mark) }
    /** Puts the question in the entry and waits for the answer under it. */
    fun answer(question: String) = change { "> $question\n\n${it.words}".let { t -> Markdown.Edit(t, question.length + 4) } }

    /** Begins with a template. The cursor goes to its first empty place. */
    fun begin(template: String) = change { f -> "$template\n${f.words}".let { t -> Markdown.Edit(t, (Regex("(?m)^(- \\[ ]|-|\\d+\\.) $").find(t)?.range?.last?.plus(1) ?: Regex("\\n\\n").find(t)?.range?.last ?: template.length).coerceIn(0, t.length)) } }

    fun photo(id: String) = change { Markdown.insertPhoto(it.words, it.end, id) }
    /** The words under the photo at this place in the text, or null when there is none. */
    fun caption(at: Int): String? = field?.let { f -> f.words.let { t -> Markdown.photo(t.substring(Markdown.lineStart(t, at), Markdown.lineEnd(t, at)))?.second } }
    fun caption(at: Int, words: String) { val f = field ?: return; Markdown.caption(f.words, at, words)?.let { f.apply(Markdown.Edit(it, f.start.coerceAtMost(it.length), f.end.coerceAtMost(it.length))) } }
    fun withoutPhoto(at: Int) { val f = field ?: return; Markdown.withoutPhoto(f.words, at)?.let(f::apply) }

    /** The page was changed elsewhere; the cursor goes to the end. */
    fun follow(text: String) { field?.let { if (it.words != text) it.apply(Markdown.Edit(text, text.length)) } }

    private fun change(how: (EntryField) -> Markdown.Edit) { val f = field ?: return; if (!f.isFocused) { f.setSelection(f.length()); f.write() }; f.apply(how(f)) }

    fun takes(new: EntryField, fresh: Boolean) {
        field = new; new.onHeight = { height = it }; val wrote = writing
        new.onPlace = { a, b -> start = a; end = b; writing = new.isFocused; shape = if (new.isFocused) Markdown.shape(new.editableText, a, b) else Markdown.Shape() }
        if (start >= 0) { new.setSelection(start.coerceAtMost(new.length()), end.coerceAtMost(new.length())); if (wrote) new.post { new.requestFocus() } } else if (fresh) { new.setSelection(new.length()); new.write() }
    }
    fun lets(old: EntryField) { if (field === old) field = null }

    companion object { val Saver = listSaver<Pen, Any>({ listOf(it.start, it.end, it.writing) }, { Pen(it[0] as Int, it[1] as Int, it[2] as Boolean) }) }
}

@Composable internal fun rememberPen(): Pen = rememberSaveable(saver = Pen.Saver) { Pen() }

/** The page with the words. It scrolls on its own, and the line being written is always in sight above the keyboard. */
@Composable internal fun WordsField(text: () -> String, onText: (String) -> Unit, pen: Pen, font: EntryFont, size: Int, inks: Inks, source: Boolean, fresh: Boolean, modifier: Modifier = Modifier, photos: (String) -> String? = { null }, onPhoto: (Int) -> Unit = {}) {
    val scope = rememberCoroutineScope(); val asked = remember { HashSet<String>() }
    val fonts = LocalFontFamilyResolver.current; val hint = stringResource(R.string.editor_hint); val name = stringResource(if (source) R.string.editor_source else R.string.editor_entry)
    val look = remember(font, size, inks, source, fonts) { FieldLook(fonts.resolve(font.family, FontWeight.Normal).value as android.graphics.Typeface, fonts.resolve(font.family, FontWeight.Bold).value as android.graphics.Typeface, size * font.scale, inks, source) }
    AndroidView({ context -> Page(context, EntryField(context, text(), look)).also { pen.takes(it.field, fresh) } }, modifier, onRelease = { pen.lets(it.field) }) { page ->
        page.field.look(look); page.field.onText = onText; page.field.hint = hint; page.field.photoPath = photos; page.field.onPhoto = onPhoto
        page.field.pictures = { path, width -> PhotoPictures.ready(path, width).also { if (it == null && asked.add(path)) scope.launch { if (withContext(Dispatchers.IO) { PhotoPictures.load(path, width) } != null) page.field.refresh(); asked -= path } } }
        page.contentDescription = name
    }
}

@SuppressLint("ViewConstructor")
private class Page(context: Context, val field: EntryField) : ScrollView(context) {
    init { isFillViewport = true; isVerticalScrollBarEnabled = false; addView(field, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)) }
    /** The keyboard has come up or the letters have grown. */
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { super.onSizeChanged(w, h, ow, oh); if (h < oh && field.isFocused) post { field.bringPointIntoView(field.end) } }
}

internal fun EntryField.hideKeyboard() { (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(windowToken, 0) }
internal fun EntryField.showKeyboard() { (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(this, 0) }
