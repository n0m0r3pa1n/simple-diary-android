package com.nmp90.mysimplediary.search.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.nmp90.mysimplediary.richtext.EntryCard
import com.nmp90.mysimplediary.search.api.ui.TagKey
import com.nmp90.mysimplediary.search.impl.R
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.monthInText
import com.nmp90.mysimplediary.ui.pastDayText
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable internal fun TagRoute(key: TagKey, onBack: () -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit, onWrite: () -> Unit, model: TagViewModel = assistedMetroViewModel<TagViewModel, TagViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle(); val entries = model.entries.collectAsLazyPagingItems()
    state?.let { TagScreen(it, entries, onBack, onOpen, onTag, onWrite) }
}

@Composable internal fun TagScreen(state: TagState, entries: LazyPagingItems<TagItem>, onBack: () -> Unit, onOpen: (Long) -> Unit, onTag: (String) -> Unit, onWrite: () -> Unit) = Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(state.tag, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium) }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 110.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item("size") { Text(if (state.all == 0) stringResource(R.string.tag_nothing, state.tag) else pluralStringResource(R.plurals.tag_size, state.all, state.all, state.thisMonth, monthInText(state.today)), Modifier.padding(horizontal = 4.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
            items(entries.itemCount, entries.itemKey { if (it is TagItem.Day) "day ${it.day}" else "entry ${(it as TagItem.Entry).entry.id}" }) { i -> when (val item = entries[i]) {
                is TagItem.Day -> Text(pastDayText(item.day, state.today), Modifier.padding(start = 4.dp, top = 10.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                is TagItem.Entry -> EntryCard(item.entry, { onOpen(item.entry.id) }, onTag)
                null -> Unit
            } }
        }
    }
    Surface(onWrite, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primary, shadowElevation = 4.dp) { Row(Modifier.heightIn(min = 56.dp).padding(start = 18.dp, end = 22.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Icon(DiaryIcons.Pen, null, Modifier.size(22.dp)); Text(stringResource(if (state.tag.startsWith("@")) R.string.tag_write_person else R.string.tag_write, state.tag), style = MaterialTheme.typography.labelLarge) } }
}
