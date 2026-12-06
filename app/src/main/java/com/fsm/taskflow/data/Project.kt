package com.fsm.taskflow.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String = "",
    val color: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val subjectId: Int? = null,
    val userId: String = "" // Firebase UID
)
