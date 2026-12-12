package com.example.ashavaani.speech

import com.example.ashavaani.domain.TextNormalizer

/**
 * Shortest normalized transcript allowed to reach Confirm. Empty, punctuation-only or one/two
 * character results ("हो", "ok") go to the "Didn't catch that" retry instead; "ताप" (3) passes.
 */
const val MIN_TRANSCRIPT_CHARS = 3

/** True when a recognition result is too short to be a usable symptom description. */
fun isTranscriptTooShort(text: String): Boolean =
    TextNormalizer.normalize(text).length < MIN_TRANSCRIPT_CHARS
