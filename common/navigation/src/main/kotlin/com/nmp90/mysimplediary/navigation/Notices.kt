package com.nmp90.mysimplediary.navigation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.ui.text
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A short line at the bottom, such as "Deleted" with "Undo". It stays while the screens under it change. */
class Notice(val text: Words, val action: Words? = null, val onAction: () -> Unit = {})

/** The newest notice takes the place of the one before it. */
class Notices {
    private val shown = MutableStateFlow<Notice?>(null)
    val current: StateFlow<Notice?> = shown
    fun show(notice: Notice) { shown.value = notice }
    fun done(notice: Notice) { shown.compareAndSet(notice, null) }
}

@Composable internal fun NoticeBar(notices: Notices, modifier: Modifier = Modifier) {
    val host = remember { SnackbarHostState() }; val notice by notices.current.collectAsState()
    val text = notice?.text?.text(); val action = notice?.action?.text()
    LaunchedEffect(notice) {
        val n = notice ?: return@LaunchedEffect
        if (host.showSnackbar(text!!, action, duration = if (action == null) SnackbarDuration.Short else SnackbarDuration.Long) == SnackbarResult.ActionPerformed) n.onAction()
        notices.done(n)
    }
    SnackbarHost(host, modifier)
}
