package com.nmp90.mysimplediary.applock.api

import com.nmp90.mysimplediary.applock.api.domain.AppLock
import kotlinx.coroutines.flow.MutableStateFlow

public class FakeAppLock(on: Boolean = false) : AppLock { override val on: MutableStateFlow<Boolean> = MutableStateFlow(on); override val hidden: MutableStateFlow<Boolean> = MutableStateFlow(false) }
