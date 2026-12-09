package com.example.ashavaani.domain

import java.util.Locale

/**
 * Folds Roman-script (English-keyboard) spellings to a common form:
 * aa->a, ee/ii->i, oo/uu->u, doubled letters collapsed, 'h' dropped after
 * k g c j t d p b (doubles collapsed again), w->v.
 *
 * The same function must be applied to both keywords and input. Devanagari is
 * never passed through here; it keeps substring matching in [KeywordExtractor].
 */
object RomanNormalizer {
    private val aa = Regex("aa")
    private val ee = Regex("ee")
    private val ii = Regex("ii")
    private val oo = Regex("oo")
    private val uu = Regex("uu")
    private val doubledLetters = Regex("([a-z])\\1+")
    private val hAfterStop = Regex("([kgcjtdpb])h")

    fun normalize(input: String): String {
        var value = input.lowercase(Locale.ROOT)
        value = aa.replace(value, "a")
        value = ee.replace(value, "i")
        value = ii.replace(value, "i")
        value = oo.replace(value, "u")
        value = uu.replace(value, "u")
        value = collapseDoubled(value)
        value = hAfterStop.replace(value, "$1")
        value = collapseDoubled(value)
        return value.replace('w', 'v')
    }

    private fun collapseDoubled(value: String): String = doubledLetters.replace(value, "$1")
}
