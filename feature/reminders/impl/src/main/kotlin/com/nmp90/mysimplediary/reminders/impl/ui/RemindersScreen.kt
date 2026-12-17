package com.nmp90.mysimplediary.reminders.impl.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.art.Character
import com.nmp90.mysimplediary.art.Corner
import com.nmp90.mysimplediary.art.Face
import com.nmp90.mysimplediary.art.Level
import com.nmp90.mysimplediary.art.Scene
import com.nmp90.mysimplediary.reminders.api.domain.Reminder
import com.nmp90.mysimplediary.reminders.impl.R
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Badge
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryRow
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.ui.firstWeekday
import com.nmp90.mysimplediary.ui.weekdayText
import com.nmp90.mysimplediary.ui.timeText
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

private const val NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

@Composable internal fun RemindersRoute(onBack: () -> Unit, onPlus: () -> Unit, model: RemindersViewModel = metroViewModel()) {
    val state by model.state.collectAsStateWithLifecycle(); val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { model.look() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.look() }
    state?.let { s -> fun askIfNeeded() { if (!s.allowed && Build.VERSION.SDK_INT >= 33) ask.launch(NOTIFICATIONS) }
        RemindersScreen(s, onBack, { context.openNotificationSettings() }, { if (s.plus) { model.add(); askIfNeeded() } else onPlus() }, model::remove) { r, how -> model.change(r.id, how); if (!r.on && how(r).on) askIfNeeded() }
    }
}

private fun Context.openNotificationSettings() = startActivity((if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName) else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

@Composable internal fun RemindersScreen(state: RemindersState, onBack: () -> Unit, onSettings: () -> Unit, onAdd: () -> Unit = {}, onRemove: (Int) -> Unit = {}, onChange: (Reminder, (Reminder) -> Reminder) -> Unit) {
    var picking by rememberSaveable { mutableStateOf<Int?>(null) }
    Box(Modifier.fillMaxSize().background(Diary.colors.room)) {
        if (LocalDensity.current.fontScale <= 1.3f && state.all.size == 1) Corner(Scene.Evening, Modifier.fillMaxSize(), alignment = Alignment.BottomCenter)
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.reminders_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
                for (r in state.all) One(r, { picking = r.id }, { onRemove(r.id) }) { how -> onChange(r, how) }
                if (state.all.any { it.on } && !state.allowed) Surface(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer) { Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)) { Text(stringResource(R.string.reminders_not_allowed), style = MaterialTheme.typography.bodyMedium); TextButton(onSettings, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.reminders_allow)) } } }
                if (state.all.size < Reminder.MOST) DiaryCard { DiaryRow(stringResource(R.string.reminders_add), icon = DiaryIcons.Plus, arrow = false, onClick = onAdd) { if (!state.plus) Badge(stringResource(R.string.reminders_plus)) } }
                SectionTitle(stringResource(R.string.reminders_what))
                DiaryCard { Row(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Face(Character.Cat, Level.Good, size = 46.dp); Column { Text(stringResource(R.string.reminders_says), style = MaterialTheme.typography.titleSmall); Text(stringResource(R.string.reminders_says_more), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) } } }
                Box(Modifier.size(170.dp))
            }
        }
    }
    state.all.firstOrNull { it.id == picking }?.let { r -> PickTime(r.time, { picking = null }) { t -> picking = null; onChange(r) { it.copy(time = t) } } }
}

@Composable private fun One(r: Reminder, onPick: () -> Unit, onRemove: () -> Unit, onChange: ((Reminder) -> Reminder) -> Unit) =
    DiaryCard {
        DiaryRow(stringResource(r.part), checked = r.on, onChecked = { on -> onChange { it.copy(on = on) } })
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            Round(DiaryIcons.Minus, stringResource(R.string.reminders_earlier)) { onChange { it.copy(time = it.time.plus(-STEP)) } }
            val said = stringResource(R.string.reminders_time, timeText(r.time)); Text(timeText(r.time), Modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { onPick() }.semantics { contentDescription = said }.padding(horizontal = 8.dp), style = MaterialTheme.typography.displayMedium, maxLines = 1)
            Round(DiaryIcons.Plus, stringResource(R.string.reminders_later)) { onChange { it.copy(time = it.time.plus(STEP)) } }
        }
        Days(r) { d -> onChange { it.copy(days = if (d in it.days) it.days - d else it.days + d) } }
        DiaryRow(stringResource(R.string.reminders_skip), detail = stringResource(R.string.reminders_skip_detail), icon = DiaryIcons.Check, divided = true, checked = r.skipWritten, onChecked = { on -> onChange { it.copy(skipWritten = on) } })
        if (r.id != Reminder.FIRST) DiaryRow(stringResource(R.string.reminders_remove), icon = DiaryIcons.Delete, divided = true, arrow = false, color = MaterialTheme.colorScheme.error, onClick = onRemove)
    }

private const val STEP = 15
private fun LocalTime.plus(minutes: Int) = ((hour * 60 + minute + minutes + 24 * 60) % (24 * 60)).let { LocalTime(it / 60, it % 60) }
internal val Reminder.part get() = when (time.hour) { in 4..11 -> R.string.reminders_morning; in 12..17 -> R.string.reminders_afternoon; else -> R.string.reminders_evening }

@Composable private fun Round(icon: ImageVector, name: String, onPress: () -> Unit) = Surface(onPress, shape = CircleShape, color = Diary.colors.soft, contentColor = MaterialTheme.colorScheme.onSurface) { Box(Modifier.size(52.dp), Alignment.Center) { Icon(icon, name, Modifier.size(22.dp)) } }

@Composable private fun Days(r: Reminder, onPress: (DayOfWeek) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween) {
    val begins = firstWeekday()
    for (i in 0..6) { val j = begins.plus(i.toLong()); val d = DayOfWeek(j.value); val on = d in r.days; val name = weekdayText(j, whole = true)
        Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).toggleable(on, role = Role.Checkbox) { onPress(d) }.semantics { contentDescription = name }, Alignment.Center) { Box(Modifier.size(42.dp).background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, CircleShape), Alignment.Center) { Text(weekdayText(j), Modifier.clearAndSetSemantics {}, color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun PickTime(time: LocalTime, onClose: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(time.hour, time.minute, android.text.format.DateFormat.is24HourFormat(LocalContext.current))
    AlertDialog(onClose, { TextButton({ onPick(LocalTime(state.hour, state.minute)) }) { Text(stringResource(R.string.reminders_set)) } }, dismissButton = { TextButton(onClose) { Text(stringResource(R.string.reminders_cancel)) } }, title = { Text(stringResource(R.string.reminders_when)) }, text = { TimeInput(state) })
}
