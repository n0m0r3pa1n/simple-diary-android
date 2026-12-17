package com.nmp90.mysimplediary.backup.impl.ui

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.backup.impl.R
import com.nmp90.mysimplediary.backup.impl.domain.Copy
import com.nmp90.mysimplediary.backup.impl.domain.Passwords
import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.MainButton
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.io.FileOutputStream

internal class BackupActions(
    val onBack: () -> Unit = {}, val onGo: (Step) -> Unit = {}, val onPassword: (String) -> Unit = {}, val onStartOver: () -> Unit = {}, val onRestore: () -> Unit = {}, val onTurnOn: () -> Unit = {}, val onTurnOff: () -> Unit = {}, val onNow: () -> Unit = {}, val onConnect: () -> Unit = {}, val onWifi: (Boolean) -> Unit = {},
    val onCopies: () -> Unit = {}, val onBringBack: (Copy) -> Unit = {}, val onNewPassword: (String) -> Unit = {}, val onNewWords: () -> Unit = {}, val onSaveWords: () -> Unit = {}, val onPrint: () -> Unit = {}, val onPlus: () -> Unit = {},
)

@Composable internal fun BackupRoute(onBack: () -> Unit, onRestore: () -> Unit, onPlus: () -> Unit, model: BackupViewModel = metroViewModel()) {
    val page by model.page.collectAsStateWithLifecycle(); val activity = LocalActivity.current; val context = LocalContext.current; Asking(model.gate)
    val title = stringResource(R.string.backup_words_file); val words = page?.words.orEmpty()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { at -> if (at != null) runCatching { context.contentResolver.openOutputStream(at)?.use { it.write(onPaper(title, words).encodeToByteArray()) } } }
    val back = { if (!model.back()) onBack() }; BackHandler(page?.step !in setOf(null, Step.Home, Step.Password)) { back() }
    page?.let { BackupScreen(it, BackupActions(back, model::go, { p -> model.password(p, activity) }, model::startOver, onRestore, model::turnOn, model::turnOff, model::send, { model.connectAgain(activity) }, model::wifiOnly, model::copies, model::bringBack, model::change, model::changeWords, { save.launch("diary-words.txt") }, { context.print(title, words) }, onPlus)) }
}

@Composable internal fun BackupScreen(page: BackupPage, actions: BackupActions) = when (page.step) {
    Step.Password -> if (!page.plus) WithPlus(actions) else PasswordPage(page, true, actions.onBack, actions.onPassword, actions.onRestore)
    Step.NewPassword -> PasswordPage(page, false, actions.onBack, actions.onNewPassword, null)
    Step.Words -> WordsPage(page, true, actions, actions.onTurnOn)
    Step.NewWords -> WordsPage(page, false, actions, actions.onNewWords)
    Step.Found -> Found(page, actions); Step.Home -> Home(page, actions); Step.Copies -> Earlier(page, actions); Step.Keys -> Keys(page, actions)
}

/** Bringing a diary back is for everyone, so the way to it is here too. */
@Composable private fun WithPlus(actions: BackupActions) = Page(stringResource(R.string.backup_title), actions.onBack, Scene.BackupPassword, { MainButton(stringResource(R.string.backup_see_plus), actions.onPlus); TextButton(actions.onRestore, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.backup_have_one)) } }) {
    Head(stringResource(R.string.backup_intro)); Quiet(stringResource(R.string.backup_password_about)); Quiet(stringResource(R.string.backup_intro_plus))
}

@Composable private fun Steps(now: Int) = Row(Modifier.padding(start = 4.dp), Arrangement.spacedBy(6.dp)) { for (i in 1..2) Box(Modifier.width(44.dp).heightIn(min = 6.dp).background(if (i <= now) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))) }

@Composable private fun PasswordPage(page: BackupPage, first: Boolean, onBack: () -> Unit, onDone: (String) -> Unit, onRestore: (() -> Unit)?) {
    val typed = rememberTextFieldState(); val repeated = rememberTextFieldState(); val one = typed.text.toString(); val two = repeated.text.toString(); val good = Passwords.goodEnough(one); val same = one.trim() == two.trim()
    Page(stringResource(R.string.backup_title), onBack, Scene.BackupPassword, {
        if (page.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        MainButton(stringResource(if (first) R.string.backup_continue else R.string.backup_change_password), { onDone(one) }, enabled = good && same && !page.busy)
        if (onRestore != null) TextButton(onRestore, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.backup_have_one)) }
    }) {
        if (first) Steps(1)
        Head(stringResource(if (first) R.string.backup_password_title else R.string.backup_new_password)); Quiet(stringResource(R.string.backup_password_about))
        Secret(typed, stringResource(R.string.backup_password), stringResource(R.string.backup_password_hint), last = false)
        Secret(repeated, stringResource(R.string.backup_again)) { if (good && same) onDone(one) }
        if (two.isNotEmpty() && !same && two.length >= one.length) Wrong(stringResource(R.string.backup_not_same))
        page.failed?.let { Wrong(stringResource(it.said)) }
        Quiet(stringResource(if (first) R.string.backup_password_warning else R.string.backup_new_password_about))
    }
}

