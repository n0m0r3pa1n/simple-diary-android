package com.nmp90.mysimplediary.yourdata.impl.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.ui.BackButton
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryCard
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.SectionTitle
import com.nmp90.mysimplediary.yourdata.impl.R

private class Fact(val icon: ImageVector, val title: Int, val more: Int)

/** Says what the app really does, and no more. Whoever adds something that leaves the phone adds a line here too. */
@Composable internal fun PrivacyScreen(onBack: () -> Unit) = Column(Modifier.fillMaxSize().background(Diary.colors.room).statusBarsPadding()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { BackButton(onBack); Text(stringResource(R.string.privacy_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall) }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(), Arrangement.spacedBy(10.dp)) {
        Facts(R.string.privacy_stays, Fact(DiaryIcons.Journal, R.string.privacy_entries, R.string.privacy_entries_more), Fact(DiaryIcons.Picture, R.string.privacy_photos, R.string.privacy_photos_more), Fact(DiaryIcons.Insights, R.string.privacy_insights, R.string.privacy_insights_more), Fact(DiaryIcons.Hidden, R.string.privacy_nobody, R.string.privacy_nobody_more))
        Facts(R.string.privacy_leaves, Fact(DiaryIcons.Cloud, R.string.privacy_backup, R.string.privacy_backup_more), Fact(DiaryIcons.Microphone, R.string.privacy_voice, R.string.privacy_voice_more), Fact(DiaryIcons.Card, R.string.privacy_shop, R.string.privacy_shop_more), Fact(DiaryIcons.Question, R.string.privacy_ai, R.string.privacy_ai_more), Fact(DiaryIcons.Recent, R.string.privacy_android, R.string.privacy_android_more))
        Facts(R.string.privacy_yours, Fact(DiaryIcons.Share, R.string.privacy_take, R.string.privacy_take_more), Fact(DiaryIcons.Delete, R.string.privacy_delete, R.string.privacy_delete_more))
        Box(Modifier.size(12.dp))
    }
}

@Composable private fun Facts(title: Int, vararg facts: Fact) { SectionTitle(stringResource(title)); DiaryCard { Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(16.dp)) { for (f in facts) Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(14.dp)) {
    Box(Modifier.size(40.dp).background(Diary.colors.soft, CircleShape), Alignment.Center) { Icon(f.icon, null, Modifier.size(20.dp)) }
    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Text(stringResource(f.title), style = MaterialTheme.typography.titleSmall); Text(stringResource(f.more), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
} } } }
