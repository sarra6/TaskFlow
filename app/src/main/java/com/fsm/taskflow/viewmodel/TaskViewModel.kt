package com.fsm.taskflow.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.data.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(app: Application, val projectId: Int) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val taskDao = db.taskDao()
    private val subtaskDao = db.subtaskDao()

    val tasks: StateFlow<List<Task>> = taskDao.getByProject(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTask(title: String, description: String, priority: Int, dueDate: Long?, notes: String = "") {
        viewModelScope.launch {
            taskDao.insert(
                Task(
                    projectId = projectId,
                    title = title,
                    description = description,
                    priority = priority,
                    dueDate = dueDate,
                    notes = notes,
                    status = "TODO"
                )
            )
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            taskDao.update(task)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            taskDao.delete(task)
        }
    }

    fun restoreTask(task: Task) {
        viewModelScope.launch {
            taskDao.insert(task)
        }
    }

    fun duplicateTask(task: Task) {
        viewModelScope.launch {
            taskDao.insert(
                task.copy(
                    id = 0,
                    title = "${task.title} (Copie)"
                )
            )
        }
    }

    fun moveTask(task: Task, newProjectId: Int) {
        viewModelScope.launch {
            taskDao.update(task.copy(projectId = newProjectId))
        }
    }

    fun cycleStatus(task: Task) {
        val nextStatus = when (task.status) {
            "TODO" -> "DOING"
            "DOING" -> "DONE"
            else -> "TODO"
        }
        val completedAt = if (nextStatus == "DONE") System.currentTimeMillis() else 0L
        viewModelScope.launch {
            taskDao.update(task.copy(status = nextStatus, completedAt = completedAt))
        }
    }
}
