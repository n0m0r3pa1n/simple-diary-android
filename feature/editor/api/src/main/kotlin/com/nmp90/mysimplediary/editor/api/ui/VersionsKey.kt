package com.nmp90.mysimplediary.editor.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Previous versions" of one entry. */
@Serializable public data class VersionsKey(val note: Long) : NavKey
