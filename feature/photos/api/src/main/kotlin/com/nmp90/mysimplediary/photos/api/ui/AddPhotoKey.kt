package com.nmp90.mysimplediary.photos.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Add a photo". What is chosen is handed to [place], see Photos.chosenFor. */
@Serializable public data class AddPhotoKey(val place: String) : NavKey
