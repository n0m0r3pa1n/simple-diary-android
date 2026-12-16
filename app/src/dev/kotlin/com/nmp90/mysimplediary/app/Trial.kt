package com.nmp90.mysimplediary.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilledTonalButton
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import com.nmp90.mysimplediary.tracking.api.ui.TrackKey
import com.nmp90.mysimplediary.ui.text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.editor.api.ui.EditorKey
import com.nmp90.mysimplediary.navigation.Navigator
import com.nmp90.mysimplediary.navigation.Screen
import com.nmp90.mysimplediary.navigation.Tab
import com.nmp90.mysimplediary.navigation.screen
import com.nmp90.mysimplediary.notes.api.domain.NotesSearch
import com.nmp90.mysimplediary.notes.api.domain.SearchQuery
import com.nmp90.mysimplediary.richtext.Backdrop
import com.nmp90.mysimplediary.richtext.EntryFont
import com.nmp90.mysimplediary.richtext.EntryText
import com.nmp90.mysimplediary.richtext.Inks
import com.nmp90.mysimplediary.richtext.OnBackdrop
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.MainButton
import com.nmp90.mysimplediary.ui.dayText
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** A way to the editor for trying it on a phone, only in the dev build. It goes away when the journal comes (1.7). */
@Serializable data object TrialKey : NavKey

@ContributesTo(AppScope::class) @BindingContainer
object Trial {
    @Provides @IntoSet fun tab(): Tab = Tab(TrialKey, 99, Words.Plain("Проба"), DiaryIcons.Pen)
    @Provides @IntoSet fun trial(search: NotesSearch, trackers: Trackers, navigator: () -> Navigator): Screen<*> = screen<TrialKey> { Entries(search, trackers, { navigator().goTo(TrackKey(it)) }) { navigator().goTo(EditorKey(it)) } }
}

@Composable private fun Entries(search: NotesSearch, trackers: Trackers, onTrack: (String) -> Unit, onOpen: (Long?) -> Unit) {
    val found by remember(search) { search.search(SearchQuery(to = LocalDate(9999, 1, 1))) }.collectAsState(emptyList()); val mine by trackers.mine.collectAsState(emptyList()); val all by trackers.all.collectAsState(emptyList())
    Box(Modifier.fillMaxSize().statusBarsPadding(), Alignment.BottomCenter) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { item { Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { for (t in mine) FilledTonalButton({ onTrack(t.id) }) { Text(t.name.text()) } } }; items(found, { it.note.id }) { hit ->
            val n = hit.note; val backdrop = Backdrop.of(n.background)
            DiaryCard { Column(Modifier.clickable { onOpen(n.id) }.padding(vertical = 10.dp), Arrangement.spacedBy(6.dp)) {
                n.track?.let { t -> all.firstOrNull { it.id == t.tracker }?.let { Face(Character.of(it.character) ?: Character.Cat, Level.of(t.level)!!, tint = it.tint) } }
                Text(dayText(n.day) + "  " + n.tags.joinToString(" "), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                if (backdrop == null) EntryText(n.text, font = EntryFont.of(n.font)) else OnBackdrop(backdrop, 0, Modifier.padding(12.dp)) { EntryText(n.text, Modifier, EntryFont.of(n.font), inks = Inks.on(backdrop)) }
            } }
        } }
        MainButton("Нов запис", { onOpen(null) }, Modifier.padding(16.dp))
    }
}
