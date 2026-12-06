package com.fsm.taskflow

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.fsm.taskflow.databinding.ActivityMainBinding
import com.fsm.taskflow.ui.CalendarFragment
import com.fsm.taskflow.ui.ExamsFragment
import com.fsm.taskflow.ui.FocusFragment
import com.fsm.taskflow.ui.ProjectsFragment
import com.fsm.taskflow.ui.SettingsFragment
import com.fsm.taskflow.ui.StatisticsFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("taskflow_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("dark_mode_enabled", false)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            loadFragment(ProjectsFragment())
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_projects -> {
                    loadFragment(ProjectsFragment())
                    true
                }
                R.id.nav_calendar -> {
                    loadFragment(CalendarFragment())
                    true
                }
                R.id.nav_focus -> {
                    loadFragment(FocusFragment())
                    true
                }
                R.id.nav_exams -> {
                    loadFragment(ExamsFragment())
                    true
                }
                R.id.nav_stats -> {
                    loadFragment(StatisticsFragment())
                    true
                }
                R.id.nav_settings -> {
                    loadFragment(SettingsFragment())
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
