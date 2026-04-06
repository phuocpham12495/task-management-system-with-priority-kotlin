package com.taskmanager.ui

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.taskmanager.R
import com.taskmanager.databinding.ItemTaskBinding
import com.taskmanager.model.Task
import com.taskmanager.utils.DateUtils

/**
 * RecyclerView Adapter cho danh sách tasks.
 * Tương ứng TaskListPanel + TaskItemPanel trong Java Desktop.
 *
 * Sử dụng ListAdapter với DiffUtil để update UI hiệu quả,
 * thay vì removeAll() + rebuild toàn bộ như trong TaskListPanel.java.
 */
class TaskAdapter(
    private val onToggleComplete: (Task) -> Unit,
    private val onEdit: (Task) -> Unit,
    private val onDelete: (Task) -> Unit
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TaskViewHolder(private val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(task: Task) {
            // === Title — strike-through nếu completed ===
            // Tương ứng với HTML <s> tag trong TaskItemPanel.java
            binding.tvTitle.text = task.title
            if (task.isCompleted) {
                binding.tvTitle.paintFlags =
                    binding.tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.tvTitle.alpha = 0.6f
            } else {
                binding.tvTitle.paintFlags =
                    binding.tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.tvTitle.alpha = 1.0f
            }

            // === Description ===
            if (!task.description.isNullOrEmpty()) {
                binding.tvDescription.text = task.description
                binding.tvDescription.visibility = android.view.View.VISIBLE
            } else {
                binding.tvDescription.visibility = android.view.View.GONE
            }

            // === Priority Badge — màu sắc theo priority ===
            // Tương ứng createPriorityBadge() trong TaskItemPanel.java
            binding.tvPriority.text = task.priority.uppercase()
            val (bgColor, textColor) = when (task.priority) {
                Task.PRIORITY_HIGH -> R.color.badge_high_bg to R.color.badge_high_fg
                Task.PRIORITY_LOW -> R.color.badge_low_bg to R.color.badge_low_fg
                else -> R.color.badge_medium_bg to R.color.badge_medium_fg
            }
            binding.tvPriority.backgroundTintList =
                ContextCompat.getColorStateList(binding.root.context, bgColor)
            binding.tvPriority.setTextColor(
                ContextCompat.getColor(binding.root.context, textColor)
            )

            // === Left border color theo priority ===
            // Tương ứng BorderFactory.createMatteBorder() trong TaskItemPanel.java
            val borderColor = when (task.priority) {
                Task.PRIORITY_HIGH -> R.color.priority_high
                Task.PRIORITY_LOW -> R.color.priority_low
                else -> R.color.priority_medium
            }
            binding.viewPriorityBorder.setBackgroundColor(
                ContextCompat.getColor(binding.root.context, borderColor)
            )

            // === Due Date với cảnh báo urgent ===
            // Tương ứng với logic urgent trong TaskItemPanel.java
            val dueDateStr = DateUtils.formatDisplay(task.dueDate)
            if (dueDateStr.isNotEmpty()) {
                binding.tvDueDate.text = "⏰ $dueDateStr"
                binding.tvDueDate.visibility = android.view.View.VISIBLE
                if (task.isUrgent) {
                    binding.tvDueDate.setTextColor(
                        ContextCompat.getColor(binding.root.context, R.color.priority_high)
                    )
                } else {
                    binding.tvDueDate.setTextColor(
                        ContextCompat.getColor(binding.root.context, R.color.text_muted)
                    )
                }
            } else {
                binding.tvDueDate.visibility = android.view.View.GONE
            }

            // === Toggle Complete Button ===
            // Tương ứng toggleBtn trong TaskItemPanel.java
            binding.btnToggle.text = if (task.isCompleted) "✓" else "○"
            binding.btnToggle.setOnClickListener { onToggleComplete(task) }

            // === Action Buttons ===
            binding.btnEdit.setOnClickListener { onEdit(task) }
            binding.btnDelete.setOnClickListener { onDelete(task) }
        }
    }

    /**
     * DiffUtil để so sánh items — hiệu năng tốt hơn notifyDataSetChanged().
     */
    class TaskDiffCallback : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task) = oldItem == newItem
    }
}
