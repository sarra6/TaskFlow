package com.fsm.taskflow.ui

import android.app.DatePickerDialog
import android.graphics.Color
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
import com.fsm.taskflow.R
import com.fsm.taskflow.data.AppDatabase
import com.fsm.taskflow.data.Exam
import com.fsm.taskflow.data.Subject
import com.fsm.taskflow.databinding.FragmentExamsBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ExamsFragment : Fragment() {

    private var _binding: FragmentExamsBinding? = null
    private val binding get() = _binding!!

    private val colors = listOf("#E53935", "#8E24AA", "#3949AB", "#039BE5", "#43A047", "#FB8C00")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExamsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val db = AppDatabase.get(requireContext())
        val subjectDao = db.subjectDao()
        val examDao = db.examDao()

        binding.btnAddSubject.setOnClickListener { showAddSubjectDialog(subjectDao) }
        binding.btnAddExam.setOnClickListener { showAddExamDialog(subjectDao, examDao) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                subjectDao.getAll().collectLatest { subjects ->
                    examDao.getAll().collectLatest { exams ->
                        updateUi(subjects, exams)
                    }
                }
            }
        }
    }

    private fun updateUi(subjects: List<Subject>, exams: List<Exam>) {
        if (subjects.isEmpty()) {
            binding.tvSubjectsList.text = "Aucune matière"
        } else {
            val sb = StringBuilder()
            for (sub in subjects) {
                val subExams = exams.filter { it.subjectId == sub.id && it.obtainedGrade != null }
                val avg = if (subExams.isNotEmpty()) subExams.map { it.obtainedGrade!! }.average() else null
                val avgStr = if (avg != null) String.format(Locale.getDefault(), "%.1f/20", avg) else "Pas de note"
                sb.append("• ${sub.name} (Prof: ${sub.teacher.ifEmpty { "N/C" }}) - Moyenne: $avgStr\n")
            }
            binding.tvSubjectsList.text = sb.toString().trim()
        }

        val allGrades = exams.mapNotNull { it.obtainedGrade }
        if (allGrades.isNotEmpty()) {
            val generalAvg = allGrades.average()
            binding.tvGeneralAverage.text = String.format(Locale.getDefault(), "%.1f / 20", generalAvg)
        } else {
            binding.tvGeneralAverage.text = "-- / 20"
        }

        if (exams.isEmpty()) {
            binding.tvExamsList.text = "Aucun examen prévu"
        } else {
            val sb = StringBuilder()
            val now = System.currentTimeMillis()
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            for (exam in exams) {
                val sub = subjects.find { it.id == exam.subjectId }
                val subName = sub?.name ?: "Matière"
                val diffDays = (exam.date - now) / (24 * 60 * 60 * 1000L)

                val countdown = when {
                    diffDays > 0 -> "Dans $diffDays jour(s)"
                    diffDays == 0L -> "Aujourd'hui !"
                    else -> "Passé"
                }

                val gradeInfo = if (exam.obtainedGrade != null) "Note: ${exam.obtainedGrade}/20" else (if (exam.targetGrade != null) "Objectif: ${exam.targetGrade}/20" else "")
                sb.append("• [$subName] ${exam.title} le ${sdf.format(Date(exam.date))} ($countdown) ${if (gradeInfo.isNotEmpty()) "• $gradeInfo" else ""}\n\n")
            }
            binding.tvExamsList.text = sb.toString().trim()
        }
    }

    private fun showAddSubjectDialog(subjectDao: com.fsm.taskflow.data.SubjectDao) {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_subject, null)
        val etName = view.findViewById<EditText>(R.id.etSubjectName)
        val etTeacher = view.findViewById<EditText>(R.id.etTeacher)

        AlertDialog.Builder(requireContext())
            .setTitle("Nouvelle matière")
            .setView(view)
            .setPositiveButton("Ajouter") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isNotEmpty()) {
                    val color = Color.parseColor(colors.random())
                    lifecycleScope.launch {
                        subjectDao.insert(Subject(name = name, teacher = etTeacher.text.toString().trim(), color = color))
                    }
                } else {
                    Toast.makeText(requireContext(), "Le nom est obligatoire", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun showAddExamDialog(subjectDao: com.fsm.taskflow.data.SubjectDao, examDao: com.fsm.taskflow.data.ExamDao) {
        lifecycleScope.launch {
            val subjects = subjectDao.getAll().first()
            if (subjects.isEmpty()) {
                Toast.makeText(requireContext(), "Veuillez d'abord créer une matière", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_exam, null)
            val spinnerSubjects = view.findViewById<Spinner>(R.id.spinnerSubjects)
            val etTitle = view.findViewById<EditText>(R.id.etExamTitle)
            val etRoom = view.findViewById<EditText>(R.id.etRoom)
            val etTarget = view.findViewById<EditText>(R.id.etTargetGrade)
            val etObtained = view.findViewById<EditText>(R.id.etObtainedGrade)
            val btnDate = view.findViewById<Button>(R.id.btnExamDate)
            val tvDate = view.findViewById<TextView>(R.id.tvExamDate)

            val subjectNames = subjects.map { it.name }
            spinnerSubjects.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, subjectNames)

            var selectedDate: Long = System.currentTimeMillis()
            btnDate.setOnClickListener {
                val cal = Calendar.getInstance()
                DatePickerDialog(
                    requireContext(),
                    { _, year, month, dayOfMonth ->
                        cal.set(year, month, dayOfMonth, 9, 0, 0)
                        selectedDate = cal.timeInMillis
                        tvDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(selectedDate))
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }

            AlertDialog.Builder(requireContext())
                .setTitle("Planifier un examen")
                .setView(view)
                .setPositiveButton("Ajouter") { _, _ ->
                    val title = etTitle.text.toString().trim()
                    if (title.isNotEmpty()) {
                        val subIndex = spinnerSubjects.selectedItemPosition
                        val subjectId = subjects[subIndex].id
                        val room = etRoom.text.toString().trim()
                        val target = etTarget.text.toString().toDoubleOrNull()
                        val obtained = etObtained.text.toString().toDoubleOrNull()

                        lifecycleScope.launch {
                            examDao.insert(
                                Exam(
                                    subjectId = subjectId,
                                    title = title,
                                    date = selectedDate,
                                    room = room,
                                    targetGrade = target,
                                    obtainedGrade = obtained
                                )
                            )
                        }
                    } else {
                        Toast.makeText(requireContext(), "Le titre est obligatoire", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Annuler", null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
