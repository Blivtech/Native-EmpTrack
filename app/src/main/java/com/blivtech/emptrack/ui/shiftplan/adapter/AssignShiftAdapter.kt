
package com.blivtech.emptrack.ui.shiftplan.adapter

import android.graphics.Color
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.EmployeeEntity
import com.blivtech.emptrack.databinding.ItemAssignShiftBinding

class AssignShiftAdapter(
    private val onAction: (EmployeeEntity) -> Unit,
    private val isAssigned: Boolean
) : RecyclerView.Adapter<AssignShiftAdapter.ViewHolder>() {

    private var employees: List<EmployeeEntity> = emptyList()

    fun submitList(list: List<EmployeeEntity>) {
        // Keep a separate immutable snapshot of the submitted list
        employees = list.toList()

        Log.d(
            TAG,
            "${if (isAssigned) "Assigned" else "Unassigned"} adapter received ${employees.size} employees"
        )

        notifyDataSetChanged()
    }

    inner class ViewHolder(
        private val binding: ItemAssignShiftBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(emp: EmployeeEntity) {
            val initials = emp.name
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }

            binding.tvInitials.text = initials
            binding.tvEmpName.text = emp.name
            binding.tvEmpCode.text = emp.empCode

            if (isAssigned) {
                binding.root.setBackgroundResource(
                    R.drawable.bg_card_working
                )
                binding.btnAction.setBackgroundResource(
                    R.drawable.bg_circle_red
                )
                binding.btnAction.setImageResource(
                    R.drawable.ic_close
                )
                binding.btnAction.setColorFilter(
                    Color.parseColor("#DC2626")
                )
                binding.btnAction.contentDescription =
                    "Remove ${emp.name} from shift"
            } else {
                binding.root.setBackgroundResource(
                    R.drawable.bg_card_unselected
                )
                binding.btnAction.setBackgroundResource(
                    R.drawable.bg_circle_blue
                )
                binding.btnAction.setImageResource(
                    R.drawable.ic_add
                )
                binding.btnAction.setColorFilter(
                    Color.parseColor("#2563EB")
                )
                binding.btnAction.contentDescription =
                    "Assign ${emp.name} to shift"
            }

            binding.btnAction.setOnClickListener {
                val position = adapterPosition

                if (position != RecyclerView.NO_POSITION) {
                    onAction(employees[position])
                }
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {
        val binding = ItemAssignShiftBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {
        holder.bind(employees[position])
    }

    override fun getItemCount(): Int = employees.size

    companion object {
        private const val TAG = "AssignShiftAdapter"
    }
}