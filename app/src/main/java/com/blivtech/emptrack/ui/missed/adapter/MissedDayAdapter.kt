package com.blivtech.emptrack.ui.missed.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.MissedDay
import java.text.SimpleDateFormat
import java.util.*

class MissedDayAdapter(
    private val isAttendance: Boolean,
    private val onAction: (MissedDay) -> Unit
) : RecyclerView.Adapter<MissedDayAdapter.VH>() {

    private var items = listOf<MissedDay>()
    fun submit(l: List<MissedDay>) { items = l; notifyDataSetChanged() }

    private val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val outFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

    inner class VH(val v: View) : RecyclerView.ViewHolder(v)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_missed_day, p, false))
    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val m = items[pos]
        val date = try { inFmt.parse(m.date) } catch (e: Exception) { null }
        val dayNum = m.date.takeLast(2)
        h.v.findViewById<TextView>(R.id.tvDayNum).text = dayNum
        h.v.findViewById<TextView>(R.id.tvWeekday).text = m.weekday
        h.v.findViewById<TextView>(R.id.tvDate).text = date?.let { outFmt.format(it) } ?: m.date
        h.v.findViewById<TextView>(R.id.tvSub).text =
            if (isAttendance) "No attendance marked" else "No work entry recorded"
        val btn = h.v.findViewById<TextView>(R.id.tvAction)
        btn.text = if (isAttendance) "Mark →" else "Add →"
        btn.setOnClickListener { onAction(m) }
        h.v.setOnClickListener { onAction(m) }
    }
}
