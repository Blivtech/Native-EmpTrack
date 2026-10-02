package com.blivtech.emptrack.ui.report.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.ReportEmployee

class ReportEmployeeAdapter(
    private val onToggle: (String) -> Unit
) : RecyclerView.Adapter<ReportEmployeeAdapter.VH>() {

    private var items = listOf<ReportEmployee>()
    private val expanded = mutableSetOf<String>()
    fun submit(list: List<ReportEmployee>) { items = list; notifyDataSetChanged() }

    inner class VH(val v: View) : RecyclerView.ViewHolder(v)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_report_employee, p, false))
    override fun getItemCount() = items.size

    @SuppressLint("ResourceAsColor")
    override fun onBindViewHolder(h: VH, pos: Int) {
        val e = items[pos]; val ctx = h.v.context
        h.v.findViewById<TextView>(R.id.tvAvatar).text = e.empName.trim().take(1).uppercase().ifBlank { "?" }
        h.v.findViewById<TextView>(R.id.tvName).text = e.empName
        h.v.findViewById<TextView>(R.id.tvMeta).text =
            "${e.empCode} · ${salaryType(e.salaryType)} · ${e.daysWorked} days"
        h.v.findViewById<TextView>(R.id.tvTotal).text = "₹${trim(e.totalAmount)}"

        val host = h.v.findViewById<LinearLayout>(R.id.layoutDays)
        val isOpen = expanded.contains(e.empCode)
        host.visibility = if (isOpen) View.VISIBLE else View.GONE
        h.v.findViewById<TextView>(R.id.tvChevron).text = if (isOpen) "▲" else "▼"

        if (isOpen && host.childCount == 0) {
            e.days.forEach { d ->
                val head = TextView(ctx).apply {
                    text = "${d.entryDate}  ·  ₹${trim(d.dayTotal)}"
                    setTextColor(ContextCompat.getColor(context, R.color.red_dark))
                    setPadding(0, dp(ctx,8), 0, dp(ctx,4))
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                }
                host.addView(head)
                d.lines.forEach { ln ->
                    val row = LayoutInflater.from(ctx).inflate(R.layout.item_report_line, host, false)
                    row.findViewById<TextView>(R.id.tvLine).text = "${ln.productName} · ${ln.processName}"
                    row.findViewById<TextView>(R.id.tvQty).text = "${trim(ln.quantity)} × ₹${trim(ln.rate)}"
                    row.findViewById<TextView>(R.id.tvAmt).text = "₹${trim(ln.amount)}"
                    host.addView(row)
                }
            }
        }

        h.v.setOnClickListener {
            if (expanded.contains(e.empCode)) expanded.remove(e.empCode) else expanded.add(e.empCode)
            notifyItemChanged(pos)
        }
    }

    private fun salaryType(t: Int?) = when (t) { 1 -> "Daily"; 2 -> "Weekly"; 3 -> "Monthly"; else -> "—" }
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
    private fun dp(c: android.content.Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
}
