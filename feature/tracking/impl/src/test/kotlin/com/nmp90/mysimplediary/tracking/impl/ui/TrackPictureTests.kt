package com.nmp90.mysimplediary.tracking.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.testing.PictureTest
import com.nmp90.mysimplediary.testing.Views
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.impl.R
import kotlinx.datetime.LocalDate
import org.junit.Test

private fun of(id: String, name: Int, ask: Int, character: String) = Tracker(id, Words.Res(name), Words.Res(ask), character)
private val mine = listOf(of("feeling", R.string.ready_feeling, R.string.ask_feeling, "cat"), of("sleep", R.string.ready_sleep, R.string.ask_sleep, "sleepy-dog"), of("food", R.string.ready_food, R.string.ask_food, "bowl"))
private val more = listOf(of("energy", R.string.ready_energy, R.string.ask_energy, "sun"), of("movement", R.string.ready_movement, R.string.ask_movement, "butterfly"), of("calm", R.string.ready_calm, R.string.ask_calm, "cloud"), of("water", R.string.ready_water, R.string.ask_water, "drop"), of("habit", R.string.ready_habit, R.string.ask_habit, "flower-pot"), of("health", R.string.ready_health, R.string.ask_health, "heart"))

class TrackSheetPictureTest : PictureTest() { @Test fun sleep() = picture("track") { Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) { TrackSheet(mine[1], LocalDate(2026, 12, 13)) { _, _ -> } } } }
class TrackersScreenPictureTest : PictureTest() {
    @Test fun trackers() = picture("trackers") { TrackersScreen(TrackersState(mine, more), {}, {}, {}, {}, { _, _ -> }) }
    @Test fun `five are enough`() = picture("trackers-full", Views.take(1)) { TrackersScreen(TrackersState(mine + more.take(2), more.drop(2)), {}, {}, {}, {}, { _, _ -> }) }
}
class OwnTrackerScreenPictureTest : PictureTest() {
    @Test fun own() = picture("own") { OwnTrackerScreen(OwnState(null, emptyList()), {}) { _, _, _ -> } }
    @Test fun change() = picture("own-change", Views.take(1)) { OwnTrackerScreen(OwnState(Tracker("own-1", Words.Plain("Китара"), Words.Plain(""), "butterfly", 2, true), emptyList()), {}) { _, _, _ -> } }
}
