package com.fsm.taskflow

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.databinding.ActivityProjectDetailBinding
import com.fsm.taskflow.ui.TaskListFragment
import com.fsm.taskflow.viewmodel.TaskViewModel
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ProjectDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProjectDetailBinding
    var projectId: Int = -1
    private var currentProjectName: String = ""
    private var currentProjectDesc: String = ""
    private var currentProjectColor: Int = Color.BLUE

    val taskViewModel: TaskViewModel by viewModels {
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return TaskViewModel(application, projectId) as T
            }
        }
    }

    private val fragments = listOf(
        Pair("À faire", "TODO"),
        Pair("En cours", "DOING"),
        Pair("Terminé", "DONE")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProjectDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        projectId = intent.getIntExtra("PROJECT_ID", -1)
        currentProjectName = intent.getStringExtra("PROJECT_NAME") ?: "Projet"
        currentProjectDesc = intent.getStringExtra("PROJECT_DESC") ?: ""
        currentProjectColor = intent.getIntExtra("PROJECT_COLOR", Color.BLUE)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = currentProjectName

        binding.tvProjectDescription.text = currentProjectDesc
        binding.headerCard.setCardBackgroundColor(currentProjectColor)

        val adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = fragments.size
            override fun createFragment(position: Int): Fragment {
                return TaskListFragment.newInstance(fragments[position].second)
            }
        }

        binding.viewPager.adapter = adapter

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = fragments[position].first
        }.attach()

        binding.fabAddTask.setOnClickListener {
            val currentFragment = supportFragmentManager.findFragmentByTag("f" + binding.viewPager.currentItem) as? TaskListFragment
                ?: (supportFragmentManager.fragments.firstOrNull { it is TaskListFragment } as? TaskListFragment)
            currentFragment?.showTaskDialog()
        }
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_project_detail, menu)
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_edit_project -> {
                showEditProjectDialog()
                return true
            }
            R.id.action_share_project -> {
                shareProjectSummary()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun showEditProjectDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_add_project, null)
        val etName = view.findViewById<EditText>(R.id.etName)
        val etDesc = view.findViewById<EditText>(R.id.etDescription)

        etName.setText(currentProjectName)
        etDesc.setText(currentProjectDesc)

        AlertDialog.Builder(this)
            .setTitle("Modifier le projet")
            .setView(view)
            .setPositiveButton("Enregistrer") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isNotEmpty()) {
                    currentProjectName = name
                    currentProjectDesc = etDesc.text.toString().trim()
                    supportActionBar?.title = currentProjectName
                    binding.tvProjectDescription.text = currentProjectDesc

                    lifecycleScope.launch {
                        val db = AppDatabase.get(this@ProjectDetailActivity)
                        val proj = db.projectDao().getAll().first().find { it.id == projectId }
                        if (proj != null) {
                            db.projectDao().update(proj.copy(name = currentProjectName, description = currentProjectDesc))
                        }
                    }
                } else {
                    Toast.makeText(this, "Le nom est obligatoire", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun shareProjectSummary() {
        lifecycleScope.launch {
            val db = AppDatabase.get(this@ProjectDetailActivity)
            val tasks = db.taskDao().getByProject(projectId).first()
            val sb = StringBuilder()
            sb.append("📋 Projet : $currentProjectName\n")
            sb.append("Description : $currentProjectDesc\n\n")
            sb.append("Tâches :\n")
            for (t in tasks) {
                sb.append("- [${t.status}] ${t.title}\n")
            }

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Projet : $currentProjectName")
                putExtra(Intent.EXTRA_TEXT, sb.toString())
            }
            startActivity(Intent.createChooser(intent, "Partager le projet"))
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
