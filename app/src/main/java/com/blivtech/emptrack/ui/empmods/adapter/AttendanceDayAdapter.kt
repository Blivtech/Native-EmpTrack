package com.blivtech.emptrack.ui.empmods.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.AttDay
import com.blivtech.emptrack.data.model.AttShift
import java.text.SimpleDateFormat
import java.util.*

class AttendanceDayAdapter : RecyclerView.Adapter<AttendanceDayAdapter.VH>() {
    private var items = listOf<AttDay>()
    fun submit(l: List<AttDay>) { items = l; notifyDataSetChanged() }
    inner class VH(val v: View): RecyclerView.ViewHolder(v)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(LayoutInflater.from(p.context).inflate(R.layout.item_att_day, p, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: VH, pos: Int) {
        val d = items[pos]; val ctx = h.v.context
        h.v.findViewById<TextView>(R.id.tvDate).text = fmtDate(d.date)
        h.v.findViewById<TextView>(R.id.tvWeekday).text = weekday(d.date)
        val tag = h.v.findViewById<TextView>(R.id.tvTag)
        tag.visibility = if (d.shifts.size > 1) View.VISIBLE else View.GONE
        tag.text = "${d.shifts.size} shifts"
        val host = h.v.findViewById<LinearLayout>(R.id.layoutShifts); host.removeAllViews()
        d.shifts.forEach { s ->
            val row = LayoutInflater.from(ctx).inflate(R.layout.item_att_shift, host, false)
            val night = s.shiftName.contains("night", true) || s.shiftName.contains("2")
            val ic = row.findViewById<TextView>(R.id.tvShiftIcon)
            ic.text = if (night) "\uD83C\uDF19" else "\u2600"
            ic.setBackgroundResource(if (night) R.drawable.bg_shift_night else R.drawable.bg_shift_day)
            row.findViewById<TextView>(R.id.tvShiftName).text = s.shiftName
            row.findViewById<TextView>(R.id.tvShiftTime).text = "${s.startTime} – ${s.endTime}"
            val pill = row.findViewById<TextView>(R.id.tvStatus)
            pill.text = s.label.ifBlank { statusLabel(s.status, s.workType) }
            pill.setBackgroundResource(statusBg(s))
            pill.setTextColor(statusColor(s))
            host.addView(row)
        }
    }
    private fun statusLabel(status: Int, workType: Int) = when (status) {
        1 -> if (workType == 2) "Half day" else "Present"; 2 -> "Week Off"; 3 -> "Leave"; 4 -> "Holiday"; else -> "-"
    }
    private fun statusBg(s: AttShift) = when (s.status) {
        1 -> if (s.workType == 2) R.drawable.bg_pill_amber else R.drawable.bg_pill_green
        2 -> R.drawable.bg_pill_grey; 3 -> R.drawable.bg_pill_red; 4 -> R.drawable.bg_pill_violet; else -> R.drawable.bg_pill_grey
    }
    private fun statusColor(s: AttShift) = when (s.status) {
        1 -> if (s.workType == 2) 0xFFB45309.toInt() else 0xFF16A34A.toInt()
        2 -> 0xFF64748B.toInt(); 3 -> 0xFFDC2626.toInt(); 4 -> 0xFF7C3AED.toInt(); else -> 0xFF64748B.toInt()
    }
    private val inF = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private fun fmtDate(s: String) = try { SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(inF.parse(s)!!) } catch (e: Exception) { s }
    private fun weekday(s: String) = try { SimpleDateFormat("EEEE", Locale.getDefault()).format(inF.parse(s)!!) } catch (e: Exception) { "" }
}
