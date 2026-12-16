package com.nmp90.mysimplediary.journal.impl.domain

/** The greeting above the day. */
enum class DayPart { Morning, Afternoon, Evening, Night; companion object { fun of(hour: Int): DayPart = when (hour) { in 5..11 -> Morning; in 12..17 -> Afternoon; in 18..22 -> Evening; else -> Night } } }
