package com.fsm.taskflow.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions")
    fun getAll(): Flow<List<FocusSession>>

    @Insert
    suspend fun insert(session: FocusSession)
}
