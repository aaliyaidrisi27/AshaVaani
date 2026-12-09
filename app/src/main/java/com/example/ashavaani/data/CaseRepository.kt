package com.example.ashavaani.data

import com.example.ashavaani.data.db.CaseDao
import com.example.ashavaani.data.db.CaseEntity
import com.example.ashavaani.domain.RiskLevel
import com.example.ashavaani.domain.SavedCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Local case log. Retry prompts are never stored. */
class CaseRepository(private val dao: CaseDao) {

    fun observeCases(): Flow<List<SavedCase>> = dao.observeAll().map { rows -> rows.map { it.toSavedCase() } }

    suspend fun save(case: SavedCase): Long = dao.insert(case.toEntity())

    suspend fun all(): List<SavedCase> = dao.getAll().map { it.toSavedCase() }
}

internal fun CaseEntity.toSavedCase(): SavedCase = SavedCase(
    id = id,
    createdAt = createdAt,
    language = language,
    transcript = transcript,
    ageYears = ageYears,
    trimester = trimester,
    signIds = signIds.split(',').map { it.trim() }.filter { it.isNotEmpty() },
    riskLevel = RiskLevel.entries.firstOrNull { it.name == riskLevel } ?: RiskLevel.RED,
    actionKey = actionKey
)

internal fun SavedCase.toEntity(): CaseEntity = CaseEntity(
    id = id,
    createdAt = createdAt,
    language = language,
    transcript = transcript,
    ageYears = ageYears,
    trimester = trimester,
    signIds = signIds.joinToString(","),
    riskLevel = riskLevel.name,
    actionKey = actionKey
)
