package com.nmp90.mysimplediary.plus.impl.domain

import com.google.common.truth.Truth.assertThat
import com.nmp90.mysimplediary.billing.Term
import com.nmp90.mysimplediary.plus.impl.Prices
import org.junit.Test

class DealTest {
    @Test fun `the numbers of the design come from the prices`() { assertThat(Deal.saving(Prices)).isEqualTo(44); assertThat(Deal.perMonth(Prices[1]) / 10_000).isEqualTo(166) }
    @Test fun `nothing is promised that is not so`() {
        assertThat(Deal.saving(Prices.filter { it.term != Term.Month })).isNull(); assertThat(Deal.saving(Prices.take(1))).isNull(); assertThat(Deal.saving(listOf(Prices[0], Prices[1].copy(micros = 40_000_000)))).isNull()
        assertThat(Deal.saving(listOf(Prices[0], Prices[1].copy(currency = "USD")))).isNull(); assertThat(Deal.saving(listOf(Prices[0].copy(micros = 0), Prices[1]))).isNull()
    }
}
