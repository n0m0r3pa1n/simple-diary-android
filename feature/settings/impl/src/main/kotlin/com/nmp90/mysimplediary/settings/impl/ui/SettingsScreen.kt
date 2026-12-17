package com.nmp90.mysimplediary.settings.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.settings.api.domain.SettingsEntry
import com.nmp90.mysimplediary.settings.api.domain.SettingsGroup
import com.nmp90.mysimplediary.settings.impl.R
import com.nmp90.mysimplediary.settings.impl.domain.SettingsLine
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.ui.text
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable internal fun SettingsRoute(onOpen: (NavKey) -> Unit, model: SettingsViewModel = metroViewModel()) {
    val groups by model.groups.collectAsStateWithLifecycle()
    SettingsScreen(groups, onOpen, model::switch)
}

@Composable internal fun SettingsScreen(groups: Map<SettingsGroup, List<SettingsLine>>, onOpen: (NavKey) -> Unit, onSwitch: (SettingsLine, Boolean) -> Unit) {
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        // Large letters need the place of the hooks.
        val roomy = LocalDensity.current.fontScale <= 1.3f; if (roomy) Corner(Scene.Hall, Modifier.fillMaxSize().statusBarsPadding())
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 20.dp), Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_title), Modifier.padding(start = 4.dp, top = 20.dp, bottom = if (roomy) 62.dp else 12.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            for (line in groups[SettingsGroup.Offer].orEmpty()) Offer(line) { (line.entry.action as? SettingsEntry.Action.Open)?.let { onOpen(it.key) } }
            for ((group, lines) in groups) if (group != SettingsGroup.Offer) {
                SectionTitle(stringResource(group.title))
                DiaryCard { lines.forEachIndexed { i, line -> Line(line, i > 0, onOpen, onSwitch) } }
            }
        }
    }
}

@Composable private fun Line(line: SettingsLine, divided: Boolean, onOpen: (NavKey) -> Unit, onSwitch: (SettingsLine, Boolean) -> Unit) {
    val open = line.entry.action as? SettingsEntry.Action.Open
    DiaryRow(line.entry.title.text(), detail = line.detail?.text(), icon = line.entry.icon.image, divided = divided, onClick = open?.let { { onOpen(it.key) } }, checked = line.on, onChecked = { onSwitch(line, it) }) { line.badge?.let { Badge(it.text()) } }
}

@Composable private fun Offer(line: SettingsLine, onOpen: () -> Unit) = Surface(onOpen, Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
    Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(line.entry.title.text(), style = MaterialTheme.typography.titleSmall); line.detail?.let { Text(it.text(), style = MaterialTheme.typography.bodySmall) } }; Icon(DiaryIcons.Next, null, Modifier.size(20.dp)) }
}

private val SettingsGroup.title get() = when (this) {
    SettingsGroup.YourDay -> R.string.settings_your_day; SettingsGroup.HowItLooks -> R.string.settings_how_it_looks; SettingsGroup.Privacy -> R.string.settings_privacy
    SettingsGroup.YourData -> R.string.settings_your_data; SettingsGroup.About -> R.string.settings_about; SettingsGroup.Offer -> error("an offer has no title")
}

private val SettingsEntry.Icon.image get() = when (this) { SettingsEntry.Icon.Palette -> DiaryIcons.Palette; SettingsEntry.Icon.Home -> DiaryIcons.Home; SettingsEntry.Icon.Letter -> DiaryIcons.Letter; SettingsEntry.Icon.Question -> DiaryIcons.Question; SettingsEntry.Icon.Smile -> DiaryIcons.Smile; SettingsEntry.Icon.Bell -> DiaryIcons.Bell; SettingsEntry.Icon.Lock -> DiaryIcons.Lock; SettingsEntry.Icon.Hidden -> DiaryIcons.Hidden; SettingsEntry.Icon.Data -> DiaryIcons.Share; SettingsEntry.Icon.Deleted -> DiaryIcons.Delete; SettingsEntry.Icon.Card -> DiaryIcons.Card; SettingsEntry.Icon.Icons -> DiaryIcons.Icons; SettingsEntry.Icon.Cloud -> DiaryIcons.Cloud }