@Composable private fun WordsPage(page: BackupPage, first: Boolean, actions: BackupActions, onDone: () -> Unit) {
    var saved by rememberSaveable { mutableStateOf(false) }
    Page(stringResource(R.string.backup_title), actions.onBack, null, { if (page.busy) LinearProgressIndicator(Modifier.fillMaxWidth()); MainButton(stringResource(if (first) R.string.backup_turn_on else R.string.backup_use_words), onDone, enabled = saved && !page.busy) }) {
        if (first) Steps(2)
        Head(stringResource(R.string.backup_words_title)); Quiet(stringResource(R.string.backup_words_about)); Words(page.words)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Way(stringResource(R.string.backup_save_file), Modifier.weight(1f), actions.onSaveWords); Way(stringResource(R.string.backup_print), Modifier.weight(1f), actions.onPrint) }
        DiaryCard { DiaryRow(stringResource(R.string.backup_saved), detail = stringResource(R.string.backup_saved_detail), icon = DiaryIcons.Lock, checked = saved, onChecked = { saved = it }) }
        page.failed?.let { Wrong(stringResource(it.said)) }
    }
}

@Composable private fun Way(text: String, modifier: Modifier, onGo: () -> Unit) = Surface(onGo, modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) { Box(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), Alignment.Center) { Text(text, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center) } }

@Composable private fun Words(words: List<String>) = DiaryCard { val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2; Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
    words.withIndex().chunked(columns).forEach { row -> Row { for ((i, w) in row) Row(Modifier.weight(1f), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Text("${i + 1}", Modifier.width(22.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall); Text(w, style = MaterialTheme.typography.titleLarge) } } }
} }

/** There are copies already, perhaps from the phone before this one. */
@Composable private fun Found(page: BackupPage, actions: BackupActions) {
    var sure by rememberSaveable { mutableStateOf(false) }
    Page(stringResource(R.string.backup_title), actions.onBack, Scene.Restore, { MainButton(stringResource(R.string.restore_title), actions.onRestore); TextButton({ sure = true }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.backup_start_over), color = MaterialTheme.colorScheme.error) } }) {
        Head(stringResource(R.string.restore_found)); page.copies.firstOrNull()?.let { Quiet(stringResource(R.string.backup_found_about, momentText(it.at, page.today), pluralStringResource(R.plurals.backup_entries, it.copy.entries, it.copy.entries))) }; Quiet(stringResource(R.string.backup_found_more))
    }
    if (sure) Sure(R.string.backup_start_over, R.string.backup_start_over_sure, { sure = false }) { sure = false; actions.onStartOver() }
}

