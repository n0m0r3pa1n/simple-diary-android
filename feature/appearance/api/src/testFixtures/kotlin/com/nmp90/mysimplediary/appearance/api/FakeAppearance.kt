package com.nmp90.mysimplediary.appearance.api

import com.nmp90.mysimplediary.appearance.api.domain.Appearance
import com.nmp90.mysimplediary.appearance.api.domain.Look
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

public class FakeAppearance(look: Look = Look(), chosen: Boolean = true) : Appearance {
    override val look: MutableStateFlow<Look> = MutableStateFlow(look)
    override val chosen: MutableStateFlow<Boolean> = MutableStateFlow(chosen)
    override suspend fun change(change: (Look) -> Look): Unit = look.update(change)
    override suspend fun finishChoosing() { chosen.value = true }
}
