package com.blivtech.emptrack.ui.salary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.SettlementView
import com.blivtech.emptrack.databinding.ActivitySettlementDetailBinding
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettlementDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettlementDetailBinding
    private val vm: SettlementDetailViewModel by viewModels()
    private val settlementId by lazy { intent.getStringExtra("settlementId") ?: "" }
    private val empName by lazy { intent.getStringExtra("empName") ?: "" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettlementDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.ivBack.setOnClickListener { finish() }
        binding.tvTitle.text = "Payslip"
        binding.tvSubtitle.text = empName

        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.data.observe(this) { it?.let { s -> render(s) } }
        vm.voided.observe(this) { if (it) { Snackbar.make(binding.root, "Settlement voided", Snackbar.LENGTH_SHORT).show(); finish() } }

        binding.btnVoid.setOnClickListener { confirmVoid() }
        vm.load(settlementId)
    }

    private fun render(s: SettlementView) {
        binding.tvNet.text = "₹${trim(s.netPay)}"
        binding.tvStatus.text = when (s.status) { 2 -> "PARTIAL"; 0 -> "VOID"; else -> "PAID" }
        binding.tvPeriod.text = "${s.periodFrom} → ${s.periodTo}"
        binding.tvMeta.text = buildString {
            append(s.settlementId)
            if (!s.payMode.isNullOrBlank()) append(" · ${s.payMode}")
            if (!s.paidOn.isNullOrBlank()) append(" · ${s.paidOn.take(10)}")
        }
        binding.tvBadgeCalc.text = if (s.calculationType == 2) "Work" else "Attendance"
        binding.tvBadgeType.text = if (s.salaryType == 2) "Fixed" else "Daily"
        binding.tvBadgePaid.text = "Paid " + when (s.paidType) { 1 -> "Daily"; 2 -> "Weekly"; else -> "Monthly" }

        // deductions
        binding.layoutDeductions.removeAllViews()
        if (s.deductions.isEmpty()) binding.lblDed.visibility = View.GONE
        s.deductions.forEach { d ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_sd_line, binding.layoutDeductions, false)
            row.findViewById<TextView>(R.id.k).text = d.type + (if (!d.remarks.isNullOrBlank()) " · ${d.remarks}" else "")
            val v = row.findViewById<TextView>(R.id.v); v.text = "− ₹${trim(d.amount)}"; v.setTextColor(0xFFDC2626.toInt())
            binding.layoutDeductions.addView(row)
        }
        binding.tvGross.text = "₹${trim(s.grossEarnings)}"
        binding.tvTotalDed.text = "− ₹${trim(s.totalDeductions)}"

        // days paid
        binding.layoutDays.removeAllViews()
        binding.lblDays.text = "DAYS PAID · ${s.days.size}"
        s.days.forEach { d ->
            val chip = TextView(this).apply {
                text = d.date.takeLast(2)
                textSize = 9f; setTextColor(0xFF15803D.toInt())
                setPadding(dp(7), dp(3), dp(7), dp(3))
                setBackgroundResource(R.drawable.bg_day_chip)
            }
            val lp = com.google.android.flexbox.FlexboxLayout.LayoutParams(
                com.google.android.flexbox.FlexboxLayout.LayoutParams.WRAP_CONTENT,
                com.google.android.flexbox.FlexboxLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, dp(5), dp(5)) }
            chip.layoutParams = lp
            binding.layoutDays.addView(chip)
        }

        // hide void for already-void
        binding.btnVoid.visibility = if (s.status == 0) View.GONE else View.VISIBLE
    }

    private fun confirmVoid() {
        AlertDialog.Builder(this)
            .setTitle("Void this settlement?")
            .setMessage("This frees the paid days so they can be paid again. This cannot be undone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Void") { _, _ -> vm.voidIt(settlementId, "voided from app") }
            .show()
    }

    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else String.format("%.2f", d)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
