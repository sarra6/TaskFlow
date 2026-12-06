package com.fsm.taskflow.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.fsm.taskflow.data.Task
import com.fsm.taskflow.databinding.ItemTaskBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TaskAdapter(
    private val onClick: (Task) -> Unit,
    private val onLongClick: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.VH>(Diff) {

    class VH(val b: ItemTaskBinding) : RecyclerView.ViewHolder(b.root)

    object Diff : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(a: Task, b: Task) = a.id == b.id
        override fun areContentsTheSame(a: Task, b: Task) = a == b
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val task = getItem(position)
        holder.b.tvTaskTitle.text = task.title
        holder.b.tvTaskDescription.text = task.description

        // Priority
        when (task.priority) {
            3 -> {
                holder.b.tvPriority.text = "Haute"
                holder.b.tvPriority.setTextColor(Color.parseColor("#E53935"))
            }
            2 -> {
                holder.b.tvPriority.text = "Moyenne"
                holder.b.tvPriority.setTextColor(Color.parseColor("#FB8C00"))
            }
            else -> {
                holder.b.tvPriority.text = "Faible"
                holder.b.tvPriority.setTextColor(Color.parseColor("#43A047"))
            }
        }

        // Due date
        if (task.dueDate != null && task.dueDate > 0) {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            holder.b.tvDueDate.text = "Échéance : ${sdf.format(Date(task.dueDate))}"
            holder.b.tvDueDate.visibility = android.view.View.VISIBLE
        } else {
            holder.b.tvDueDate.visibility = android.view.View.GONE
        }

        holder.b.root.setOnClickListener { onClick(task) }
        holder.b.root.setOnLongClickListener {
            onLongClick(task)
            true
        }
    }
}
