package com.nmp90.mysimplediary.plus.impl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nmp90.mysimplediary.plus.api.ui.PlusKey.Wanted
import com.nmp90.mysimplediary.plus.impl.R
import com.nmp90.mysimplediary.ui.MainButton

/** Says what the person has touched and that nothing of theirs is locked. Buying comes here in phase 2. */
@Composable internal fun PlusSheet(wanted: Wanted, onClose: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp), Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.plus_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(when (wanted) { Wanted.Place -> R.string.plus_place; Wanted.Background -> R.string.plus_background; Wanted.Font -> R.string.plus_font; Wanted.Photos -> R.string.plus_photos }), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.plus_soon), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MainButton(stringResource(R.string.plus_close), onClose, Modifier.padding(top = 8.dp))
    }
}
