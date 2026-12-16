package com.nmp90.mysimplediary.notes.impl.domain

import com.nmp90.mysimplediary.base.Outcome

/** A file the person chose a place for, outside the app. */
interface OutFile { suspend fun write(address: String, text: String): Outcome<Unit> }
