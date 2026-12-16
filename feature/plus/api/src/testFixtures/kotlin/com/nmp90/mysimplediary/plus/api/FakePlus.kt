package com.nmp90.mysimplediary.plus.api

import com.nmp90.mysimplediary.plus.api.domain.Plus
import kotlinx.coroutines.flow.MutableStateFlow

public class FakePlus(active: Boolean = false) : Plus { override val active: MutableStateFlow<Boolean> = MutableStateFlow(active) }
