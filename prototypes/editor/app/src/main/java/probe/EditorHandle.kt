package probe

import android.graphics.RectF
import android.view.View

/** What the screen and the tests need from an editor, so both variants go through exactly the same steps. */
interface EditorHandle {
    /** The view that owns the keyboard connection. */
    val inputView: View
    val text: String
    val selStart: Int
    val selEnd: Int
    fun select(start: Int, end: Int = start)
    fun apply(edit: Markdown.Edit)
    fun undo()
    fun redo()
    fun focus()
    /** On-screen rectangle of the character at [offset] in the source, inside [inputView]; null if it is hidden. */
    fun rectOf(offset: Int): RectF?
    /** What the person sees right now, with hidden marks left out. */
    fun visibleText(): String
}

/** Smallest replacement that turns [old] into [new]: keeps undo steps and spans intact. */
inline fun diff(old: CharSequence, new: CharSequence, replace: (start: Int, end: Int, with: String) -> Unit) {
    var a = 0; val m = minOf(old.length, new.length)
    while (a < m && old[a] == new[a]) a++
    var b = 0
    while (b < m - a && old[old.length - 1 - b] == new[new.length - 1 - b]) b++
    if (a < old.length - b || a < new.length - b) replace(a, old.length - b, new.substring(a, new.length - b))
}
