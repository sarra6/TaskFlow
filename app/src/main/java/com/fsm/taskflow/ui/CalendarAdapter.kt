package com.fsm.taskflow.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.fsm.taskflow.databinding.ItemCalendarDayBinding

data class CalendarDay(
    val year: Int,
    val month: Int,
    val day: Int,
    val isCurrentMonth: Boolean,
    val hasTasks: Boolean,
    val isSelected: Boolean
)

class CalendarAdapter(
    private val onDayClick: (CalendarDay) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.VH>() {

    private var days = listOf<CalendarDay>()

    fun submitList(newDays: List<CalendarDay>) {
        days = newDays
        notifyDataSetChanged()
    }

    class VH(val b: ItemCalendarDayBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemCalendarDayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = days.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val day = days[position]
        if (day.day == 0) {
            holder.b.tvDayNumber.text = ""
            holder.b.dotIndicator.visibility = View.INVISIBLE
            holder.b.root.setOnClickListener(null)
            holder.b.tvDayNumber.background = null
            return
        }

        holder.b.tvDayNumber.text = day.day.toString()

        if (!day.isCurrentMonth) {
            holder.b.tvDayNumber.setTextColor(Color.GRAY)
        } else {
            holder.b.tvDayNumber.setTextColor(android.graphics.Color.DKGRAY)
        }

        if (day.hasTasks) {
            holder.b.dotIndicator.visibility = View.VISIBLE
        } else {
            holder.b.dotIndicator.visibility = View.INVISIBLE
        }

        if (day.isSelected) {
            holder.b.tvDayNumber.setBackgroundColor(Color.parseColor("#3949AB"))
            holder.b.tvDayNumber.setTextColor(Color.WHITE)
        } else {
            holder.b.tvDayNumber.background = null
        }

        holder.b.root.setOnClickListener {
            onDayClick(day)
        }
    }
}
