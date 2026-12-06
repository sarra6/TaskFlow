package com.fsm.taskflow.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.data.FocusSession
import com.fsm.taskflow.data.ProjectProgress
import com.fsm.taskflow.data.Task
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class StatisticsViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val projectDao = db.projectDao()
    private val taskDao = db.taskDao()
    private val focusDao = db.focusSessionDao()

    private val firebaseUser = FirebaseAuth.getInstance().currentUser
    private val userId: String = firebaseUser?.uid ?: ""

    val projects: StateFlow<List<ProjectProgress>> = projectDao.getProjectsWithProgressForUser(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<Task>> = taskDao.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSession>> = focusDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
