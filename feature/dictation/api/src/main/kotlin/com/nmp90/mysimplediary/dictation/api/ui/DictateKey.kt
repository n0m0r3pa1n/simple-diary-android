package com.nmp90.mysimplediary.dictation.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Telling instead of writing. What is said goes to the end of the entry [note], or into a new one, which is opened afterwards. */
@Serializable public data class DictateKey(val note: Long? = null) : NavKey
