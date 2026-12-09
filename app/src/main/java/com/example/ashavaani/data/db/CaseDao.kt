package com.example.ashavaani.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CaseDao {

    @Insert
    suspend fun insert(case: CaseEntity): Long

    @Query("SELECT * FROM cases ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<CaseEntity>>

    @Query("SELECT * FROM cases ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<CaseEntity>
}
