package com.nmp90.mysimplediary.base

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** For tests of view models. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    val dispatchers: DiaryDispatchers = DiaryDispatchers(dispatcher, dispatcher)
    override fun starting(description: Description): Unit = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description): Unit = Dispatchers.resetMain()
}
