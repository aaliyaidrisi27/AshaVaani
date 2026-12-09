package com.example.ashavaani.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Row of the local-only `cases` table (docs/DATABASE.md). */
@Entity(tableName = "cases")
data class CaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "createdAt") val createdAt: Long,
    @ColumnInfo(name = "language") val language: String,
    @ColumnInfo(name = "transcript") val transcript: String,
    @ColumnInfo(name = "ageYears") val ageYears: Int?,
    @ColumnInfo(name = "trimester") val trimester: Int?,
    @ColumnInfo(name = "signIds") val signIds: String,
    @ColumnInfo(name = "riskLevel") val riskLevel: String,
    @ColumnInfo(name = "actionKey") val actionKey: String?,
    @ColumnInfo(name = "synced") val synced: Boolean = false
)
