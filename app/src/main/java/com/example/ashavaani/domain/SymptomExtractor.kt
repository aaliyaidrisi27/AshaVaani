package com.example.ashavaani.domain

/** Turns text into sign ids. Implementations may only emit ids from the rules JSON. */
interface SymptomExtractor {
    fun extract(text: String, lang: String? = null): ExtractedCase
}
