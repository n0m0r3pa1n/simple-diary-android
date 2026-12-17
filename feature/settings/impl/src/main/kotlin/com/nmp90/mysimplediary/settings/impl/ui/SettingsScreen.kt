package com.nmp90.mysimplediary.settings.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
        Corner(Scene.Hall, Modifier.fillMaxSize().statusBarsPadding())
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 20.dp), Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_title), Modifier.padding(start = 4.dp, top = 20.dp, bottom = 62.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            for ((group, lines) in groups) {
                SectionTitle(stringResource(group.title))
                DiaryCard { lines.forEachIndexed { i, line -> Line(line, i > 0, onOpen, onSwitch) } }
            }
        }
    }
}

@Composable private fun Line(line: SettingsLine, divided: Boolean, onOpen: (NavKey) -> Unit, onSwitch: (SettingsLine, Boolean) -> Unit) {
    val open = line.entry.action as? SettingsEntry.Action.Open
    DiaryRow(line.entry.title.text(), detail = line.detail?.text(), icon = line.entry.icon.image, divided = divided, onClick = open?.let { { onOpen(it.key) } }, checked = line.on, onChecked = { onSwitch(line, it) })
}

private val SettingsGroup.title get() = when (this) {
    SettingsGroup.YourDay -> R.string.settings_your_day; SettingsGroup.HowItLooks -> R.string.settings_how_it_looks; SettingsGroup.Privacy -> R.string.settings_privacy
    SettingsGroup.YourData -> R.string.settings_your_data; SettingsGroup.About -> R.string.settings_about
}

private val SettingsEntry.Icon.image get() = when (this) { SettingsEntry.Icon.Palette -> DiaryIcons.Palette; SettingsEntry.Icon.Home -> DiaryIcons.Home; SettingsEntry.Icon.Letter -> DiaryIcons.Letter; SettingsEntry.Icon.Question -> DiaryIcons.Question; SettingsEntry.Icon.Smile -> DiaryIcons.Smile; SettingsEntry.Icon.Bell -> DiaryIcons.Bell; SettingsEntry.Icon.Lock -> DiaryIcons.Lock; SettingsEntry.Icon.Hidden -> DiaryIcons.Hidden; SettingsEntry.Icon.Data -> DiaryIcons.Share; SettingsEntry.Icon.Deleted -> DiaryIcons.Delete }
