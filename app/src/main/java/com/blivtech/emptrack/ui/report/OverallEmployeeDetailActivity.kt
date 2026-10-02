package com.blivtech.emptrack.ui.report

import android.graphics.Color
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.DateItem
import com.blivtech.emptrack.data.model.OverallEmployeeDetail
import com.blivtech.emptrack.data.model.ShiftBreak
import com.blivtech.emptrack.databinding.ActivityOverallEmployeeDetailBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.google.android.flexbox.FlexboxLayout
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class OverallEmployeeDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityOverallEmployeeDetailBinding
    private val vm: OverallDetailViewModel by viewModels()

    private val empCode by lazy { intent.getStringExtra("empCode") ?: "" }
    private val empName by lazy { intent.getStringExtra("empName") ?: "" }
    private val companyCode by lazy { intent.getStringExtra("companyCode") ?: "" }
    private val btCode by lazy { intent.getStringExtra("btCode") ?: "" }
    private val month by lazy { intent.getStringExtra("month") ?: "" }
    private val monthLabel by lazy { intent.getStringExtra("monthLabel") ?: month }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOverallEmployeeDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener { finish() }
        binding.tvTitle.text = empName
        binding.tvSubtitle.text = "$empCode · Overall · $monthLabel"

        binding.btnPdf.setOnClickListener { Snackbar.make(binding.root, "Export PDF", Snackbar.LENGTH_SHORT).show() }
        binding.btnExcel.setOnClickListener { Snackbar.make(binding.root, "Export Excel", Snackbar.LENGTH_SHORT).show() }
        binding.btnShare.setOnClickListener { Snackbar.make(binding.root, "Share", Snackbar.LENGTH_SHORT).show() }

        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.data.observe(this) { it?.let { d -> render(d) } }

        vm.load(companyCode, btCode, empCode, month)
    }

    private fun render(d: OverallEmployeeDetail) {
        // summary tiles
        binding.tvPresent.text = d.present.toString()
        binding.tvLeave.text = d.leave.toString()
        binding.tvHoliday.text = d.holiday.toString()
        binding.tvWeekOff.text = d.weekOff.toString()

        // employee card
        binding.tvAvatar.text = d.empName.trim().take(1).uppercase().ifBlank { "?" }
        binding.tvEmpName.text = d.empName.ifBlank { empName }
        binding.tvEmpMeta.text = listOf(d.empCode.ifBlank { empCode }, d.deptName).filter { it.isNotBlank() }.joinToString(" · ")
        binding.tvAttendance.text = "${d.attendancePercent}%"

        // shift badges (from breakdown)
        binding.layoutShiftBadges.removeAllViews()
        d.shifts.forEach { s ->
            val b = LayoutInflater.from(this).inflate(R.layout.item_shift_badge, binding.layoutShiftBadges, false) as TextView
            val night = s.shiftName.contains("night", true)
            b.text = (if (night) "🌙 " else "☀ ") + s.shiftName
            b.setBackgroundResource(if (night) R.drawable.bg_shift_night else R.drawable.bg_shift_day)
            b.setTextColor(if (night) 0xFF7C3AED.toInt() else 0xFFB45309.toInt())
            binding.layoutShiftBadges.addView(b)
        }

        // shift breakdown card
        binding.layoutShiftBreak.removeAllViews()
        binding.cardShiftBreak.visibility = if (d.shifts.isEmpty()) View.GONE else View.VISIBLE
        d.shifts.forEach { s -> binding.layoutShiftBreak.addView(shiftRow(s)) }

        // date sections
        bindDateSection(binding.tvPresentTitle, binding.flexPresent, binding.tvPresentEmpty, "Present Dates", d.presentDates, present = true, hw = false)
        bindDateSection(binding.tvAbsentTitle, binding.flexAbsent, binding.tvAbsentEmpty, "Leave Dates", d.absentDates, present = false, hw = false)
        bindDateSection(binding.tvHwTitle, binding.flexHw, binding.tvHwEmpty, "Holiday + Week Off", d.holidayWeekOffDates, present = false, hw = true)
    }

    private fun shiftRow(s: ShiftBreak): View {
        val row = LayoutInflater.from(this).inflate(R.layout.item_shift_break, binding.layoutShiftBreak, false)
        val night = s.shiftName.contains("night", true)
        val ic = row.findViewById<TextView>(R.id.tvShiftIcon)
        ic.text = if (night) "🌙" else "☀"
        ic.setBackgroundResource(if (night) R.drawable.bg_shift_night else R.drawable.bg_shift_day)
        row.findViewById<TextView>(R.id.tvShiftName).text = s.shiftName
        row.findViewById<TextView>(R.id.tvShiftTime).text = "${s.startTime} – ${s.endTime}"
        row.findViewById<TextView>(R.id.ccP).text = s.present.toString()
        row.findViewById<TextView>(R.id.ccL).text = s.leave.toString()
        row.findViewById<TextView>(R.id.ccH).text = s.holiday.toString()
        row.findViewById<TextView>(R.id.ccT).text = s.total.toString()
        return row
    }

    private fun bindDateSection(title: TextView, flex: FlexboxLayout, empty: TextView, name: String, dates: List<DateItem>, present: Boolean, hw: Boolean) {
        title.text = "$name (${dates.size})"
        flex.removeAllViews()
        if (dates.isEmpty()) { flex.visibility = View.GONE; empty.visibility = View.VISIBLE; return }
        flex.visibility = View.VISIBLE; empty.visibility = View.GONE
        dates.forEach { dt ->
            val chip = LayoutInflater.from(this).inflate(R.layout.item_date_chip, flex, false)
            chip.setBackgroundResource(if (hw) R.drawable.bg_chip_violet else R.drawable.bg_chip_green)

            if (dt.halfDay) {
                val text = "${dt.date} (Half)"
                val spannable = SpannableString(text)

                val start = text.indexOf("(Half)")
                val end = start + "(Half)".length

                spannable.setSpan(
                    ForegroundColorSpan(Color.RED),
                    start,
                    end,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )

                chip.findViewById<TextView>(R.id.tvDate).text = spannable
            } else {
                chip.findViewById<TextView>(R.id.tvDate).text = dt.date
            }

            chip.findViewById<TextView>(R.id.tvWeekday).text = dt.weekday
            val sh = chip.findViewById<TextView>(R.id.tvShift)
            if (dt.shiftName.isNotBlank()) {
                sh.visibility = View.VISIBLE
                val night = dt.shiftName.contains("night", true)
                sh.text = (if (night) "🌙 " else "☀ ") + dt.shiftName.replace(" Shift", "")
            } else sh.visibility = View.GONE
            flex.addView(chip)
        }
    }
}
