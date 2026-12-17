package com.nmp90.mysimplediary.insights.impl.domain

import kotlinx.coroutines.flow.Flow

/** The findings that the person does not want to see again, by their ids. */
interface Hidden { val ids: Flow<Set<String>>; suspend fun hide(id: String); suspend fun show(id: String) }
