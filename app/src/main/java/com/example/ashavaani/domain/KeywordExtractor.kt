package com.example.ashavaani.domain

/**
 * Offline keyword matcher. Always available; used for typed text and as the
 * fallback when no model is present.
 *
 * Matching rules (from data/danger_signs.json "matching_notes"):
 * - normalize first (Devanagari nukta variants, whitespace, casing);
 * - try the longest keyword first, so "severe headache" wins over "headache";
 * - after a hit, blank the matched span so shorter keywords inside it do not
 *   produce a second, milder sign.
 */
class KeywordExtractor(private val rules: RulesConfig) : SymptomExtractor {

    private data class Entry(val text: String, val symptom: Symptom)

    private val entries: List<Entry> = rules.signs
        .flatMap { symptom ->
            symptom.keywords.values
                .flatten()
                .map { Entry(TextNormalizer.normalize(it), symptom) }
        }
        .filter { it.text.isNotEmpty() }
        .distinctBy { it.text to it.symptom.id }
        .sortedWith(compareByDescending<Entry> { it.text.length }.thenBy { it.symptom.id })

    override fun extract(text: String, lang: String?): ExtractedCase {
        var working = TextNormalizer.normalize(text)
        if (!TextNormalizer.hasContent(working)) {
            return ExtractedCase(emptyList(), lang = lang)
        }

        val found = LinkedHashMap<String, Symptom>()
        for (entry in entries) {
            if (working.contains(entry.text)) {
                found.putIfAbsent(entry.symptom.id, entry.symptom)
                working = working.replace(entry.text, " ".repeat(entry.text.length))
            }
        }
        return ExtractedCase(signs = found.keys.toList(), lang = lang)
    }
}
