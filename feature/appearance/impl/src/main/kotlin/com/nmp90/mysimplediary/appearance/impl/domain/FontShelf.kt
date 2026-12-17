package com.nmp90.mysimplediary.appearance.impl.domain

import com.nmp90.mysimplediary.base.Outcome
import com.nmp90.mysimplediary.richtext.EntryFont

/** [cyrillic] is false when Bulgarian words will be written with the letters of the phone instead. */
data class AddedFont(val font: EntryFont, val cyrillic: Boolean)

/** The fonts that the person brings. */
interface FontShelf { suspend fun all(): List<EntryFont>; suspend fun add(address: String): Outcome<AddedFont>; suspend fun remove(font: EntryFont) }
