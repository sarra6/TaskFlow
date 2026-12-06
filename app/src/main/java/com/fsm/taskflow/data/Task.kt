package com.fsm.taskflow.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [ForeignKey(
        entity = Project::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("projectId")]
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val projectId: Int,
    val title: String,
    val description: String = "",
    val status: String = "TODO",      // TODO, DOING, DONE
    val priority: Int = 1,            // 1 faible, 2 moyenne, 3 haute
    val dueDate: Long? = null,
    val completedAt: Long = 0L,
    val notes: String = ""
)
