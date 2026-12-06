package com.fsm.taskflow.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.fsm.taskflow.LoginActivity
import com.fsm.taskflow.ProfileActivity
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.databinding.FragmentSettingsBinding
import com.fsm.taskflow.worker.TaskReminderWorker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                try {
                    val db = AppDatabase.get(requireContext())
                    val projects = db.projectDao().getAll().first()
                    val tasks = db.taskDao().getAllTasks().first()

                    val json = JSONObject().apply {
                        put("projects", JSONArray().apply {
                            projects.forEach { p ->
                                put(JSONObject().apply {
                                    put("id", p.id)
                                    put("name", p.name)
                                    put("description", p.description)
                                    put("color", p.color)
                                    put("createdAt", p.createdAt)
                                })
                            }
                        })
                        put("tasks", JSONArray().apply {
                            tasks.forEach { t ->
                                put(JSONObject().apply {
                                    put("id", t.id)
                                    put("projectId", t.projectId)
                                    put("title", t.title)
                                    put("description", t.description)
                                    put("status", t.status)
                                    put("priority", t.priority)
                                    put("dueDate", t.dueDate ?: 0)
                                    put("completedAt", t.completedAt)
                                    put("notes", t.notes)
                                })
                            }
                        })
                    }

                    requireContext().contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(json.toString(2).toByteArray())
                    }
                    Toast.makeText(requireContext(), "Export réussi !", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Erreur d'export: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                try {
                    val jsonString = requireContext().contentResolver.openInputStream(uri)?.use { inputStream ->
                        inputStream.bufferedReader().use { it.readText() }
                    } ?: return@launch

                    val json = JSONObject(jsonString)
                    val db = AppDatabase.get(requireContext())
                    val projectDao = db.projectDao()
                    val taskDao = db.taskDao()

                    val projectsArr = json.getJSONArray("projects")
                    for (i in 0 until projectsArr.length()) {
                        val pObj = projectsArr.getJSONObject(i)
                        projectDao.insert(
                            com.fsm.taskflow.data.Project(
                                name = pObj.getString("name"),
                                description = pObj.optString("description", ""),
                                color = pObj.getInt("color"),
                                createdAt = pObj.getLong("createdAt")
                            )
                        )
                    }

                    val tasksArr = json.getJSONArray("tasks")
                    for (i in 0 until tasksArr.length()) {
                        val tObj = tasksArr.getJSONObject(i)
                        taskDao.insert(
                            com.fsm.taskflow.data.Task(
                                projectId = tObj.getInt("projectId"),
                                title = tObj.getString("title"),
                                description = tObj.optString("description", ""),
                                status = tObj.optString("status", "TODO"),
                                priority = tObj.optInt("priority", 1),
                                dueDate = if (tObj.has("dueDate") && tObj.getLong("dueDate") > 0) tObj.getLong("dueDate") else null,
                                completedAt = tObj.optLong("completedAt", 0L),
                                notes = tObj.optString("notes", "")
                            )
                        )
                    }

                    Toast.makeText(requireContext(), "Import réussi !", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Erreur d'import: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            enableReminders()
        } else {
            Toast.makeText(requireContext(), "Permission de notification refusée", Toast.LENGTH_SHORT).show()
            binding.switchReminders.isChecked = false
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = requireContext().getSharedPreferences("taskflow_prefs", Context.MODE_PRIVATE)

        // Dark Mode
        val darkModeEnabled = prefs.getBoolean("dark_mode_enabled", false)
        binding.switchDarkMode.isChecked = darkModeEnabled
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("dark_mode_enabled", isChecked).apply()
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        // Reminders
        val remindersEnabled = prefs.getBoolean("reminders_enabled", false)
        binding.switchReminders.isChecked = remindersEnabled

        binding.switchReminders.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                        enableReminders()
                    } else {
                        requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    enableReminders()
                }
            } else {
                disableReminders()
            }
        }

        binding.btnProfile.setOnClickListener {
            startActivity(Intent(requireContext(), ProfileActivity::class.java))
        }

        binding.btnExport.setOnClickListener {
            exportLauncher.launch("taskflow_backup.json")
        }

        binding.btnImport.setOnClickListener {
            importLauncher.launch(arrayOf("application/json", "*/*"))
        }

        binding.btnAbout.setOnClickListener {
            showAboutDialog()
        }

        binding.btnLogout.setOnClickListener {
            prefs.edit().putInt("logged_in_user_id", -1).apply()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }
    }

    private fun showAboutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("À propos de TaskFlow")
            .setMessage("TaskFlow v1.0\nDéveloppé pour FSM (Faculté des Sciences de Monastir)\nApplication de gestion de tâches, projets, examens et productivité.")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun enableReminders() {
        val prefs = requireContext().getSharedPreferences("taskflow_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("reminders_enabled", true).apply()

        val workRequest = PeriodicWorkRequestBuilder<TaskReminderWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
            "TaskReminderWork",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
        Toast.makeText(requireContext(), "Rappels activés", Toast.LENGTH_SHORT).show()
    }

    private fun disableReminders() {
        val prefs = requireContext().getSharedPreferences("taskflow_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("reminders_enabled", false).apply()

        WorkManager.getInstance(requireContext()).cancelUniqueWork("TaskReminderWork")
        Toast.makeText(requireContext(), "Rappels désactivés", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
