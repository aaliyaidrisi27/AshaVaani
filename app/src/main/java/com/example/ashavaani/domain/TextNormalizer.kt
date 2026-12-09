package com.example.ashavaani.domain

import java.text.Normalizer
import java.util.Locale

/**
 * Normalizes text before keyword matching.
 *
 * - Strips zero-width characters.
 * - Folds Devanagari nukta letters (क़ ख़ ग़ ज़ ड़ ढ़ फ़) to "base + nukta" so precomposed
 *   and decomposed spellings match each other.
 * - Lowercases Latin text and collapses whitespace/punctuation.
 */
object TextNormalizer {
    // Precomposed Devanagari nukta letters -> base letter + U+093C (nukta).
    private val nuktaFolds: Map<Char, String> = buildMap {
        val pairs = listOf(
            '\u0958' to '\u0915', // क़
            '\u0959' to '\u0916', // ख़
            '\u095A' to '\u0917', // ग़
            '\u095B' to '\u091C', // ज़
            '\u095C' to '\u0921', // ड़
            '\u095D' to '\u0922', // ढ़
            '\u095E' to '\u092B', // फ़
            '\u095F' to '\u092F'  // य़
        )
        pairs.forEach { (precomposed, base) -> put(precomposed, base.toString() + '\u093C') }
    }

    private val zeroWidth = Regex("[\\u200B-\\u200D\\uFEFF]")
    private val punctuation = Regex("[\\p{P}\\p{S}]")
    private val whitespace = Regex("\\s+")

    fun normalize(input: String): String {
        val folded = buildString(input.length + 8) {
            for (ch in input) {
                val replacement = nuktaFolds[ch]
                if (replacement != null) append(replacement) else append(ch)
            }
        }
        val nfc = Normalizer.normalize(folded, Normalizer.Form.NFC)
        // NFC may recompose the pair again; fold once more so the output is stable.
        val stable = buildString(nfc.length + 8) {
            for (ch in nfc) {
                val replacement = nuktaFolds[ch]
                if (replacement != null) append(replacement) else append(ch)
            }
        }
        return stable
            .lowercase(Locale.ROOT)
            .replace(zeroWidth, "")
            .replace(punctuation, " ")
            .replace(whitespace, " ")
            .trim()
    }

    /** True when the text has at least one letter or digit after normalization. */
    fun hasContent(normalized: String): Boolean = normalized.any { it.isLetterOrDigit() }
}
