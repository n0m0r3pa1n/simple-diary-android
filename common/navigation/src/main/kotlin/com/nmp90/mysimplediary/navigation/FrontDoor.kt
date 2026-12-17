package com.nmp90.mysimplediary.navigation

import android.content.Intent
import androidx.navigation3.runtime.NavKey

/** Opens the app from outside: from a notification or the widget. */
interface FrontDoor { /** At this screen, with the first tab under it, or where the person left it. */ fun intent(key: NavKey? = null): Intent }
