package com.fsm.taskflow.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.fsm.taskflow.databinding.FragmentStatisticsBinding
import com.fsm.taskflow.viewmodel.StatisticsViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar

class StatisticsFragment : Fragment() {

    private var _binding: FragmentStatisticsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: StatisticsViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.projects.collectLatest { projects ->
                    binding.tvTotalProjects.text = projects.size.toString()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.focusSessions.collectLatest { sessions ->
                    val calToday = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startToday = calToday.timeInMillis

                    val calWeek = Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, -7)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startWeek = calWeek.timeInMillis

                    val focusTodayMins = sessions.filter { it.timestamp >= startToday }.sumOf { it.durationMinutes }
                    val focusWeekMins = sessions.filter { it.timestamp >= startWeek }.sumOf { it.durationMinutes }

                    binding.tvFocusToday.text = "$focusTodayMins min"
                    binding.tvFocusWeek.text = "$focusWeekMins min"
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.tasks.collectLatest { tasks ->
                    val totalTasks = tasks.size
                    val completedTasks = tasks.count { it.status == "DONE" }
                    val doingTasks = tasks.count { it.status == "DOING" }
                    val todoTasks = tasks.count { it.status == "TODO" }

                    val now = System.currentTimeMillis()
                    val overdueTasks = tasks.count { task ->
                        task.status != "DONE" && task.dueDate != null && task.dueDate < now
                    }

                    val completionRate = if (totalTasks == 0) 0 else (completedTasks * 100) / totalTasks

                    binding.tvTotalTasks.text = totalTasks.toString()
                    binding.tvCompletedTasks.text = completedTasks.toString()
                    binding.tvOverdueTasks.text = overdueTasks.toString()
                    binding.tvCompletionRate.text = "$completionRate%"

                    // Priorities
                    val highPriority = tasks.count { it.priority == 3 }
                    val medPriority = tasks.count { it.priority == 2 }
                    val lowPriority = tasks.count { it.priority == 1 }

                    binding.tvPriorityHigh.text = "Haute : $highPriority"
                    binding.progressPriorityHigh.max = if (totalTasks > 0) totalTasks else 1
                    binding.progressPriorityHigh.progress = highPriority

                    binding.tvPriorityMedium.text = "Moyenne : $medPriority"
                    binding.progressPriorityMedium.max = if (totalTasks > 0) totalTasks else 1
                    binding.progressPriorityMedium.progress = medPriority

                    binding.tvPriorityLow.text = "Faible : $lowPriority"
                    binding.progressPriorityLow.max = if (totalTasks > 0) totalTasks else 1
                    binding.progressPriorityLow.progress = lowPriority

                    // Status
                    binding.tvStatusTodo.text = "À faire : $todoTasks"
                    binding.progressStatusTodo.max = if (totalTasks > 0) totalTasks else 1
                    binding.progressStatusTodo.progress = todoTasks

                    binding.tvStatusDoing.text = "En cours : $doingTasks"
                    binding.progressStatusDoing.max = if (totalTasks > 0) totalTasks else 1
                    binding.progressStatusDoing.progress = doingTasks

                    binding.tvStatusDone.text = "Terminé : $completedTasks"
                    binding.progressStatusDone.max = if (totalTasks > 0) totalTasks else 1
                    binding.progressStatusDone.progress = completedTasks

                    // Weekly chart (last 7 days completed tasks)
                    updateWeeklyChart(tasks)
                }
            }
        }
    }

    private fun updateWeeklyChart(tasks: List<com.fsm.taskflow.data.Task>) {
        binding.layoutWeeklyChart.removeAllViews()
        val counts = IntArray(7)
        val labels = arrayOfNulls<String>(7)

        val sdfDay = java.text.SimpleDateFormat("E", java.util.Locale.getDefault())

        for (i in 6 downTo 0) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, -i)
            labels[6 - i] = sdfDay.format(c.time)

            // Start of day
            c.set(Calendar.HOUR_OF_DAY, 0)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            val startOfDay = c.timeInMillis

            // End of day
            c.set(Calendar.HOUR_OF_DAY, 23)
            c.set(Calendar.MINUTE, 59)
            c.set(Calendar.SECOND, 59)
            val endOfDay = c.timeInMillis

            counts[6 - i] = tasks.count { task ->
                task.status == "DONE" && task.completedAt in startOfDay..endOfDay
            }
        }

        val maxCount = (counts.maxOrNull() ?: 1).coerceAtLeast(1)

        for (i in 0 until 7) {
            val count = counts[i]
            val barLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
                setPadding(4, 0, 4, 0)
            }

            val tvCount = TextView(requireContext()).apply {
                text = count.toString()
                textSize = 10f
                gravity = android.view.Gravity.CENTER
            }

            val bar = View(requireContext()).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#3949AB"))
                val heightPercent = (count.toFloat() / maxCount).coerceIn(0.1f, 1f)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0).apply {
                    weight = heightPercent
                }
            }

            val tvLabel = TextView(requireContext()).apply {
                text = labels[i]
                textSize = 10f
                gravity = android.view.Gravity.CENTER
                setPadding(0, 4, 0, 0)
            }

            barLayout.addView(tvCount)
            barLayout.addView(bar)
            barLayout.addView(tvLabel)

            binding.layoutWeeklyChart.addView(barLayout)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
