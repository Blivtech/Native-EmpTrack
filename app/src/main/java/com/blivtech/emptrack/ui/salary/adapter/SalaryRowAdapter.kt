package com.blivtech.emptrack.ui.salary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.SalaryRow

class SalaryRowAdapter(
    private val onPay: (SalaryRow) -> Unit,
    private val onView: (SalaryRow) -> Unit = {}
) : RecyclerView.Adapter<SalaryRowAdapter.VH>() {

    private var items = listOf<SalaryRow>()
    fun submit(l: List<SalaryRow>) {
        items = l; notifyDataSetChanged()
    }

    inner class VH(val v: View) : RecyclerView.ViewHolder(v)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_salary_row, p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val r = items[pos]
        val done = r.status == "PAID" || r.status == "PARTIAL"   // settled (fully or partially)
        h.v.findViewById<TextView>(R.id.tvInitials).text =
            r.empName.trim().take(1).uppercase().ifBlank { "?" }
        h.v.findViewById<TextView>(R.id.tvName).text = r.empName
        h.v.findViewById<TextView>(R.id.tvCode).text = r.empCode
        h.v.findViewById<TextView>(R.id.tvCalc).text = calc(r.calculationType)
        h.v.findViewById<TextView>(R.id.tvType).text = type(r.salaryType)
        h.v.findViewById<TextView>(R.id.tvNet).text =
            "₹${trim(r.netAmount)}"   // stored net for paid rows (no ₹0)

        val payBtn = h.v.findViewById<TextView>(R.id.tvPay)
        val paidTag = h.v.findViewById<TextView>(R.id.tvPaid)
        val pendTag = h.v.findViewById<TextView>(R.id.tvPending)
        val viewD = h.v.findViewById<TextView>(R.id.tvView)

        payBtn.visibility = if (done) View.GONE else View.VISIBLE
        paidTag.visibility = if (done) View.VISIBLE else View.GONE
        viewD.visibility = if (done) View.VISIBLE else View.GONE
        // partial → show pending tag + PARTIAL label
        if (r.status == "PARTIAL" && r.pendingAmount > 0) {
            pendTag.visibility = View.VISIBLE; pendTag.text = "₹${trim(r.pendingAmount)} pending"
            paidTag.text = "Partial"
        } else {
            pendTag.visibility = View.GONE
            paidTag.text = "Paid ✓"
        }
        h.v.setBackgroundResource(if (done) R.drawable.bg_card_paid else R.drawable.bg_card)

        payBtn.setOnClickListener { onPay(r) }
        h.v.setOnClickListener { if (done) onView(r) else onPay(r) }   // paid → detail ; unpaid → pay
    }

    private fun calc(t: Int?) = if (t == 2) "Work" else "Attendance"
    private fun type(t: Int?) = if (t == 2) "Fixed" else "Daily"
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}
