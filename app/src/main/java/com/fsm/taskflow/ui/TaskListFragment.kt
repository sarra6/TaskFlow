package com.fsm.taskflow.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.fsm.taskflow.R
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.data.Task
import com.fsm.taskflow.databinding.FragmentTaskListBinding
import com.fsm.taskflow.viewmodel.TaskViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class TaskListFragment : Fragment() {

    private var _binding: FragmentTaskListBinding? = null
    private val binding get() = _binding!!

    private var statusFilter: String = "TODO"
    private lateinit var viewModel: TaskViewModel

    companion object {
        private const val ARG_STATUS = "arg_status"

        fun newInstance(status: String): TaskListFragment {
            return TaskListFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_STATUS, status)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        statusFilter = arguments?.getString(ARG_STATUS) ?: "TODO"
        viewModel = (activity as com.fsm.taskflow.ProjectDetailActivity).taskViewModel
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTaskListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = TaskAdapter(
            onClick = { task ->
                viewModel.cycleStatus(task)
            },
            onLongClick = { task ->
                showEditDeleteDialog(task)
            }
        )

        binding.recyclerTasks.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerTasks.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.tasks.collectLatest { tasks ->
                    val filtered = tasks.filter { it.status == statusFilter }
                    adapter.submitList(filtered)
                    if (filtered.isEmpty()) {
                        binding.tvEmptyTasks.visibility = View.VISIBLE
                        binding.recyclerTasks.visibility = View.GONE
                    } else {
                        binding.tvEmptyTasks.visibility = View.GONE
                        binding.recyclerTasks.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    private fun showEditDeleteDialog(task: Task) {
        val options = arrayOf("Modifier", "Dupliquer", "Déplacer vers un autre projet", "Supprimer")
        AlertDialog.Builder(requireContext())
            .setTitle(task.title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showTaskDialog(task)
                    1 -> viewModel.duplicateTask(task)
                    2 -> showMoveProjectDialog(task)
                    3 -> {
                        viewModel.deleteTask(task)
                        Snackbar.make(binding.root, "Tâche supprimée", Snackbar.LENGTH_LONG)
                            .setAction("Annuler") {
                                viewModel.restoreTask(task)
                            }
                            .show()
                    }
                }
            }
            .show()
    }

    private fun showMoveProjectDialog(task: Task) {
        lifecycleScope.launch {
            val db = AppDatabase.get(requireContext())
            val projects = db.projectDao().getAll().first()
            val otherProjects = projects.filter { it.id != viewModel.projectId }

            if (otherProjects.isEmpty()) {
                Toast.makeText(requireContext(), "Aucun autre projet disponible", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val projectNames = otherProjects.map { it.name }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle("Déplacer vers quel projet ?")
                .setItems(projectNames) { _, index ->
                    val targetProject = otherProjects[index]
                    viewModel.moveTask(task, targetProject.id)
                    Toast.makeText(requireContext(), "Tâche déplacée vers ${targetProject.name}", Toast.LENGTH_SHORT).show()
                }
                .show()
        }
    }

    fun showTaskDialog(taskToEdit: Task? = null) {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_task, null)
        val etTitle = view.findViewById<EditText>(R.id.etTaskTitle)
        val etDesc = view.findViewById<EditText>(R.id.etTaskDescription)
        val etNotes = view.findViewById<EditText>(R.id.etTaskNotes)
        val spinnerPriority = view.findViewById<Spinner>(R.id.spinnerPriority)
        val btnSelectDate = view.findViewById<Button>(R.id.btnSelectDate)
        val tvSelectedDate = view.findViewById<TextView>(R.id.tvSelectedDate)

        val priorities = arrayOf("Faible", "Moyenne", "Haute")
        spinnerPriority.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, priorities)

        var selectedDueDate: Long? = taskToEdit?.dueDate

        if (selectedDueDate != null && selectedDueDate > 0) {
            tvSelectedDate.text = "Échéance : ${java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(Date(selectedDueDate))}"
        }

        if (taskToEdit != null) {
            etTitle.setText(taskToEdit.title)
            etDesc.setText(taskToEdit.description)
            etNotes.setText(taskToEdit.notes)
            spinnerPriority.setSelection((taskToEdit.priority - 1).coerceIn(0, 2))
        }

        btnSelectDate.setOnClickListener {
            val cal = Calendar.getInstance()
            val currentDueDate = selectedDueDate
            if (currentDueDate != null && currentDueDate > 0) {
                cal.timeInMillis = currentDueDate
            }
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    cal.set(year, month, dayOfMonth, 0, 0, 0)
                    val newDate = cal.timeInMillis
                    selectedDueDate = newDate
                    tvSelectedDate.text = "Échéance : ${java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(Date(newDate))}"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (taskToEdit == null) "Nouvelle tâche" else "Modifier la tâche")
            .setView(view)
            .setPositiveButton(if (taskToEdit == null) "Ajouter" else "Enregistrer") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isNotEmpty()) {
                    val priority = spinnerPriority.selectedItemPosition + 1
                    val notes = etNotes.text.toString().trim()
                    if (taskToEdit == null) {
                        viewModel.addTask(title, etDesc.text.toString().trim(), priority, selectedDueDate, notes)
                    } else {
                        viewModel.updateTask(taskToEdit.copy(
                            title = title,
                            description = etDesc.text.toString().trim(),
                            notes = notes,
                            priority = priority,
                            dueDate = selectedDueDate
                        ))
                    }
                } else {
                    Toast.makeText(requireContext(), "Le titre est obligatoire", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
