package com.nmp90.mysimplediary.backup.api.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** "Google Drive backup": turning it on, and how it is doing. */
@Serializable public data object BackupKey : NavKey

/** "Bring your diary back". Free for everyone: nobody pays to get their own words. */
@Serializable public data object RestoreKey : NavKey
