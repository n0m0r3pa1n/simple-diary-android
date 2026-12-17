package com.nmp90.mysimplediary.plus.impl.domain

import com.nmp90.mysimplediary.billing.Offer
import com.nmp90.mysimplediary.billing.Term

/** The numbers beside the prices. They are counted from what the shop says, never written in the code. */
internal object Deal {
    fun perMonth(yearly: Offer): Long = yearly.micros / 12

    /** How much less a year costs than twelve months, in percent. Null when there is nothing to boast about. */
    fun saving(offers: List<Offer>): Int? {
        val month = offers.firstOrNull { it.term == Term.Month } ?: return null; val year = offers.firstOrNull { it.term == Term.Year } ?: return null
        if (month.currency != year.currency || month.micros <= 0) return null
        return (100 - year.micros * 100.0 / (month.micros * 12)).toInt().takeIf { it > 0 }
    }
}
