package com.nmp90.mysimplediary.editor.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** Writing: the entry [note], or a new one for now, for a past [day], or with a [tag] already on it. */
@Serializable public data class EditorKey(val note: Long? = null, val day: LocalDate? = null, val tag: String? = null) : NavKey
