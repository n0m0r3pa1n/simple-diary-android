package com.nmp90.mysimplediary.plus.impl.domain

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.billing.Purchases
import kotlinx.coroutines.flow.Flow

/** What belongs to the person, as far as this phone knows. */
interface Rights { val mine: Flow<Purchases>; /** Asks the shop again. */ suspend fun look(): Outcome<Purchases> }
