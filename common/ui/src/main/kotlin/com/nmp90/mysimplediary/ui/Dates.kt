package com.nmp90.mysimplediary.ui

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

/** "Sunday, 13 December" in the language of the app, in the order that language uses. */
@Composable fun dayText(day: LocalDate, year: Boolean = false): String = written(day, if (year) "EEEEdMMMMy" else "EEEEdMMMM")

/** "Sun, 13 Dec", and with the year when it is another one. */
@Composable fun shortDayText(day: LocalDate, today: LocalDate): String = written(day, if (day.year == today.year) "EEEdMMM" else "EEEdMMMy")

/** "December 2026". */
@Composable fun monthText(day: LocalDate): String = written(day, "LLLLy")

@Composable private fun written(day: LocalDate, parts: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(day, parts, locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, parts), locale).format(day.toJavaLocalDate()).replaceFirstChar { it.titlecase(locale) } }
}

/** "21:10" or "9:10 PM", as the phone is set. */
@Composable fun timeText(time: LocalTime): String {
    val context = LocalContext.current; val locale = LocalConfiguration.current.locales[0]
    return remember(time, context, locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (DateFormat.is24HourFormat(context)) "Hm" else "hma"), locale).format(time.toJavaLocalTime()) }
}

/** The day the week begins with where the person lives. A language chosen only for this app says no country; then it is the phone's. */
@Composable fun firstWeekday(): DayOfWeek {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) {
        val country = locale.country.ifEmpty { Resources.getSystem().configuration.locales[0].country }
        WeekFields.of(Locale.Builder().setLanguage(locale.language).setRegion(country).build()).firstDayOfWeek
    }
}
