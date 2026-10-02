package com.blivtech.emptrack.ui.empmods.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.EmpWorkDay

class WorkDayAdapter : RecyclerView.Adapter<WorkDayAdapter.VH>() {
    private var items = listOf<EmpWorkDay>()
    fun submit(l: List<EmpWorkDay>) { items = l; notifyDataSetChanged() }
    inner class VH(val v: View): RecyclerView.ViewHolder(v)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_work_day, p, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: VH, pos: Int) {
        val d = items[pos]; val ctx = h.v.context
        h.v.findViewById<TextView>(R.id.tvDate).text = d.entryDate
        h.v.findViewById<TextView>(R.id.tvDayTotal).text = "₹${trim(d.dayTotal)}"
        val host = h.v.findViewById<LinearLayout>(R.id.layoutLines); host.removeAllViews()
        d.lines.forEach { ln ->
            val r = LayoutInflater.from(ctx).inflate(R.layout.item_work_line_row, host, false)
            r.findViewById<TextView>(R.id.tvLine).text = "${ln.productName} · ${ln.processName}"
            r.findViewById<TextView>(R.id.tvCalc).text = "${trim(ln.quantity)} × ₹${trim(ln.rate)}"
            r.findViewById<TextView>(R.id.tvAmt).text = "₹${trim(ln.amount)}"
            host.addView(r)
        }
    }
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}
