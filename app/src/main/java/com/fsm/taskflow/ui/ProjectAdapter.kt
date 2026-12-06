package com.fsm.taskflow.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.fsm.taskflow.data.ProjectProgress
import com.fsm.taskflow.databinding.ItemProjectBinding

class ProjectAdapter(
    private val onClick: (ProjectProgress) -> Unit,
    private val onDelete: (ProjectProgress) -> Unit
) : ListAdapter<ProjectProgress, ProjectAdapter.VH>(Diff) {

    class VH(val b: ItemProjectBinding) : RecyclerView.ViewHolder(b.root)

    object Diff : DiffUtil.ItemCallback<ProjectProgress>() {
        override fun areItemsTheSame(a: ProjectProgress, b: ProjectProgress) = a.id == b.id
        override fun areContentsTheSame(a: ProjectProgress, b: ProjectProgress) = a == b
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemProjectBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = getItem(position)
        holder.b.tvName.text = p.name
        holder.b.tvDescription.text = p.description
        holder.b.colorBar.setBackgroundColor(p.color)
        holder.b.progressBar.progress = p.progressPercentage
        holder.b.root.setOnClickListener { onClick(p) }
        holder.b.btnDelete.setOnClickListener { onDelete(p) }
    }
}
