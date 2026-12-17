package com.nmp90.mysimplediary.photos.api

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.photos.api.domain.Photos
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

public class FakePhotos(public var paths: Map<String, String> = emptyMap()) : Photos {
    public var next: Outcome<String> = Outcome.Done("p1")
    public val added: MutableList<String> = ArrayList()
    private val boxes = HashMap<String, Channel<String>>()
    private fun box(place: String) = boxes.getOrPut(place) { Channel(Channel.UNLIMITED) }
    override suspend fun add(address: String): Outcome<String> { added += address; return next }
    public val kept: MutableMap<String, ByteArray> = HashMap(); public var full: Boolean = false
    override suspend fun keep(id: String, picture: ByteArray): Boolean { if (!full) kept[id] = picture; return !full }
    override fun path(id: String): String? = paths[id]
    override fun chosenFor(place: String): Flow<String> = box(place).receiveAsFlow()
    override fun hand(place: String, id: String) { box(place).trySend(id) }
}
