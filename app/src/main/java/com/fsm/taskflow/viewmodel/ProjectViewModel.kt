package com.fsm.taskflow.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.data.Project
import com.fsm.taskflow.data.ProjectProgress
import com.fsm.taskflow.data.Task
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val projectDao = db.projectDao()
    private val taskDao = db.taskDao()

    private val firebaseUser = FirebaseAuth.getInstance().currentUser
    val userId: String = firebaseUser?.uid ?: ""

    val projects: StateFlow<List<ProjectProgress>> = projectDao.getProjectsWithProgressForUser(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTasks: StateFlow<List<Task>> = taskDao.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addProject(name: String, description: String, color: Int) {
        viewModelScope.launch {
            projectDao.insert(Project(name = name, description = description, color = color, userId = userId))
        }
    }

    fun deleteProject(project: ProjectProgress) {
        viewModelScope.launch {
            projectDao.delete(
                Project(
                    id = project.id,
                    name = project.name,
                    description = project.description,
                    color = project.color,
                    createdAt = project.createdAt,
                    userId = userId
                )
            )
        }
    }

    fun restoreProject(project: ProjectProgress) {
        viewModelScope.launch {
            projectDao.insert(
                Project(
                    id = project.id,
                    name = project.name,
                    description = project.description,
                    color = project.color,
                    createdAt = project.createdAt,
                    userId = userId
                )
            )
        }
    }
}
