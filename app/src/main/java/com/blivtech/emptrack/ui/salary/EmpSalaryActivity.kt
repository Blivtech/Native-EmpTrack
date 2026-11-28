package com.blivtech.emptrack.ui.salary

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.databinding.ActivityEmpSalaryBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class EmpSalaryActivity : BaseActivity() {

    private lateinit var binding: ActivityEmpSalaryBinding
    private val vm: EmpSalaryViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private val empCode by lazy { intent.getStringExtra("empCode") ?: "" }
    private val empName by lazy { intent.getStringExtra("empName") ?: "" }
    private var companyCode = ""; private var btCode = ""
    private var expandedId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmpSalaryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.ivBack.setOnClickListener { finish() }
        binding.tvTitle.text = "Salary Profile"

        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.summary.observe(this) { it?.let { s -> renderSummary(s) } }
        vm.history.observe(this) { it?.let { h -> renderHistory(h) } }

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            vm.load(companyCode, btCode, empCode, null)
        }
    }

    private fun renderSummary(s: EmpSalarySummary) {
        binding.tvAvatar.text = s.empName.trim().take(1).uppercase().ifBlank { "?" }
        binding.tvEmpName.text = s.empName
        binding.tvBadgeCalc.text = if (s.calculationType == 2) "Work" else "Attendance"
        binding.tvBadgeType.text = if (s.calculationType == 2) "Piece-rate" else if (s.salaryType == 2) "Fixed" else "Daily"
        binding.tvBadgePaid.text = "Paid " + when (s.paidType) { 1 -> "Daily"; 2 -> "Weekly"; else -> "Monthly" }

        binding.tvEarned.text = "₹${short(s.earningYtd)}"
        binding.tvPaidYtd.text = "₹${short(s.paidYtd)}"
        binding.tvDeducted.text = "₹${short(s.deductedYtd)}"
        binding.tvPending.text = "₹${short(s.pendingAmount)}"

        binding.pendCard.visibility = if (s.pendingAmount > 0) View.VISIBLE else View.GONE
        binding.tvPendVal.text = "₹${trim(s.pendingAmount)}"
    }

    private fun renderHistory(h: EmpSalaryHistory) {
        binding.layoutHistory.removeAllViews()
        if (h.history.isEmpty()) { binding.tvHistLbl.visibility = View.GONE; return }
        binding.tvHistLbl.visibility = View.VISIBLE
        if (expandedId == null) expandedId = h.history.firstOrNull()?.settlementId

        h.history.forEach { r ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_sal_history, binding.layoutHistory, false)
            val (mon, yr) = splitPeriod(r.periodLabel, r.periodFrom)
            row.findViewById<TextView>(R.id.tvMon).text = mon
            row.findViewById<TextView>(R.id.tvYr).text = yr
            row.findViewById<TextView>(R.id.tvPeriod).text ="${r.periodFrom} - ${r.periodTo}"
            row.findViewById<TextView>(R.id.tvMeta).text = buildString {
                append(r.settlementId)
                if (!r.paidOn.isNullOrBlank()) append(" · ${r.paidOn.take(10)}")
                if (!r.payMode.isNullOrBlank()) append(" · ${r.payMode}")
            }
            row.findViewById<TextView>(R.id.tvNet).text = "₹${short(r.settleAmount)}"

            val statusTv = row.findViewById<TextView>(R.id.tvStatus)
            when (r.status) {
                2 -> { statusTv.text = "Partial"; statusTv.setBackgroundResource(R.drawable.bg_pend_tag); statusTv.setTextColor(0xFFB45309.toInt()) }
                0 -> { statusTv.text = "Void"; statusTv.setBackgroundResource(R.drawable.bg_paid_tag_red); statusTv.setTextColor(0xFFDC2626.toInt()) }
                else -> { statusTv.text = "Paid ✓"; statusTv.setBackgroundResource(R.drawable.bg_paid_tag); statusTv.setTextColor(0xFF16A34A.toInt()) }
            }

            val detail = row.findViewById<View>(R.id.detail)
            val chev = row.findViewById<TextView>(R.id.chev)
            val open = r.settlementId == expandedId
            detail.visibility = if (open) View.VISIBLE else View.GONE
            chev.text = if (open) "▴" else "▾"
            row.findViewById<TextView>(R.id.dEarned).text = "₹${trim(r.grossEarnings)}"
            row.findViewById<TextView>(R.id.dDed).text = "− ₹${trim(r.totalDeductions)}"
            row.findViewById<TextView>(R.id.dNet).text = "₹${trim(r.netPay)}"

            // previous pending carried into this payment + total payable (only when > 0)
            val hasPrev = r.previousPending > 0
            row.findViewById<View>(R.id.rowPrev).visibility = if (hasPrev) View.VISIBLE else View.GONE
            row.findViewById<TextView>(R.id.dPrev).text = "+ ₹${trim(r.previousPending)}"
            row.findViewById<View>(R.id.rowPayable).visibility = if (hasPrev) View.VISIBLE else View.GONE
            val payable = if (r.totalPayable > 0) r.totalPayable else r.netPay + r.previousPending
            row.findViewById<TextView>(R.id.dPayable).text = "₹${trim(payable)}"

            row.findViewById<TextView>(R.id.dPaid).text = "₹${trim(r.settleAmount)}"
            row.findViewById<TextView>(R.id.dPending).text = "₹${trim(r.pendingAmount)}"
            row.findViewById<View>(R.id.btnSlip).setOnClickListener { openSlip(r) }

            row.findViewById<View>(R.id.rowHead).setOnClickListener {
                expandedId = if (open) null else r.settlementId
                renderHistory(h)
            }
            binding.layoutHistory.addView(row)
        }
    }

    private fun openSlip(r: HistoryRow) {
        if (r.settlementId.isBlank()) return
        startActivity(Intent(this, SettlementDetailActivity::class.java).apply {
            putExtra("settlementId", r.settlementId); putExtra("empName", empName)
        })
    }

    private fun splitPeriod(label: String, from: String): Pair<String, String> {
        val parts = label.trim().split(" ")
        if (parts.size >= 2) return parts[0].take(3).uppercase() to parts.last()
        return try {
            val f = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).parse(from)!!
            val mon = java.text.SimpleDateFormat("MMM", java.util.Locale.getDefault()).format(f).uppercase()
            val yr = java.text.SimpleDateFormat("yyyy", java.util.Locale.getDefault()).format(f)
            mon to yr
        } catch (e: Exception) { (label.take(3).uppercase()) to "" }
    }

    private fun short(d: Double) = if (d >= 100000) "${trim(d / 100000)}L" else if (d >= 1000) "${trim(d / 1000)}k" else trim(d)
    private fun trim(d: Double) = if (d % 1.0 == 0.0) String.format("%,d", d.toInt()) else String.format("%,.1f", d)
}