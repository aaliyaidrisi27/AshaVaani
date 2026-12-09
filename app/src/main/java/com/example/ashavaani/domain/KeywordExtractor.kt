package com.example.ashavaani.domain

import java.util.Locale

/**
 * Offline keyword matcher. Always available; used for typed text and as the
 * fallback when no model is present.
 *
 * Devanagari keywords keep the original substring matching (Devanagari has no
 * word spaces for every phrase). Roman-script keywords and input are folded by
 * [RomanNormalizer] and matched whole-word only, with spaces inside a phrase
 * ignored: "head ache" matches "headache", "sirdard" matches "sir dard", but
 * "fits" never matches inside "benefits".
 *
 * Longest keyword first; a matched span is masked so a shorter keyword inside
 * it does not produce a second, milder sign.
 *
 * Roman keywords (from roman_keywords.json) may only add spellings for the
 * selected language's signs. Sign ids outside [RulesConfig.signsById] are
 * ignored here and rejected by a unit test.
 *
 * Hindi/Marathi Roman keywords of 5+ characters also match when exactly one
 * vowel (a e i o u) differs after normalization and space removal. Shorter
 * keywords and English keywords still require an exact match, so "tap" (3)
 * never matches "top"/"tip".
 */
class KeywordExtractor(
    private val rules: RulesConfig,
    private val romanKeywords: Map<String, Map<String, List<String>>> = emptyMap()
) : SymptomExtractor {

    private data class DevanagariEntry(val text: String, val symptom: Symptom)
    private data class LatinEntry(
        val compact: String,
        val symptom: Symptom,
        val vowelTolerant: Boolean
    )

    private val devanagariByLanguage: Map<String, List<DevanagariEntry>>
    private val latinByLanguage: Map<String, List<LatinEntry>>

    init {
        val devanagari = LinkedHashMap<String, MutableList<DevanagariEntry>>()
        DEVANAGARI_LANGUAGES.forEach { devanagari[it] = mutableListOf() }
        DEVANAGARI_LANGUAGES.forEach { language ->
            rules.signs.forEach { symptom ->
                symptom.keywords[language].orEmpty().forEach { keyword ->
                    val text = TextNormalizer.normalize(keyword)
                    if (text.isNotEmpty()) {
                        devanagari.getValue(language).add(DevanagariEntry(text, symptom))
                    }
                }
            }
        }
        devanagariByLanguage = devanagari.mapValues { (_, entries) ->
            entries
                .distinctBy { it.text to it.symptom.id }
                .sortedWith(compareByDescending<DevanagariEntry> { it.text.length }.thenBy { it.symptom.id })
        }

        val latin = LinkedHashMap<String, MutableList<LatinEntry>>()
        latin[ENGLISH_LANGUAGE] = mutableListOf()

        fun addLatin(language: String, keyword: String, symptom: Symptom, vowelTolerant: Boolean) {
            val compact = compactLatin(keyword)
            if (compact.isNotEmpty()) {
                latin.getOrPut(language) { mutableListOf() }
                    .add(LatinEntry(compact, symptom, vowelTolerant))
            }
        }

        // English keywords from danger_signs.json always apply to Roman-script input.
        rules.signs.forEach { symptom ->
            symptom.keywords[ENGLISH_LANGUAGE].orEmpty().forEach { keyword ->
                addLatin(ENGLISH_LANGUAGE, keyword, symptom, vowelTolerant = false)
            }
        }
        // Roman spellings only for signs already declared in danger_signs.json.
        romanKeywords.forEach { (rawLanguage, bySign) ->
            val language = rawLanguage.lowercase(Locale.ROOT)
            if (language in DEVANAGARI_LANGUAGES) {
                for ((signId, keywords) in bySign) {
                    val symptom = rules.signsById[signId] ?: continue
                    for (keyword in keywords) {
                        addLatin(language, keyword, symptom, vowelTolerant = true)
                    }
                }
            }
        }
        latinByLanguage = latin.mapValues { (_, entries) ->
            entries
                .distinctBy { it.compact to it.symptom.id }
                .sortedWith(compareByDescending<LatinEntry> { it.compact.length }.thenBy { it.symptom.id })
        }
    }

    override fun extract(text: String, lang: String?): ExtractedCase {
        val normalized = TextNormalizer.normalize(text)
        if (!TextNormalizer.hasContent(normalized)) {
            return ExtractedCase(emptyList(), lang = lang)
        }
        val language = lang?.lowercase(Locale.ROOT)
        val found = LinkedHashMap<String, Symptom>()

        matchDevanagari(normalized, language, found)
        matchLatin(normalized, language, found)

        return ExtractedCase(signs = found.keys.toList(), lang = lang)
    }

    /** Devanagari keeps substring matching; the rules JSON phrases are matched as-is. */
    private fun matchDevanagari(
        normalized: String,
        language: String?,
        found: LinkedHashMap<String, Symptom>
    ) {
        val candidates = when {
            language == null -> devanagariByLanguage.values.flatten()
            language in DEVANAGARI_LANGUAGES -> devanagariByLanguage.getValue(language)
            else -> emptyList()
        }.sortedWith(compareByDescending<DevanagariEntry> { it.text.length }.thenBy { it.symptom.id })

        var working = normalized
        for (entry in candidates) {
            if (working.contains(entry.text)) {
                found.putIfAbsent(entry.symptom.id, entry.symptom)
                working = working.replace(entry.text, " ".repeat(entry.text.length))
            }
        }
    }

    /** Latin script: Roman-folded, spaces inside phrases ignored, whole words only. */
    private fun matchLatin(
        normalized: String,
        language: String?,
        found: LinkedHashMap<String, Symptom>
    ) {
        val candidates = when {
            language == null -> latinByLanguage.values.flatten()
            language == ENGLISH_LANGUAGE -> latinByLanguage[ENGLISH_LANGUAGE].orEmpty()
            language in DEVANAGARI_LANGUAGES ->
                latinByLanguage.getValue(ENGLISH_LANGUAGE) + latinByLanguage[language].orEmpty()
            else -> latinByLanguage.getValue(ENGLISH_LANGUAGE)
        }.sortedWith(compareByDescending<LatinEntry> { it.compact.length }.thenBy { it.symptom.id })

        if (candidates.isEmpty()) return

        val romanized = RomanNormalizer.normalize(normalized)
        val compact = StringBuilder(romanized.length)
        val wordStarts = LinkedHashSet<Int>()
        val wordEnds = HashSet<Int>()
        var inWord = false
        for (ch in romanized) {
            if (ch.isLatinWordChar()) {
                if (!inWord) {
                    wordStarts.add(compact.length)
                    inWord = true
                }
                compact.append(ch)
            } else if (inWord) {
                wordEnds.add(compact.length)
                inWord = false
            }
        }
        if (inWord) wordEnds.add(compact.length)

        val haystack = compact.toString()
        val used = BooleanArray(haystack.length)
        for (entry in candidates) {
            val match = findLatinMatch(entry, haystack, wordStarts, wordEnds, used) ?: continue
            found.putIfAbsent(entry.symptom.id, entry.symptom)
            for (index in match) used[index] = true
        }
    }

    /**
     * Exact match first; for hi/mr Roman keywords of 5+ compact characters,
     * then a whole-word match with exactly one vowel substituted.
     */
    private fun findLatinMatch(
        entry: LatinEntry,
        haystack: String,
        wordStarts: Set<Int>,
        wordEnds: Set<Int>,
        used: BooleanArray
    ): IntRange? {
        var from = 0
        while (true) {
            val at = haystack.indexOf(entry.compact, from)
            if (at < 0) break
            val end = at + entry.compact.length
            if (at in wordStarts && end in wordEnds && !isUsed(used, at, end)) {
                return at until end
            }
            from = at + 1
        }

        if (!entry.vowelTolerant || entry.compact.length < MIN_VOWEL_TOLERANT_LENGTH) return null

        for (at in wordStarts) {
            val end = at + entry.compact.length
            if (end > haystack.length || end !in wordEnds) continue
            if (isUsed(used, at, end)) continue
            if (matchesWithOneVowelSubstitution(haystack, at, entry.compact)) {
                return at until end
            }
        }
        return null
    }

    private fun isUsed(used: BooleanArray, start: Int, end: Int): Boolean {
        for (index in start until end) if (used[index]) return true
        return false
    }

    /** True when every character is equal except exactly one differing vowel pair. */
    private fun matchesWithOneVowelSubstitution(haystack: String, start: Int, keyword: String): Boolean {
        var substituted = false
        for (offset in keyword.indices) {
            val input = haystack[start + offset]
            val expected = keyword[offset]
            if (input == expected) continue
            if (substituted) return false
            if (input !in VOWELS || expected !in VOWELS) return false
            substituted = true
        }
        return substituted
    }

    private fun compactLatin(raw: String): String {
        val romanized = RomanNormalizer.normalize(TextNormalizer.normalize(raw))
        return buildString(romanized.length) {
            romanized.forEach { if (it.isLatinWordChar()) append(it) }
        }
    }

    private fun Char.isLatinWordChar(): Boolean = this in 'a'..'z' || this in '0'..'9'

    private companion object {
        const val ENGLISH_LANGUAGE = "en"
        const val MIN_VOWEL_TOLERANT_LENGTH = 5
        const val VOWELS = "aeiou"
        val DEVANAGARI_LANGUAGES = setOf("hi", "mr")
    }
}
