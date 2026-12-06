package com.fsm.taskflow.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class ProjectProgress(
    val id: Int,
    val name: String,
    val description: String,
    val color: Int,
    val createdAt: Long,
    val totalTasks: Int,
    val doneTasks: Int
) {
    val progressPercentage: Int
        get() = if (totalTasks == 0) 0 else ((doneTasks * 100) / totalTasks)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Project>>

    @Query("""
        SELECT p.*, 
        (SELECT COUNT(*) FROM tasks WHERE projectId = p.id) as totalTasks, 
        (SELECT COUNT(*) FROM tasks WHERE projectId = p.id AND status = 'DONE') as doneTasks 
        FROM projects p WHERE p.userId = :userId ORDER BY createdAt DESC
    """)
    fun getProjectsWithProgressForUser(userId: String): Flow<List<ProjectProgress>>

    @Insert
    suspend fun insert(project: Project)

    @Update
    suspend fun update(project: Project)

    @Delete
    suspend fun delete(project: Project)
}
