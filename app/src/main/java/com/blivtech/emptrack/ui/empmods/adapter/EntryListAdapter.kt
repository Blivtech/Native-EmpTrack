package com.blivtech.emptrack.ui.empmods.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R

/** Generic date/subtitle/amount row for Advance, Overtime, Bonus. */
class EntryListAdapter(private val accent: Int) : RecyclerView.Adapter<EntryListAdapter.VH>() {
    data class Row(val date: String, val subtitle: String, val amount: Double, val typePill: String? = null,val settled:Int,val recovered: Double)
    private var items = listOf<Row>()
    fun submit(l: List<Row>) { items = l; notifyDataSetChanged() }
    inner class VH(val v: View): RecyclerView.ViewHolder(v)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_entry_row2, p, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: VH, pos: Int) {
        val r = items[pos]
        h.v.findViewById<TextView>(R.id.tvDate).text = r.date
        h.v.findViewById<TextView>(R.id.tvSub).text = r.subtitle
        val amt = h.v.findViewById<TextView>(R.id.tvAmt)
        amt.text = "(${settledStatus(r)}) ₹${r.amount.toString().trim()}"
        amt.setTextColor(accent)
        val pill = h.v.findViewById<TextView>(R.id.tvPill)
        if (r.typePill != null) { pill.visibility = View.VISIBLE; pill.text = r.typePill } else pill.visibility = View.GONE
    }
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()


    fun settledStatus( data: Row): String {
        return when (data.settled) {
            1 -> "Settled"
            2 -> when {
                data.amount == data.recovered -> "Recovered"
                data.recovered != 0.0 -> "Partial"
                else -> ""
            }
            else -> ""
        }
    }
}
