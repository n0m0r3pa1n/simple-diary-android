package com.nmp90.mysimplediary.editor.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.editor.impl.R
import com.nmp90.mysimplediary.editor.impl.domain.Questions
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.plus.api.domain.Plus
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.ui.SheetPage
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StartersState(val on: Boolean = true, val questions: List<String> = emptyList(), val templates: List<String> = emptyList(), val plus: Boolean = false)

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class StartersViewModel(private val questions: Questions, plus: Plus) : ViewModel() {
    val state: StateFlow<StartersState?> = combine(questions.on, questions.questions, questions.templates, plus.active, ::StartersState).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun set(on: Boolean) { viewModelScope.launch { questions.set(on) } }
    /** Puts [text] at the place [at], at the end when there is none, or takes it away when nothing is left of it. */
    fun question(at: Int?, text: String) { viewModelScope.launch { questions.setQuestions(questions.questions.first().with(at, text.trim().replace('\n', ' '))) } }
    fun template(at: Int?, text: String) { viewModelScope.launch { questions.setTemplates(questions.templates.first().with(at, text.trimEnd('\n').trimStart())) } }
    private fun List<String>.with(at: Int?, text: String): List<String> = toMutableList().apply { if (at == null || at !in indices) { if (text.isNotBlank()) add(text) } else if (text.isBlank()) removeAt(at) else set(at, text) }
}

@Composable internal fun StartersRoute(onBack: () -> Unit, onPlus: (Wanted) -> Unit, model: StartersViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    state?.let { StartersScreen(it, onBack, onPlus, model::set, model::question, model::template) }
}

private enum class Kind { Question, Template }

@Composable internal fun StartersScreen(state: StartersState, onBack: () -> Unit, onPlus: (Wanted) -> Unit, onSwitch: (Boolean) -> Unit, onQuestion: (Int?, String) -> Unit, onTemplate: (Int?, String) -> Unit) {
    var kind by rememberSaveable { mutableStateOf<Kind?>(null) }; var at by rememberSaveable { mutableStateOf<Int?>(null) }
    fun open(k: Kind, place: Int?) { kind = k; at = place }
    Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.starters_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), Arrangement.spacedBy(12.dp)) {
            DiaryCard { DiaryRow(stringResource(R.string.starters_ask), detail = stringResource(R.string.starters_ask_detail), icon = DiaryIcons.Question, checked = state.on, onChecked = onSwitch) }
            SectionTitle(stringResource(R.string.starters_yours)); if (state.questions.isNotEmpty()) Quiet(stringResource(R.string.starters_first))
            DiaryCard {
                state.questions.forEachIndexed { i, q -> DiaryRow(q, divided = i > 0, onClick = { open(Kind.Question, i) }) }
                Add(stringResource(R.string.starters_add_question), state, state.questions.isNotEmpty()) { if (state.plus) open(Kind.Question, null) else onPlus(Wanted.Questions) }
            }
            SectionTitle(stringResource(R.string.starters_templates)); Quiet(stringResource(R.string.starters_templates_about))
            DiaryCard {
                for ((i, t) in stringArrayResource(R.array.starters_diary).withIndex()) DiaryRow(Markdown.title(t).orEmpty(), detail = preview(t), divided = i > 0) { if (!state.plus) Badge(stringResource(R.string.starters_plus)) }
                state.templates.forEachIndexed { i, t -> DiaryRow(Markdown.title(t) ?: preview(t), detail = if (Markdown.title(t) == null) null else preview(t), divided = true, onClick = { open(Kind.Template, i) }) }
                Add(stringResource(R.string.starters_add_template), state, true) { if (state.plus) open(Kind.Template, null) else onPlus(Wanted.Templates) }
            }
            Box(Modifier.heightIn(min = 12.dp))
        }
    }
    val k = kind; if (k != null) Edit(k, (if (k == Kind.Question) state.questions else state.templates).getOrNull(at ?: -1), { kind = null }) { text -> if (k == Kind.Question) onQuestion(at, text) else onTemplate(at, text); kind = null }
}

@Composable private fun Quiet(text: String) = Text(text, Modifier.padding(start = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
@Composable private fun Add(title: String, state: StartersState, divided: Boolean, onAdd: () -> Unit) = DiaryRow(title, icon = DiaryIcons.Plus, divided = divided, arrow = false, onClick = onAdd) { if (!state.plus) Badge(stringResource(R.string.starters_plus)) }
private fun preview(template: String) = Markdown.readable(Markdown.body(template)).lines().map { it.trim() }.filter { l -> l.any(Char::isLetter) }.joinToString(" · ").take(90)

@Composable private fun Edit(kind: Kind, was: String?, onClose: () -> Unit, onDone: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(was.orEmpty()) }; val question = kind == Kind.Question
    AlertDialog(onClose, { TextButton({ onDone(text) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.starters_keep)) } },
        dismissButton = { if (was != null) TextButton({ onDone("") }) { Text(stringResource(R.string.starters_remove), color = MaterialTheme.colorScheme.error) } else TextButton(onClose) { Text(stringResource(R.string.starters_cancel)) } },
        title = { Text(stringResource(if (question) R.string.starters_question else R.string.starters_template)) },
        text = { OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(if (question) R.string.starters_question_hint else R.string.starters_template_hint)) }, minLines = if (question) 1 else 5, maxLines = if (question) 3 else 9) })
}

/** To begin an empty entry with. Locked ones can be read here too; pressing them leads to Plus. */
@Composable internal fun TemplatesSheet(own: List<String>, plus: Boolean, onPick: (String) -> Unit) = SheetPage(stringResource(R.string.starters_templates)) {
    Column {
        for ((i, t) in (stringArrayResource(R.array.starters_diary).toList().map { it to false } + own.map { it to true }).withIndex()) DiaryRow(Markdown.title(t.first) ?: preview(t.first), detail = preview(t.first), divided = i > 0, arrow = false, onClick = { onPick(t.first) }) { if (!plus && !t.second) Badge(stringResource(R.string.starters_plus)) }
    }
}
