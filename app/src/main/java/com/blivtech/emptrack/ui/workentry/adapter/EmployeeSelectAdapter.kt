package com.blivtech.emptrack.ui.workentry.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.EmployeeEntity

/** Employee row + "done" state (green tick + day total) driven by the day's works. */
class EmployeeSelectAdapter(
    private val onPick: (EmployeeEntity) -> Unit
) : RecyclerView.Adapter<EmployeeSelectAdapter.VH>() {

    data class Row(val emp: EmployeeEntity, val lineCount: Int, val total: Double)
    private var items = listOf<Row>()
    fun submit(list: List<Row>) { items = list; notifyDataSetChanged() }

    inner class VH(val v: View) : RecyclerView.ViewHolder(v)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_employee_select, p, false))
    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val r = items[pos]; val e = r.emp; val done = r.lineCount > 0
        h.v.findViewById<TextView>(R.id.tvInitials).text =
            e.name.trim().take(1).uppercase().ifBlank { "?" }
        h.v.findViewById<TextView>(R.id.tvName).text = e.name
        h.v.findViewById<TextView>(R.id.tvMeta).text =
            listOf(e.empCode, "${r.lineCount} lines".takeIf { done } ?: "")
                .filter { it.isNotBlank() }.joinToString(" · ")

        h.v.findViewById<View>(R.id.ivTick).visibility = if (done) View.VISIBLE else View.GONE
        val amt = h.v.findViewById<TextView>(R.id.tvAmount)
        val enter = h.v.findViewById<TextView>(R.id.tvEnter)
        if (done) { amt.visibility = View.VISIBLE; enter.visibility = View.GONE
            amt.text = "₹${trim(r.total)}" }
        else { amt.visibility = View.GONE; enter.visibility = View.VISIBLE }

        h.v.setBackgroundResource(if (done) R.drawable.bg_row_done else R.drawable.bg_card)
        h.v.setOnClickListener { onPick(e) }
    }
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}
