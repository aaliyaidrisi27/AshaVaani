package com.example.ashavaani.domain

/**
 * A triage case that has been confirmed and saved locally.
 * Mirrors the `cases` table in docs/DATABASE.md; no patient name or phone number.
 */
data class SavedCase(
    val id: Long = 0L,
    val createdAt: Long,
    val language: String,
    val transcript: String,
    val ageYears: Int? = null,
    val trimester: Int? = null,
    val signIds: List<String> = emptyList(),
    val riskLevel: RiskLevel,
    val actionKey: String? = null
)
