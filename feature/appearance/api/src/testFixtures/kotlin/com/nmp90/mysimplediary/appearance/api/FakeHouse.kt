package com.nmp90.mysimplediary.appearance.api

import com.nmp90.mysimplediary.appearance.api.domain.House
import com.nmp90.mysimplediary.appearance.api.domain.Letters
import kotlinx.coroutines.flow.MutableStateFlow

public class FakeHouse(place: String = "hills") : House { override val place: MutableStateFlow<String> = MutableStateFlow(place); override suspend fun move(place: String) { this.place.value = place } }

public class FakeLetters(font: String? = null, size: Int = 17) : Letters {
    override val forNewEntries: MutableStateFlow<String?> = MutableStateFlow(font); override val size: MutableStateFlow<Int> = MutableStateFlow(size)
    override suspend fun useForNewEntries(font: String?) { forNewEntries.value = font }
    override suspend fun setSize(size: Int) { this.size.value = size }
}
