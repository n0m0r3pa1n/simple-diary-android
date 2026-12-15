package com.nmp90.mysimplediary.base

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

class DiaryDispatchers(val io: CoroutineDispatcher = Dispatchers.IO, val work: CoroutineDispatcher = Dispatchers.Default)
