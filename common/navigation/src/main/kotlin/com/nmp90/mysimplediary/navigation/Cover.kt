package com.nmp90.mysimplediary.navigation

import androidx.compose.runtime.Composable

/**
 * Something that stands over the whole app and decides whether it is shown at all, such as the lock. It is not a screen in the history, so no address and no
 * way back can pass it. While it does not call its content, nothing of the app is on the phone's screen, not even a sheet.
 */
fun interface Cover { @Composable fun Over(app: @Composable () -> Unit) }
