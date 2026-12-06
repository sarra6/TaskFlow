package com.fsm.taskflow.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.fsm.taskflow.ProjectDetailActivity
import com.fsm.taskflow.R
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.databinding.FragmentProjectsBinding
import com.fsm.taskflow.viewmodel.ProjectViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ProjectsFragment : Fragment() {

    private var _binding: FragmentProjectsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProjectViewModel by viewModels()

    private val colors = listOf("#E53935", "#8E24AA", "#3949AB", "#039BE5", "#43A047", "#FB8C00")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProjectsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadUserName()

        val adapter = ProjectAdapter(
            onClick = { project ->
                val intent = Intent(requireContext(), ProjectDetailActivity::class.java).apply {
                    putExtra("PROJECT_ID", project.id)
                    putExtra("PROJECT_NAME", project.name)
                    putExtra("PROJECT_DESC", project.description)
                    putExtra("PROJECT_COLOR", project.color)
                }
                startActivity(intent)
            },
            onDelete = { project ->
                AlertDialog.Builder(requireContext())
                    .setTitle("Supprimer ?")
                    .setMessage("Supprimer le projet « ${project.name} » ?")
                    .setPositiveButton("Oui") { _, _ ->
                        viewModel.deleteProject(project)
                        Snackbar.make(binding.root, "Projet supprimé", Snackbar.LENGTH_LONG)
                            .setAction("Annuler") {
                                viewModel.restoreProject(project)
                            }
                            .show()
                    }
                    .setNegativeButton("Non", null)
                    .show()
            }
        )

        binding.recyclerProjects.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerProjects.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.projects.collectLatest { list ->
                    adapter.submitList(list)
                    if (list.isEmpty()) {
                        binding.tvEmptyProjects.visibility = View.VISIBLE
                        binding.recyclerProjects.visibility = View.GONE
                    } else {
                        binding.tvEmptyProjects.visibility = View.GONE
                        binding.recyclerProjects.visibility = View.VISIBLE
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allTasks.collectLatest { tasks ->
                    updateMotivationalMessage(tasks)
                }
            }
        }

        binding.fabAddProject.setOnClickListener { showAddDialog() }
    }

    private fun loadUserName() {
        val prefs = requireContext().getSharedPreferences("taskflow_prefs", Context.MODE_PRIVATE)
        val userId = prefs.getInt("logged_in_user_id", -1)

        lifecycleScope.launch {
            if (userId != -1) {
                val user = AppDatabase.get(requireContext()).userDao().getById(userId)
                if (user != null) {
                    updateGreeting(user.fullName)
                    return@launch
                }
            }
            updateGreeting("Utilisateur")
        }
    }

    private fun updateGreeting(name: String) {
        binding.tvGreeting.text = "Bonjour, $name"
    }

    private fun updateMotivationalMessage(tasks: List<com.fsm.taskflow.data.Task>) {
        val total = tasks.size
        if (total == 0) {
            binding.tvMotivationalMessage.text = "Aucune tâche pour le moment, profites-en !"
            return
        }

        val completed = tasks.count { it.status == "DONE" }
        val percentage = (completed * 100) / total

        val now = System.currentTimeMillis()
        val overdue = tasks.count { it.status != "DONE" && it.dueDate != null && it.dueDate < now }

        val message = when {
            overdue > 0 -> "Tu as $overdue tâche(s) en retard."
            percentage >= 80 -> "Bravo, $percentage% de tes tâches sont terminées !"
            percentage == 0 -> "Au travail ! De belles choses vous attendent."
            else -> "Tu progresses bien ($percentage% terminées)."
        }
        binding.tvMotivationalMessage.text = message
    }

    private fun showAddDialog() {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_project, null)
        val etName = view.findViewById<EditText>(R.id.etName)
        val etDesc = view.findViewById<EditText>(R.id.etDescription)

        AlertDialog.Builder(requireContext())
            .setTitle("Nouveau projet")
            .setView(view)
            .setPositiveButton("Ajouter") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isNotEmpty()) {
                    val color = Color.parseColor(colors.random())
                    viewModel.addProject(name, etDesc.text.toString().trim(), color)
                } else {
                    Toast.makeText(requireContext(), "Le nom est obligatoire", Toast.LENGTH_SHORT).show()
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
