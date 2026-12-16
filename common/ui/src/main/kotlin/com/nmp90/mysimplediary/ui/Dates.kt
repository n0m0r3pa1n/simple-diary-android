package com.nmp90.mysimplediary.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter

/** "Sunday, 13 December" in the language of the app, in the order that language uses. */
@Composable fun dayText(day: LocalDate, year: Boolean = false): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(day, year, locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (year) "EEEEdMMMMy" else "EEEEdMMMM"), locale).format(day.toJavaLocalDate()).replaceFirstChar { it.titlecase(locale) } }
}
