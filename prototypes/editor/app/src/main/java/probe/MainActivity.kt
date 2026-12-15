package probe

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowInsets
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import androidx.activity.ComponentActivity

/** adb shell am start -n com.nmp90.editorprobe/probe.MainActivity --es v b --ei words 3000 */
class MainActivity : ComponentActivity() {
    lateinit var editor: EditorHandle
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val words = intent.getIntExtra("words", 0)
        val start = b?.getString("text") ?: intent.getStringExtra("text") ?: if (words > 0) longText(words) else SAMPLE
        val v = intent.getStringExtra("v") ?: "a"
        val view = if (v == "b") SpanEditor(this, start).also { editor = it } else ComposeEditor(this, start, remove = v == "a").let { editor = it; it.view }
        b?.let { s -> view.post { editor.select(s.getInt("a"), s.getInt("b")) } }
        val bar = LinearLayout(this)
        fun add(t: String, f: () -> Unit) = bar.addView(Button(this).apply { text = t; minWidth = 0; minimumWidth = 0; contentDescription = t; setOnClickListener { f() } })
        fun pre(p: String) { editor.apply(Markdown.togglePrefix(editor.text, editor.selStart, editor.selEnd, p)) }
        fun wrap(m: String) { editor.apply(Markdown.toggleWrap(editor.text, editor.selStart, editor.selEnd, m)) }
        add(v.uppercase()) { }; add("•") { pre("- ") }; add("☑") { pre("- [ ] ") }; add("H") { pre("## ") }; add("B") { wrap("**") }; add("I") { wrap("*") }
        add("foto") { editor.apply(Markdown.insertPhoto(editor.text, editor.selStart, "new")) }; add("undo") { editor.undo() }; add("redo") { editor.redo() }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE); gravity = Gravity.TOP
            addView(view, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f)); addView(HorizontalScrollView(context).apply { addView(bar) }) }
        root.setOnApplyWindowInsetsListener { r, i -> if (android.os.Build.VERSION.SDK_INT >= 30) i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime()).let { r.setPadding(it.left, it.top, it.right, it.bottom) }; i }
        setContentView(root)
        if (intent.getBooleanExtra("bench", false)) view.postDelayed({ editor.focus(); view.postDelayed({ bench("$v words=$words", root) }, 1200) }, 800)
        intent.getIntExtra("at", -1).let { if (it >= 0 && b == null) view.postDelayed({ editor.focus(); editor.select(it) }, 400) }
    }
    /** Types 60 letters in the middle of the text and logs how long each takes from the edit to the finished frame. */
    private fun bench(tag: String, root: android.view.View) {
        val at = Markdown.lineEnd(editor.text, editor.text.length / 2); editor.select(at); val ms = ArrayList<Double>(); val main = ArrayList<Double>(); var n = 0
        fun one() {
            if (n == 70) { ms.subList(0, 10).clear(); main.subList(0, 10).clear(); ms.sort(); main.sort(); android.util.Log.i("BENCH", "$tag chars=${editor.text.length} edit+frame median=%.1f p90=%.1f | edit only median=%.1f".format(ms[30], ms[54], main[30])); return }
            val t = System.nanoTime(); val c = editor.selStart
            editor.apply(Markdown.Edit(StringBuilder(editor.text).insert(c, "а").toString(), c + 1)); main += (System.nanoTime() - t) / 1e6
            root.viewTreeObserver.registerFrameCommitCallback { root.post { ms += (System.nanoTime() - t) / 1e6; n++; root.postDelayed({ one() }, 40) } }; root.invalidate()
        }
        one()
    }
    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); o.putString("text", editor.text); o.putInt("a", editor.selStart); o.putInt("b", editor.selEnd) }

    companion object {
        const val SAMPLE = "# Спокойна неделя\n\nСпах до късно и отидох на **дълга разходка** в парка. Беше *студено и ясно*.\n\n![Пътеката зад парка](photo:1)\n\n- [x] кафе с Ана\n- [x] да си дочета книгата\n- [ ] без екрани след 21:00\n\n> Градът най-сетне беше тих.\n\n- хляб\n- мляко"
        fun longText(words: Int): String {
            val p = "Спах до късно и отидох на **дълга разходка** в парка, а после *кафе с Ана* и вкъщи."; val per = 15; val sb = StringBuilder("# Дълъг запис\n\n"); var n = 2
            while (n < words) { sb.append(p).append(' ').append(p).append("\n\n- [ ] задача номер $n\n- точка от списък\n\n"); n += per * 2 + 8 }
            return sb.toString()
        }
    }
}
