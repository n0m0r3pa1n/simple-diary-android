package com.nmp90.mysimplediary.tracking.api

import com.nmp90.mysimplediary.base.Words
import com.nmp90.mysimplediary.tracking.api.domain.Tracker
import com.nmp90.mysimplediary.tracking.api.domain.Trackers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

public class FakeTrackers(active: Int = 3) : Trackers {
    private fun ready(id: String, name: String, character: String) = Tracker(id, Words.Plain(name), Words.Plain("How was your ${name.lowercase()}?"), character)
    private val known = MutableStateFlow(listOf(ready("feeling", "Feeling", "cat"), ready("sleep", "Sleep", "sleepy-dog"), ready("food", "Food", "bowl"), ready("energy", "Energy", "sun"), ready("movement", "Movement", "butterfly"), ready("calm", "Calm", "cloud")))
    public val active: MutableStateFlow<List<String>> = MutableStateFlow(known.value.take(active).map { it.id })
    override val mine: Flow<List<Tracker>> = combine(known, this.active) { k, a -> a.map { id -> k.first { it.id == id } } }
    override val all: Flow<List<Tracker>> = combine(known, this.active) { k, a -> a.map { id -> k.first { it.id == id } } + k.filter { it.id !in a } }
    override suspend fun start(id: String): Boolean { if (active.value.size >= Trackers.MAX) return false; active.value += id; return true }
    override suspend fun stop(id: String) { active.value -= id }
    override suspend fun move(id: String, place: Int) { active.value = (active.value - id).toMutableList().apply { add(place.coerceIn(0, size), id) } }
    override suspend fun make(name: String, character: String, tint: Int, id: String?): String? {
        if (id == null && active.value.size >= Trackers.MAX) return null
        val new = Tracker(id ?: "own-$name", Words.Plain(name), Words.Plain("How was it?"), character, tint, true)
        known.value = known.value.filter { it.id != new.id } + new; if (id == null) active.value += new.id; return new.id
    }
}
