package com.blivtech.emptrack.ui.salary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.SettlementView
import com.blivtech.emptrack.databinding.ActivitySettlementDetailBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class SettlementDetailActivity : BaseActivity() {

    private lateinit var binding: ActivitySettlementDetailBinding
    private val vm: SettlementDetailViewModel by viewModels()
    private val settlementId by lazy { intent.getStringExtra("settlementId") ?: "" }
    private val empName by lazy { intent.getStringExtra("empName") ?: "" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettlementDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.ivBack.setOnClickListener { finish() }
        binding.tvTitle.text = "Paid Slip"

        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.data.observe(this) { it?.let { s -> render(s) } }
        vm.voided.observe(this) { if (it) { Snackbar.make(binding.root, "Settlement voided", Snackbar.LENGTH_SHORT).show(); finish() } }

        binding.btnVoid.setOnClickListener { confirmVoid() }
        vm.load(settlementId)
    }

    private fun render(s: SettlementView) {
        val partial = s.status == 2
        val void = s.status == 0

        // all values come from the server
        val netPay = s.netPay                 // this period only
        val prevPending = s.previousPending   // carried in from earlier
        val totalPayable = if (s.totalPayable > 0) s.totalPayable else netPay + prevPending
        val paidNow = s.paidAmount
        val pending = s.pendingAmount         // balance carried to next period

        // ── header (green = paid, amber = partial, grey = void) ──
        binding.headerRoot.setBackgroundResource(
            when { void -> R.drawable.bg_head_grey; partial -> R.drawable.bg_head_amber; else -> R.drawable.bg_head_green }
        )
        binding.tvHeaderId.text = s.settlementId
        binding.tvNetPaid.text = "₹${trim(paidNow)}"
        binding.tvNetLabel.text = "NET PAID · ${periodLabel(s)}"
        binding.tvPaidMeta.text = buildString {
            if (!s.paidOn.isNullOrBlank()) append("Paid ${s.paidOn.take(10)}")
            if (!s.payMode.isNullOrBlank()) append(" · ${s.payMode}")
        }
        binding.tvPchip.text = when {
            void -> "✕ Voided"
            partial -> "◐ Partial · ₹${trim(pending)} pending"
            else -> "✓ Paid in full"
        }

        // ── employee ──
        binding.tvEmpInitial.text = empName.trim().take(1).uppercase().ifBlank { "?" }
        binding.tvEmpName.text = empName
        binding.tvEmpMeta.text = "${s.periodFrom} – ${s.periodTo}"
        binding.tvBadgeCalc.text = if (s.calculationType == 2) "Work" else "Attendance"
        binding.tvBadgeType.text = if (s.salaryType == 2) "Fixed" else "Daily"
        binding.tvBadgePaid.text = when (s.paidType) { 1 -> "Daily"; 2 -> "Weekly"; else -> "Monthly" }

        // ── EARNINGS — base + OT + bonus (falls back to one gross line for old payments) ──
        binding.layoutEarnings.removeAllViews()
        if (s.otAmount > 0 || s.bonusAmount > 0) {
            addLine(binding.layoutEarnings, basePayLabel(s), "This period", s.basePay, pos = true)
            if (s.otAmount > 0) addLine(binding.layoutEarnings, "Overtime", null, s.otAmount, pos = true)
            if (s.bonusAmount > 0) addLine(binding.layoutEarnings, "Bonus", null, s.bonusAmount, pos = true)
        } else {
            addLine(binding.layoutEarnings, basePayLabel(s), "Total earned this period", s.grossEarnings, pos = true)
        }
        binding.tvEarnTotal.text = "₹${trim(s.grossEarnings)}"

        // ── DEDUCTIONS — each existing line ──
        binding.cardDeductions.visibility = if (s.deductions.isEmpty()) View.GONE else View.VISIBLE
        binding.layoutDeductions.removeAllViews()
        s.deductions.forEach { d ->
            addLine(binding.layoutDeductions, dedLabel(d.type), d.remarks, d.amount, pos = false)
        }
        binding.tvDedTotal.text = "− ₹${trim(s.totalDeductions)}"

        // ── NET block ──
        binding.tvNetEarn.text = "₹${trim(s.grossEarnings)}"
        binding.tvNetDed.text = "− ₹${trim(s.totalDeductions)}"
        binding.tvNetPay.text = "₹${trim(netPay)}"

        // ── NEW: previous pending + total payable (shown only when something was carried in) ──
        val hasPrev = prevPending > 0
        binding.tvNetPayLabel.text = if (hasPrev) "Net pay (this period)" else "Net pay"
        binding.rowPrevPending.visibility = if (hasPrev) View.VISIBLE else View.GONE
        binding.tvPrevPending.text = "+ ₹${trim(prevPending)}"
        binding.rowTotalPayable.visibility = if (hasPrev) View.VISIBLE else View.GONE
        binding.tvTotalPayable.text = "₹${trim(totalPayable)}"

        binding.tvPaidNow.text = "₹${trim(paidNow)}"
        binding.tvPaidNowLabel.text = "Paid now" + (if (!s.payMode.isNullOrBlank()) " · ${s.payMode}" else "")

        // balance pending = what is still owed after this payment → next period
        binding.pendBox.visibility = if (!void && pending > 0) View.VISIBLE else View.GONE
        binding.tvPending.text = "₹${trim(pending)}"

        // ── DAYS PAID ──
        binding.cardDays.visibility = if (s.days.isEmpty()) View.GONE else View.VISIBLE
        binding.lblDays.text = "DAYS PAID · ${s.days.size}"
        binding.layoutDays.removeAllViews()
        s.days.forEach { d ->
            val chip = TextView(this).apply {
                text = d.date.takeLast(2)
                textSize = 9f; setTextColor(0xFF15803D.toInt())
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setBackgroundResource(R.drawable.bg_day_chip)
            }
            val lp = com.google.android.flexbox.FlexboxLayout.LayoutParams(
                com.google.android.flexbox.FlexboxLayout.LayoutParams.WRAP_CONTENT,
                com.google.android.flexbox.FlexboxLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, dp(5), dp(5)) }
            chip.layoutParams = lp
            binding.layoutDays.addView(chip)
        }

        binding.btnVoid.visibility = if (void) View.GONE else View.VISIBLE
    }

    /** One line: label + optional sub + amount (green for +, red for −). */
    private fun addLine(parent: android.view.ViewGroup, label: String, sub: String?, amount: Double, pos: Boolean) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_settle_line, parent, false)
        row.findViewById<TextView>(R.id.tvLbl).text = label
        val tvSub = row.findViewById<TextView>(R.id.tvSub)
        tvSub.text = sub ?: ""; tvSub.visibility = if (sub.isNullOrBlank()) View.GONE else View.VISIBLE
        row.findViewById<TextView>(R.id.tvTag).visibility = View.GONE
        val amt = row.findViewById<TextView>(R.id.tvAmt)
        amt.text = (if (pos) "₹" else "− ₹") + trim(amount)
        amt.setTextColor(if (pos) 0xFF16A34A.toInt() else 0xFFDC2626.toInt())
        parent.addView(row)
    }

    private fun basePayLabel(s: SettlementView) = when {
        s.calculationType == 2 -> "Piece-rate (work)"
        s.salaryType == 2 -> "Fixed salary"
        else -> "Base pay (attendance)"
    }

    private fun dedLabel(type: String?): String = when ((type ?: "").uppercase()) {
        "LOP" -> "Loss of pay"
        "ADVANCE" -> "Advance recovery"
        "PF" -> "PF"
        "FINE" -> "Fine"
        "DAMAGE" -> "Damage"
        "LOAN" -> "Loan"
        "" -> "Deduction"
        else -> (type ?: "").lowercase().replaceFirstChar { it.uppercase() }
    }

    private fun periodLabel(s: SettlementView): String = try {
        val p = s.periodFrom.split("-")
        val mon = arrayOf("", "JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")[p[1].toInt()]
        "$mon ${p[0]}"
    } catch (e: Exception) { "${s.periodFrom} → ${s.periodTo}" }

    private fun confirmVoid() {
        AlertDialog.Builder(this)
            .setTitle("Void this settlement?")
            .setMessage("This frees the paid days so they can be paid again. This cannot be undone.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Void") { _, _ -> vm.voidIt(settlementId, "voided from app") }
            .show()
    }

    private fun trim(d: Double) = if (d % 1.0 == 0.0) String.format("%,d", d.toInt()) else String.format("%,.2f", d)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}