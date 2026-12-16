package com.nmp90.mysimplediary.photos.impl.domain

/** How a photo is made small. */
internal object Size {
    const val LONGEST = 2048

    /** Width and height for the diary: never larger than before, and the same shape. */
    fun fit(width: Int, height: Int, longest: Int = LONGEST): Pair<Int, Int> {
        val most = maxOf(width, height); if (most <= longest) return width to height
        return (width.toLong() * longest / most).toInt().coerceAtLeast(1) to (height.toLong() * longest / most).toInt().coerceAtLeast(1)
    }
    /** How many times smaller it may be read at once, so that a huge photo never fills the memory, while still not below what is needed. */
    fun sample(width: Int, height: Int, longest: Int = LONGEST): Int { var s = 1; while (maxOf(width, height) / (s * 2) >= longest) s *= 2; return s }
}
