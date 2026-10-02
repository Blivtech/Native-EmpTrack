package com.blivtech.emptrack.ui.report

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import com.blivtech.emptrack.data.model.WeeklyOverallDetail
import com.blivtech.emptrack.databinding.ActivityWeeklyOverallDetailBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class WeeklyOverallDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityWeeklyOverallDetailBinding
    private val vm: WeeklyOverallViewModel by viewModels()

    private val empCode by lazy { intent.getStringExtra("empCode") ?: "" }
    private val empName by lazy { intent.getStringExtra("empName") ?: "" }
    private val companyCode by lazy { intent.getStringExtra("companyCode") ?: "" }
    private val btCode by lazy { intent.getStringExtra("btCode") ?: "" }
    private val weekStart by lazy { intent.getStringExtra("weekStart") ?: "" }
    private val weekLabel by lazy { intent.getStringExtra("weekLabel") ?: "" }

    // shift chip colours by index (dynamic shifts)
    private val shiftColors = intArrayOf(0xFF2563EB.toInt(), 0xFFD97706.toInt(), 0xFF7C3AED.toInt(), 0xFF0B7A63.toInt(), 0xFFDC2626.toInt(), 0xFF0EA5E9.toInt())
    private val shiftBg     = intArrayOf(0xFFEFF6FF.toInt(), 0xFFFEF3C7.toInt(), 0xFFEDE9FE.toInt(), 0xFFD1FAE5.toInt(), 0xFFFEE2E2.toInt(), 0xFFE0F2FE.toInt())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWeeklyOverallDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.ivBack.setOnClickListener { finish() }
        binding.tvTitle.text = empName
        binding.tvSubtitle.text = "$empCode · Overall · ${weekLabel.ifBlank { "" }}".trimEnd(' ', '·')

        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.data.observe(this) { it?.let { d -> render(d) } }

        vm.load(companyCode, btCode, empCode, weekStart)
    }

    private fun render(d: WeeklyOverallDetail) {
        binding.tvPresent.text = d.present.toString()
        binding.tvLeave.text = d.leave.toString()
        binding.tvHoliday.text = d.holiday.toString()
        binding.tvWeekOff.text = d.weekOff.toString()

        binding.tvAvatar.text = d.empName.trim().take(2).uppercase().ifBlank { "?" }
        binding.tvEmpName.text = d.empName.ifBlank { empName }
        binding.tvEmpMeta.text = listOf(d.empCode.ifBlank { empCode }, d.deptName).filter { it.isNotBlank() }.joinToString(" · ")
        binding.tvAttendance.text = "${d.attendancePercent}%"

        // dynamic shift chips in the employee card
        binding.layoutShiftChips.removeAllViews()
        d.shifts.forEachIndexed { i, s ->
            binding.layoutShiftChips.addView(chip(s.shiftName, i))
        }

        buildMatrix(d)
        // progress by slots (present ÷ total shift-slots this week)
        val totalSlots = d.shifts.sumOf { it.cells.count { c -> c != 0 } }.coerceAtLeast(1)
        binding.tvPresentSlots.text = "${d.present} / $totalSlots slots"
        binding.tvLeaveSlots.text = "${d.leave} / $totalSlots slots"
        binding.fillPresent.post { setBarWidth(binding.fillPresent, binding.trackPresent, d.present, totalSlots) }
        binding.fillLeave.post { setBarWidth(binding.fillLeave, binding.trackLeave, d.leave, totalSlots) }

        val hasAbsence = d.leave > 0
        binding.banner.visibility = if (hasAbsence) View.GONE else View.VISIBLE
    }

    private fun buildMatrix(d: WeeklyOverallDetail) {
        binding.matrix.removeAllViews()
        // header row: shift-label spacer + 7 day headers
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        header.addView(cell("", 2.2f, isHeaderLabel = true))
        d.days.forEach { day ->
            val v = TextView(this).apply {
                text = "${day.weekday}\n${day.dayNum}"
                gravity = Gravity.CENTER; textSize = 10.5f
                setTextColor(if (day.highlight) 0xFF0B7A63.toInt() else 0xFF64748B.toInt())
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(0, dp(8), 0, dp(8))
            }
            header.addView(v)
        }
        binding.matrix.addView(header)

        // one row per shift
        d.shifts.forEachIndexed { i, s ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
                setBackgroundResource(com.blivtech.emptrack.R.drawable.bg_row_line)
            }
            // shift label cell
            val label = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2.2f)
                setPadding(dp(4), 0, dp(4), 0)
            }
            label.addView(TextView(this).apply {
                text = s.shiftName; textSize = 12f; setTextColor(shiftColors[i % shiftColors.size])
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            label.addView(TextView(this).apply {
                text = "${s.present}P · ${s.total}"; textSize = 9f; setTextColor(0xFF94A3B8.toInt())
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            row.addView(label)
            // status cells
            s.cells.forEach { st -> row.addView(statusCell(st)) }
            binding.matrix.addView(row)
        }
    }

    // ---- cell builders ----
    private fun statusCell(status: Int): TextView {
        val (letter, fg, bg) = when (status) {
            1 -> Triple("P", 0xFF16A34A.toInt(), 0xFFF0FDF4.toInt())
            2 -> Triple("W", 0xFF94A3B8.toInt(), 0xFFF1F5F9.toInt())
            3 -> Triple("L", 0xFFDC2626.toInt(), 0xFFFEF2F2.toInt())
            4 -> Triple("H", 0xFF7C3AED.toInt(), 0xFFEDE9FE.toInt())
            else -> Triple("–", 0xFFCBD5E1.toInt(), 0x00000000)
        }
        return TextView(this).apply {
            text = letter; gravity = Gravity.CENTER; textSize = 12f
            setTextColor(fg); setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(2), 0, dp(2), 0) }
            setPadding(0, dp(7), 0, dp(7))
            if (bg != 0) setBackgroundColor(bg)
        }
    }
    private fun cell(text: String, weight: Float, isHeaderLabel: Boolean = false) = TextView(this).apply {
        this.text = text; gravity = Gravity.CENTER_VERTICAL; textSize = 10.5f
        setTextColor(0xFF64748B.toInt()); setTypeface(typeface, android.graphics.Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)
        setPadding(dp(4), dp(8), dp(4), dp(8))
    }
    private fun chip(name: String, i: Int) = TextView(this).apply {
        text = name; textSize = 10f; setTypeface(typeface, android.graphics.Typeface.BOLD)
        setTextColor(shiftColors[i % shiftColors.size])
        setPadding(dp(9), dp(3), dp(9), dp(3))
        background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = dp(8).toFloat(); setColor(shiftBg[i % shiftBg.size])
        }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
    }
    private fun setBarWidth(fill: View, track: View, value: Double, total: Int) {
        val w = (track.width * (value.toFloat() / total)).toInt()
        fill.layoutParams = fill.layoutParams.apply { width = w }
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
