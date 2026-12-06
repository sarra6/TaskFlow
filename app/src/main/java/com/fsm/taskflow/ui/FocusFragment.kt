package com.fsm.taskflow.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.data.FocusSession
import com.fsm.taskflow.data.Task
import com.fsm.taskflow.databinding.FragmentFocusBinding
import com.fsm.taskflow.viewmodel.StatisticsViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

class FocusFragment : Fragment() {

    private var _binding: FragmentFocusBinding? = null
    private val binding get() = _binding!!
    private val viewModel: StatisticsViewModel by viewModels()

    private var countDownTimer: CountDownTimer? = null
    private var timeLeftInMillis: Long = 25 * 60 * 1000L
    private var isRunning = false
    private var isWorkSession = true

    private var tasksList = listOf<Task>()
    private var selectedTaskId: Int? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFocusBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.tasks.collectLatest { tasks ->
                    tasksList = tasks.filter { it.status != "DONE" }
                    val taskNames = mutableListOf("Aucune tâche spécifique") + tasksList.map { it.title }
                    val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, taskNames)
                    binding.spinnerTasks.adapter = adapter
                }
            }
        }

        binding.spinnerTasks.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedTaskId = if (position == 0 || tasksList.isEmpty()) null else tasksList[position - 1].id
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>) {
                selectedTaskId = null
            }
        }

        binding.btnStart.setOnClickListener { startTimer() }
        binding.btnPause.setOnClickListener { pauseTimer() }
        binding.btnReset.setOnClickListener { resetTimer() }

        updateTimerText()
    }

    private fun startTimer() {
        countDownTimer = object : CountDownTimer(timeLeftInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftInMillis = millisUntilFinished
                updateTimerText()
            }

            override fun onFinish() {
                isRunning = false
                if (isWorkSession) {
                    saveFocusSession()
                    sendNotification("Session Pomodoro terminée !", "Bravo, vous avez terminé 25 minutes de focus.")
                    Toast.makeText(requireContext(), "Session de travail terminée !", Toast.LENGTH_SHORT).show()
                    isWorkSession = false
                    timeLeftInMillis = 5 * 60 * 1000L
                    binding.tvSessionType.text = "Pause (5 min)"
                } else {
                    sendNotification("Pause terminée !", "Prêt pour une nouvelle session de travail ?")
                    Toast.makeText(requireContext(), "Pause terminée !", Toast.LENGTH_SHORT).show()
                    isWorkSession = true
                    timeLeftInMillis = 25 * 60 * 1000L
                    binding.tvSessionType.text = "Travail (25 min)"
                }
                updateButtons()
                updateTimerText()
            }
        }.start()

        isRunning = true
        updateButtons()
    }

    private fun pauseTimer() {
        countDownTimer?.cancel()
        isRunning = false
        updateButtons()
    }

    private fun resetTimer() {
        countDownTimer?.cancel()
        isRunning = false
        isWorkSession = true
        timeLeftInMillis = 25 * 60 * 1000L
        binding.tvSessionType.text = "Travail (25 min)"
        updateTimerText()
        updateButtons()
    }

    private fun updateTimerText() {
        val minutes = (timeLeftInMillis / 1000) / 60
        val seconds = (timeLeftInMillis / 1000) % 60
        binding.tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun updateButtons() {
        if (isRunning) {
            binding.btnStart.isEnabled = false
            binding.btnPause.isEnabled = true
            binding.spinnerTasks.isEnabled = false
        } else {
            binding.btnStart.isEnabled = true
            binding.btnPause.isEnabled = false
            binding.spinnerTasks.isEnabled = true
        }
    }

    private fun saveFocusSession() {
        lifecycleScope.launch {
            val db = AppDatabase.get(requireContext())
            db.focusSessionDao().insert(
                FocusSession(
                    taskId = selectedTaskId,
                    durationMinutes = 25,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    private fun sendNotification(title: String, message: String) {
        val channelId = "focus_channel"
        val notificationManager = requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Rappels Focus",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(requireContext(), channelId)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countDownTimer?.cancel()
        _binding = null
    }
}
