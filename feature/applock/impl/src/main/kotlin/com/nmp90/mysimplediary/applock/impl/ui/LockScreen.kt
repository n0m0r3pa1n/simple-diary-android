package com.nmp90.mysimplediary.applock.impl.ui

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric
import androidx.biometric.AuthenticationResult
import androidx.biometric.BiometricPrompt
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.applock.impl.R
import com.nmp90.mysimplediary.applock.impl.domain.Guard
import com.nmp90.mysimplediary.applock.impl.domain.Guard.Door
import com.nmp90.mysimplediary.applock.impl.domain.LockChoice
import com.nmp90.mysimplediary.art.HouseAt
import com.nmp90.mysimplediary.art.HouseView
import com.nmp90.mysimplediary.art.Place
import com.nmp90.mysimplediary.navigation.Cover
import com.nmp90.mysimplediary.ui.Diary
import com.nmp90.mysimplediary.ui.DiaryIcons
import com.nmp90.mysimplediary.ui.DiaryTheme
import com.nmp90.mysimplediary.ui.StatusBarOver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Inject @ContributesBinding(AppScope::class)
class LockCover(private val guard: Guard, private val choice: LockChoice, private val house: House) : Cover {
    @Composable override fun Over(app: @Composable () -> Unit) {
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { guard.leaves() }; LifecycleEventEffect(Lifecycle.Event.ON_START) { guard.comes() }
        val hidden by choice.hidden.collectAsStateWithLifecycle(false); HideInRecents(hidden)
        val door by guard.door.collectAsStateWithLifecycle(null); val place by house.place.collectAsStateWithLifecycle(null)
        // Until it is known whether the door is closed, nothing is shown.
        when (door) { null -> Unit; Door.Open -> app(); else -> Asking(place, door == Door.Proving) }
    }

    @Composable private fun Asking(place: String?, proving: Boolean) {
        val scope = rememberCoroutineScope(); var said by remember { mutableStateOf<String?>(null) }
        val launcher = rememberAuthenticationLauncher { result -> when (result) { is AuthenticationResult.Success -> scope.launch { guard.opened() }; is AuthenticationResult.Error -> said = result.errString.toString().takeIf { result.errorCode !in QUIET }; else -> Unit } }
        val title = stringResource(if (proving) R.string.lock_prove else R.string.lock_open)
        fun ask() { said = null; launcher.launch(AuthenticationRequest.biometricRequest(title, Biometric.Fallback.DeviceCredential) { setMinStrength(Biometric.Strength.Class2) }) }
        // Once by itself, when the window is really in front: the system turns away whoever asks earlier. After that the person presses.
        var asked by remember(proving) { mutableStateOf(false) }; val front = LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(front, proving) { if (front && !asked) { delay(200); asked = true; ask() } }
        if (proving) BackHandler { guard.gaveUp() }
        if (place != null) LockScreen(place, said, ::ask, if (proving) ({ guard.gaveUp() }) else null)
    }
}

/** The person or the system closed the window; there is nothing to explain. */
private val QUIET = setOf(BiometricPrompt.ERROR_CANCELED, BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON)

/** The door of the house at night, in every look: a screen that lights up a dark room is not welcoming. [onGiveUp] is there only while the lock is being switched on. */
@Composable internal fun LockScreen(place: String, said: String?, onAsk: () -> Unit, onGiveUp: (() -> Unit)?) { StatusBarOver(dark = true); DiaryTheme(Diary.look.copy(dark = true)) { Door(place, said, onAsk, onGiveUp) } }

@Composable private fun Door(place: String, said: String?, onAsk: () -> Unit, onGiveUp: (() -> Unit)?) = Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    HouseAt(Place.entries.firstOrNull { it.id == place } ?: Place.Hills, Modifier.fillMaxWidth().aspectRatio(1f), Diary.look.copy(dark = true), HouseView.Close)
    Column(Modifier.padding(24.dp), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) {
        Text(stringResource(if (onGiveUp == null) R.string.lock_welcome else R.string.lock_proving), Modifier.semantics { heading() }, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Surface(onAsk, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) { Box(Modifier.size(92.dp), Alignment.Center) { Icon(DiaryIcons.Finger, stringResource(R.string.lock_unlock), Modifier.size(42.dp)) } }
        Text(said ?: stringResource(R.string.lock_how), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (onGiveUp != null) TextButton(onGiveUp, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.lock_give_up)) }
    }
}

/** Newer phones can leave only the small picture empty. On older ones this also stops screenshots, which the setting says. */
@Composable private fun HideInRecents(hidden: Boolean) {
    val view = LocalView.current; val activity = remember(view) { generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull() }
    DisposableEffect(activity, hidden) {
        if (activity != null) if (Build.VERSION.SDK_INT >= 33) activity.setRecentsScreenshotEnabled(!hidden) else if (hidden) activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {}
    }
}
