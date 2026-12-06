package com.fsm.taskflow.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fsm.taskflow.MainActivity
import com.fsm.taskflow.ProjectDetailActivity
import com.fsm.taskflow.data.AppDatabase
import kotlinx.coroutines.flow.first

class TaskReminderWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.get(applicationContext)
        val taskDao = db.taskDao()
        val projectDao = db.projectDao()
        val examDao = db.examDao()
        val subjectDao = db.subjectDao()

        val tasks = taskDao.getAllTasks().first()
        val projects = projectDao.getAll().first()
        val exams = examDao.getAll().first()
        val subjects = subjectDao.getAll().first()

        val now = System.currentTimeMillis()
        val oneDayMillis = 24 * 60 * 60 * 1000L

        // Check tasks
        for (task in tasks) {
            if (task.status != "DONE" && task.dueDate != null && task.dueDate > 0) {
                val diff = task.dueDate - now
                if (diff in 0..(2 * oneDayMillis)) {
                    val project = projects.find { it.id == task.projectId }
                    val projectName = project?.name ?: "Projet"

                    sendTaskNotification(
                        taskId = task.id,
                        projectId = task.projectId,
                        projectName = projectName,
                        taskTitle = task.title,
                        isDueToday = diff <= oneDayMillis
                    )
                }
            }
        }

        // Check exams (3 days and 1 day before)
        for (exam in exams) {
            val diff = exam.date - now
            val threeDays = 3 * oneDayMillis

            if (diff in 0..threeDays) {
                val subject = subjects.find { it.id == exam.subjectId }
                val subjectName = subject?.name ?: "Matière"
                val daysLeft = (diff / oneDayMillis).toInt() + 1

                if (daysLeft == 3 || daysLeft == 1) {
                    sendExamNotification(
                        examId = exam.id,
                        subjectName = subjectName,
                        examTitle = exam.title,
                        daysLeft = daysLeft
                    )
                }
            }
        }

        return Result.success()
    }

    private fun sendTaskNotification(taskId: Int, projectId: Int, projectName: String, taskTitle: String, isDueToday: Boolean) {
        val channelId = "task_reminders_channel"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "Rappels de tâches",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        notificationManager.createNotificationChannel(channel)

        val intent = Intent(applicationContext, ProjectDetailActivity::class.java).apply {
            putExtra("PROJECT_ID", projectId)
            putExtra("PROJECT_NAME", projectName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = android.app.PendingIntent.getActivity(
            applicationContext,
            taskId,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val message = if (isDueToday) {
            "La tâche « $taskTitle » est due aujourd'hui !"
        } else {
            "La tâche « $taskTitle » est due demain !"
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Rappel : $projectName")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(taskId, notification)
    }

    private fun sendExamNotification(examId: Int, subjectName: String, examTitle: String, daysLeft: Int) {
        val channelId = "exam_reminders_channel"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "Rappels d'examens",
            NotificationManager.IMPORTANCE_HIGH
        )
        notificationManager.createNotificationChannel(channel)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = android.app.PendingIntent.getActivity(
            applicationContext,
            10000 + examId,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val message = "Examen de $subjectName ($examTitle) dans $daysLeft jour(s) !"

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("Rappel d'examen")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(10000 + examId, notification)
    }
}
