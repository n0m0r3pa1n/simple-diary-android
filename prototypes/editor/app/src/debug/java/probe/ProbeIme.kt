package probe

import android.inputmethodservice.InputMethodService
import android.view.View

/** A keyboard without keys, driven by the tests through the same system path as any other keyboard. */
class ProbeIme : InputMethodService() {
    override fun onCreate() { super.onCreate(); it = this }
    override fun onDestroy() { it = null; super.onDestroy() }
    override fun onCreateInputView(): View = android.widget.FrameLayout(this).apply { addView(View(context), android.widget.FrameLayout.LayoutParams(-1, 600)) }
    override fun onEvaluateFullscreenMode() = false
    override fun onStartInput(a: android.view.inputmethod.EditorInfo, restarting: Boolean) { super.onStartInput(a, restarting); android.util.Log.i("ProbeIme", "start ${a.packageName} type=${a.inputType} sel=${a.initialSelStart} restarting=$restarting") }
    override fun onFinishInput() { super.onFinishInput(); android.util.Log.i("ProbeIme", "finish") }
    companion object { @Volatile var it: ProbeIme? = null }
}