@Composable private fun Home(page: BackupPage, actions: BackupActions) {
    var sure by rememberSaveable { mutableStateOf(false) }; val b = page.backup; val problem = if (page.busy) null else page.failed ?: b.problem; val last = page.last; val photos = b.last?.photos ?: 0; val entries = b.last?.entries ?: 0
    Page(stringResource(R.string.backup_title), actions.onBack, null) {
        DiaryCard { Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Face(Character.Cloud, if (problem != null) Level.Okay else Level.Great, size = 84.dp)
            Text(stringResource(if (page.busy) R.string.backup_working else if (problem == Outcome.Reason.NotAllowed) R.string.backup_broken else if (problem != null) R.string.backup_not_sent else if (last == null) R.string.backup_none_yet else R.string.backup_safe), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            if (last != null) Text(stringResource(if (problem != null) R.string.backup_last else R.string.backup_now_about, momentText(last, page.today), pluralStringResource(R.plurals.backup_entries, entries, entries), pluralStringResource(R.plurals.backup_photos, photos, photos)), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            if (problem != null) Wrong(stringResource(if (problem == Outcome.Reason.NotAllowed) R.string.backup_broken_about else problem.said))
            if (page.busy) CircularProgressIndicator() else if (!page.plus) { Text(stringResource(R.string.backup_without_plus), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center); MainButton(stringResource(R.string.backup_see_plus), actions.onPlus) }
            else if (problem == Outcome.Reason.NotAllowed) MainButton(stringResource(R.string.backup_connect), actions.onConnect) else MainButton(stringResource(R.string.backup_now), actions.onNow)
        } }
        DiaryCard {
            DiaryRow(stringResource(R.string.backup_wifi), detail = stringResource(R.string.backup_wifi_detail), icon = DiaryIcons.Cloud, checked = b.wifiOnly, onChecked = actions.onWifi)
            DiaryRow(stringResource(R.string.backup_copies), detail = stringResource(R.string.backup_copies_detail), icon = DiaryIcons.Recent, divided = true, onClick = actions.onCopies)
            DiaryRow(stringResource(R.string.backup_keys), detail = stringResource(R.string.backup_keys_detail), icon = DiaryIcons.Lock, divided = true, onClick = { actions.onGo(Step.Keys) })
        }
        Text(stringResource(R.string.backup_where), Modifier.padding(horizontal = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        TextButton({ sure = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !page.busy) { Text(stringResource(R.string.backup_turn_off), color = MaterialTheme.colorScheme.error) }
    }
    if (sure) Sure(R.string.backup_turn_off, R.string.backup_turn_off_sure, { sure = false }) { sure = false; actions.onTurnOff() }
}

@Composable private fun Sure(title: Int, about: Int, onClose: () -> Unit, onYes: () -> Unit) = AlertDialog(onClose, { TextButton(onYes) { Text(stringResource(R.string.backup_yes_delete), color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClose) { Text(stringResource(R.string.backup_cancel)) } }, title = { Text(stringResource(title)) }, text = { Text(stringResource(about)) })

@Composable private fun Earlier(page: BackupPage, actions: BackupActions) {
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }; val copy = page.copies.firstOrNull { it.copy.name == chosen }
    Page(stringResource(R.string.backup_copies), actions.onBack, Scene.Restore, { if (page.busy) LinearProgressIndicator(Modifier.fillMaxWidth()); if (copy != null) MainButton(stringResource(R.string.backup_bring_back), { actions.onBringBack(copy.copy) }, enabled = !page.busy) }) {
        Quiet(stringResource(R.string.restore_nothing_lost)); if (page.copies.isNotEmpty()) Copies(page.copies, chosen, page.today) { chosen = it.name }
        if (page.done) Quiet(stringResource(R.string.backup_brought)); page.failed?.let { Wrong(stringResource(it.said)) }
    }
}

@Composable private fun Keys(page: BackupPage, actions: BackupActions) = Page(stringResource(R.string.backup_keys), actions.onBack, null) {
    if (page.done) Quiet(stringResource(R.string.backup_changed))
    if (page.words.isNotEmpty()) { Quiet(stringResource(R.string.backup_words_about)); Words(page.words) } else Quiet(stringResource(R.string.backup_words_unknown))
    DiaryCard { DiaryRow(stringResource(R.string.backup_new_password), icon = DiaryIcons.Lock, onClick = { actions.onGo(Step.NewPassword) }); DiaryRow(stringResource(R.string.backup_new_words), detail = stringResource(R.string.backup_new_words_detail), icon = DiaryIcons.Another, divided = true, onClick = { actions.onGo(Step.NewWords) }) }
}

private fun onPaper(title: String, words: List<String>) = title + "\n\n" + words.withIndex().joinToString("\n") { (i, w) -> "${i + 1}. $w" } + "\n"

/** One sheet with the words, for a drawer. */
private fun Context.print(title: String, words: List<String>) {
    getSystemService(PrintManager::class.java)?.print(title, object : PrintDocumentAdapter() {
        override fun onLayout(old: PrintAttributes?, new: PrintAttributes?, cancel: CancellationSignal?, call: LayoutResultCallback, extras: Bundle?) = call.onLayoutFinished(PrintDocumentInfo.Builder("diary-words.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(1).build(), true)
        override fun onWrite(pages: Array<out PageRange>?, to: ParcelFileDescriptor, cancel: CancellationSignal?, call: WriteResultCallback) {
            val pdf = PdfDocument(); val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create()); val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 20f }
            onPaper(title, words).lines().forEachIndexed { i, line -> page.canvas.drawText(line, 72f, 96f + i * 34f, pen) }; pdf.finishPage(page); FileOutputStream(to.fileDescriptor).use(pdf::writeTo); pdf.close(); call.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        }
    }, null)
}
