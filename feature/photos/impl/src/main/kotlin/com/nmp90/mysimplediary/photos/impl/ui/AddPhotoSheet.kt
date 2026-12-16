package com.nmp90.mysimplediary.photos.impl.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.base.Outcome.Reason
import com.nmp90.mysimplediary.photos.api.ui.AddPhotoKey
import com.nmp90.mysimplediary.photos.impl.R
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.SheetPage
import com.nmp90.mysimplediary.ui.Tiles
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable internal fun AddPhotoRoute(key: AddPhotoKey, onDone: () -> Unit, model: AddPhotoViewModel = assistedMetroViewModel<AddPhotoViewModel, AddPhotoViewModel.Factory> { create(key) }) {
    val state by model.state.collectAsStateWithLifecycle()
    // The camera may need so much memory that the system closes the diary meanwhile; the address must still be known.
    var film by rememberSaveable { mutableStateOf<String?>(null) }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) model.add(it.toString(), onDone) }
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken -> film?.let { if (taken) model.add(it, onDone) }; film = null }
    AddPhotoSheet(state, model.canTake, { model.film().let { film = it; take.launch(it.toUri()) } }, { choose.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
}

@Composable internal fun AddPhotoSheet(state: AddPhotoState, canTake: Boolean, onTake: () -> Unit, onChoose: () -> Unit) = SheetPage(stringResource(R.string.photo_title)) {
    if (state.busy) Column(Modifier.fillMaxWidth().heightIn(min = 118.dp), Arrangement.Center, Alignment.CenterHorizontally) { CircularProgressIndicator(Modifier.size(36.dp)) }
    else Tiles(listOfNotNull((DiaryIcons.Camera to R.string.photo_take to onTake).takeIf { canTake }, DiaryIcons.Picture to R.string.photo_choose to onChoose), 2) { (what, go), m -> Way(what.first, stringResource(what.second), m, go) }
    if (state.failed != null) Text(stringResource(if (state.failed == Reason.NoSpace) R.string.photo_no_space else R.string.photo_damaged), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.photo_stays), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable private fun Way(icon: ImageVector, name: String, modifier: Modifier, onGo: () -> Unit) = Surface(onGo, modifier, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
    Column(Modifier.heightIn(min = 104.dp).padding(8.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { Icon(icon, null, Modifier.size(28.dp)); Text(name, style = MaterialTheme.typography.labelMedium) }
}
