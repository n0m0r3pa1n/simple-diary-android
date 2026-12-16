package com.nmp90.mysimplediary.plus.api.domain

import kotlinx.coroutines.flow.Flow

/** Whether the person has Diary Plus. Without it nothing that was chosen or written before is taken away; only new choices are locked. */
public interface Plus { public val active: Flow<Boolean> }
