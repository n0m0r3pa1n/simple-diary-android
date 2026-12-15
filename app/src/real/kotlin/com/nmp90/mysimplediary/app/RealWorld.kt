package com.nmp90.mysimplediary.app

import com.nmp90.mysimplediary.base.DiaryClock
import com.nmp90.mysimplediary.base.SystemDiaryClock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class) @BindingContainer
object RealWorld { @Provides fun clock(): DiaryClock = SystemDiaryClock() }
