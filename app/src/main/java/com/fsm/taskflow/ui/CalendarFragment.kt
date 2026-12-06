package com.fsm.taskflow.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.fsm.taskflow.data.Task
import com.fsm.taskflow.databinding.FragmentCalendarBinding
import com.fsm.taskflow.viewmodel.StatisticsViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarFragment : Fragment() {

    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!
    private val viewModel: StatisticsViewModel by viewModels()

    private val currentCalendar: Calendar = Calendar.getInstance()
    private var selectedYear = currentCalendar.get(Calendar.YEAR)
    private var selectedMonth = currentCalendar.get(Calendar.MONTH)
    private var selectedDay = currentCalendar.get(Calendar.DAY_OF_MONTH)

    private var allTasks = listOf<Task>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val calendarAdapter = CalendarAdapter { day ->
            if (day.day > 0) {
                selectedYear = day.year
                selectedMonth = day.month
                selectedDay = day.day
                updateCalendarGrid()
                updateDayTasks()
            }
        }

        binding.recyclerCalendar.layoutManager = GridLayoutManager(requireContext(), 7)
        binding.recyclerCalendar.adapter = calendarAdapter

        val dayTaskAdapter = TaskAdapter(
            onClick = { task ->
                // Click task
            },
            onLongClick = { task ->
                // Long click task
            }
        )
        binding.recyclerDayTasks.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerDayTasks.adapter = dayTaskAdapter

        binding.btnPrevMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, -1)
            selectedYear = currentCalendar.get(Calendar.YEAR)
            selectedMonth = currentCalendar.get(Calendar.MONTH)
            selectedDay = 1
            updateCalendarGrid()
            updateDayTasks()
        }

        binding.btnNextMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, 1)
            selectedYear = currentCalendar.get(Calendar.YEAR)
            selectedMonth = currentCalendar.get(Calendar.MONTH)
            selectedDay = 1
            updateCalendarGrid()
            updateDayTasks()
        }

        binding.btnToday.setOnClickListener {
            val now = Calendar.getInstance()
            currentCalendar.timeInMillis = now.timeInMillis
            selectedYear = now.get(Calendar.YEAR)
            selectedMonth = now.get(Calendar.MONTH)
            selectedDay = now.get(Calendar.DAY_OF_MONTH)
            updateCalendarGrid()
            updateDayTasks()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.tasks.collectLatest { tasks ->
                    allTasks = tasks
                    updateCalendarGrid()
                    updateDayTasks()
                }
            }
        }
    }

    private fun updateCalendarGrid() {
        val sdfMonth = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        binding.tvMonthTitle.text = sdfMonth.format(currentCalendar.time).replaceFirstChar { it.uppercase() }

        val tempCal = currentCalendar.clone() as Calendar
        tempCal.set(Calendar.DAY_OF_MONTH, 1)
        selectedYear = tempCal.get(Calendar.YEAR)
        selectedMonth = tempCal.get(Calendar.MONTH)

        val maxDays = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = (tempCal.get(Calendar.DAY_OF_WEEK) + 5) % 7

        val days = mutableListOf<CalendarDay>()

        for (i in 0 until firstDayOfWeek) {
            days.add(CalendarDay(selectedYear, selectedMonth, 0, false, false, false))
        }

        for (d in 1..maxDays) {
            val dayCal = Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, d, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfDay = dayCal.timeInMillis
            val endOfDay = startOfDay + 24 * 60 * 60 * 1000L - 1

            val hasTasks = allTasks.any { task ->
                task.dueDate != null && task.dueDate in startOfDay..endOfDay
            }

            val isSelected = (d == selectedDay)

            days.add(CalendarDay(selectedYear, selectedMonth, d, true, hasTasks, isSelected))
        }

        (binding.recyclerCalendar.adapter as? CalendarAdapter)?.submitList(days)
    }

    private fun updateDayTasks() {
        val dayCal = Calendar.getInstance().apply {
            set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = dayCal.timeInMillis
        val endOfDay = startOfDay + 24 * 60 * 60 * 1000L - 1

        val sdfDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        binding.tvSelectedDateTitle.text = "Tâches du ${sdfDate.format(dayCal.time)}"

        val tasksForDay = allTasks.filter { task ->
            task.dueDate != null && task.dueDate in startOfDay..endOfDay
        }

        (binding.recyclerDayTasks.adapter as? TaskAdapter)?.submitList(tasksForDay)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
