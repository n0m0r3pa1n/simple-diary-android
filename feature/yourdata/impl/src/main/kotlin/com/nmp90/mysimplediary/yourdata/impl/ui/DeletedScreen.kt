package com.nmp90.mysimplediary.yourdata.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.markdown.Markdown
import com.nmp90.mysimplediary.notes.api.domain.DeletedNote
import com.nmp90.mysimplediary.notes.api.domain.TrashRepository
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.yourdata.impl.R
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Inject @ViewModelKey @ContributesIntoMap(AppScope::class)
class DeletedViewModel(private val trash: TrashRepository) : ViewModel() {
    val deleted: StateFlow<List<DeletedNote>?> = trash.deleted.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun restore(id: Long) { viewModelScope.launch { trash.restore(id) } }
    fun erase(id: Long) { viewModelScope.launch { trash.erase(id) } }
}

@Composable internal fun DeletedRoute(onBack: () -> Unit, model: DeletedViewModel = metroViewModel()) {
    val deleted by model.deleted.collectAsStateWithLifecycle()
    deleted?.let { DeletedScreen(it, onBack, model::restore, model::erase) }
}

@Composable internal fun DeletedScreen(deleted: List<DeletedNote>, onBack: () -> Unit, onRestore: (Long) -> Unit, onErase: (Long) -> Unit) {
    var sure by rememberSaveable { mutableStateOf<Long?>(null) }
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (LocalDensity.current.fontScale <= 1.3f) Corner(Scene.Deleted, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.deleted_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 180.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item("about") { Text(if (deleted.isEmpty()) stringResource(R.string.deleted_none) else stringResource(R.string.deleted_about, TrashRepository.DAYS), Modifier.padding(horizontal = 4.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge) }
                items(deleted, { it.note.id }) { d -> Deleted(d, { onRestore(d.note.id) }) { sure = d.note.id } }
            }
        }
    }
    sure?.let { id -> AlertDialog({ sure = null }, { TextButton({ sure = null; onErase(id) }) { Text(stringResource(R.string.deleted_erase), color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton({ sure = null }) { Text(stringResource(R.string.deleted_keep)) } }, title = { Text(stringResource(R.string.deleted_sure)) }, text = { Text(stringResource(R.string.deleted_sure_detail)) }) }
}

@Composable private fun Deleted(d: DeletedNote, onRestore: () -> Unit, onErase: () -> Unit) = Surface(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp), MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) {
    Column(Modifier.padding(start = 18.dp, top = 12.dp, end = 10.dp, bottom = 6.dp)) {
        val title = Markdown.title(d.note.text); val words = Markdown.plain(Markdown.body(d.note.text))
        Text(pluralStringResource(R.plurals.deleted_left, d.daysLeft, d.daysLeft), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (title != null) Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(words.ifEmpty { if (title == null) stringResource(R.string.deleted_untitled) else "" }, style = EntryFont.Friendly.text(15), maxLines = 3, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth(), Arrangement.End, Alignment.CenterVertically) { IconButton(onErase, Modifier.size(48.dp)) { Icon(DiaryIcons.Delete, stringResource(R.string.deleted_erase), Modifier.size(22.dp), MaterialTheme.colorScheme.onSurfaceVariant) }; FilledTonalButton(onRestore, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.deleted_restore), style = MaterialTheme.typography.labelMedium) } }
    }
}
