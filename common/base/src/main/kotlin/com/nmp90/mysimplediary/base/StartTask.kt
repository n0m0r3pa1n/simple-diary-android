package com.nmp90.mysimplediary.base

/** Something a feature does once the diary is open, for as long as the app runs. Features add theirs; the app starts them all. */
fun interface StartTask { suspend fun run() }
