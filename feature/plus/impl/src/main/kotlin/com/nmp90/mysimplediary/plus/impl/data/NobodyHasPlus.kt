package com.nmp90.mysimplediary.plus.impl.data

import com.nmp90.mysimplediary.plus.api.domain.Plus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Until the shop comes in phase 2 everyone has the free plan. */
@Inject @ContributesBinding(AppScope::class)
class NobodyHasPlus : Plus { override val active: Flow<Boolean> = flowOf(false) }
