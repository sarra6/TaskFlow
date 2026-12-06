package com.fsm.taskflow.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val taskId: Int? = null,
    val durationMinutes: Int,
    val timestamp: Long = System.currentTimeMillis()
)
