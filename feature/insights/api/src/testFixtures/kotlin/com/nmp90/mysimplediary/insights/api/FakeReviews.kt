package com.nmp90.mysimplediary.insights.api

import com.nmp90.mysimplediary.insights.api.domain.Period
import com.nmp90.mysimplediary.insights.api.domain.Review
import com.nmp90.mysimplediary.insights.api.domain.Reviews
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

public class FakeReviews(private val give: (Period, Set<String>) -> Review?) : Reviews { public val asked: MutableList<Pair<Period, Set<String>>> = ArrayList(); override fun of(period: Period, tags: Set<String>): Flow<Review?> { asked += period to tags; return flowOf(give(period, tags)) } }
