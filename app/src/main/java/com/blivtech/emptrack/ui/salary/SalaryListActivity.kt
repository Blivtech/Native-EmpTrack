package com.blivtech.emptrack.ui.salary

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.SalaryRow
import com.blivtech.emptrack.databinding.ActivitySalaryListBinding
import com.blivtech.emptrack.ui.salary.adapter.SalaryRowAdapter
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class SalaryListActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySalaryListBinding
    private val vm: SalaryListViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var companyCode = ""; private var btCode = ""
    private var paidType = 3            // 1 Daily 2 Weekly 3 Monthly
    private var filter = "ALL"         // ALL / UNPAID / PAID
    private var available = listOf<Int>()

    private val apiFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val cal = Calendar.getInstance()
    private var fromDate = ""; private var toDate = ""

    private val adapter = SalaryRowAdapter(onPay = { openPay(it) }, onView = { openDetail(it) })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySalaryListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rvEmployees.layoutManager = LinearLayoutManager(this)
        binding.rvEmployees.adapter = adapter
        binding.ivBack.setOnClickListener { finish() }
        binding.btnPrev.setOnClickListener { stepPeriod(-1) }
        binding.btnNext.setOnClickListener { stepPeriod(+1) }
        binding.chipAll.setOnClickListener { filter = "ALL"; renderFilter() }
        binding.chipUnpaid.setOnClickListener { filter = "UNPAID"; renderFilter() }
        binding.chipPaid.setOnClickListener { filter = "PAID"; renderFilter() }

        observe()
        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            vm.loadPaidTypes(companyCode, btCode)
        }
    }

    private fun observe() {
        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }

        vm.availablePaidTypes.observe(this) { types ->
            available = types
            when {
                types.isEmpty() -> { binding.tabBar.visibility = View.GONE; binding.tvTitle.text = "Salary" }
                types.size == 1 -> { binding.tabBar.visibility = View.GONE; paidType = types.first(); binding.tvTitle.text = "Salary · ${paidName(paidType)}" }
                else -> { binding.tabBar.visibility = View.VISIBLE; buildTabs(types); paidType = types.first() }
            }
            setPeriodForType(); load()
        }

        vm.data.observe(this) { d ->
            d ?: return@observe
            binding.tvUnpaid.text = "₹${short(d.totalUnpaid)}"
            binding.tvPaid.text = "₹${short(d.totalPaid)}"
            binding.tvEmp.text = d.employeeCount.toString()
            val unpaid = d.employees.count { it.status == "UNPAID" }
            binding.chipAll.text = "All (${d.employees.size})"
            binding.chipUnpaid.text = "Unpaid ($unpaid)"
            binding.chipPaid.text = "Paid (${d.employees.size - unpaid})"
            renderFilter()
        }
    }

    private fun buildTabs(types: List<Int>) {
        binding.tabBar.removeAllViews()
        types.forEach { tp ->
            val tab = TextView(this).apply {
                text = paidName(tp)
                textSize = 12.5f; setTextColor(if (tp == paidType) 0xFF1D4ED8.toInt() else 0xFFCFE0FF.toInt())
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = android.view.Gravity.CENTER
                setPadding(0, dp(9), 0, dp(9))
                setBackgroundResource(if (tp == paidType) R.drawable.bg_tab_on else 0)
                layoutParams = android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(3),0,dp(3),0) }
                setOnClickListener { paidType = tp; buildTabs(types); setPeriodForType(); load() }
            }
            binding.tabBar.addView(tab)
        }
    }

    // period defaults per paid type
    private fun setPeriodForType() {
        val c = Calendar.getInstance()
        when (paidType) {
            1 -> { fromDate = apiFmt.format(c.time); toDate = fromDate }                 // Daily = today
            2 -> {                                                                       // Weekly = Sun..Sat
                c.firstDayOfWeek = Calendar.SUNDAY; c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                fromDate = apiFmt.format(c.time); c.add(Calendar.DAY_OF_YEAR, 6); toDate = apiFmt.format(c.time)
            }
            else -> {                                                                    // Monthly
                c.set(Calendar.DAY_OF_MONTH, 1); fromDate = apiFmt.format(c.time)
                c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH)); toDate = apiFmt.format(c.time)
            }
        }
        cal.time = apiFmt.parse(fromDate)!!
        updatePeriodLabel()
    }

    private fun stepPeriod(dir: Int) {

        when (paidType) {
            1 -> cal.add(Calendar.DAY_OF_YEAR, dir)

            2 -> cal.add(Calendar.WEEK_OF_YEAR, dir)

            else -> cal.add(Calendar.MONTH, dir)
        }

        val c = cal.clone() as Calendar

        when (paidType) {

            // DAILY
            1 -> {
                fromDate = apiFmt.format(c.time)
                toDate = fromDate
            }

            // WEEKLY - Monday to Sunday
            2 -> {
                c.firstDayOfWeek = Calendar.MONDAY

                // Move to Monday of the current week
                c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

                fromDate = apiFmt.format(c.time)

                // Move 6 days forward => Sunday
                c.add(Calendar.DAY_OF_YEAR, 6)

                toDate = apiFmt.format(c.time)
            }

            // MONTHLY
            else -> {
                c.set(Calendar.DAY_OF_MONTH, 1)
                fromDate = apiFmt.format(c.time)

                c.set(
                    Calendar.DAY_OF_MONTH,
                    c.getActualMaximum(Calendar.DAY_OF_MONTH)
                )

                toDate = apiFmt.format(c.time)
            }
        }

        updatePeriodLabel()
        load()
    }

    private fun updatePeriodLabel() {
        val disp = SimpleDateFormat("d MMM", Locale.getDefault())
        val f = apiFmt.parse(fromDate)!!; val t = apiFmt.parse(toDate)!!
        binding.tvPeriod.text = when (paidType) {
            1 -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(f)
            2 -> "${disp.format(f)} – ${disp.format(t)}"
            else -> SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(f)
        }
    }

    private fun load() = vm.load(companyCode, btCode, paidType, fromDate, toDate)

    private fun renderFilter() {
        val all = vm.data.value?.employees ?: emptyList()
        val rows = when (filter) { "UNPAID" -> all.filter { it.status == "UNPAID" }; "PAID" -> all.filter { it.status == "PAID" }; else -> all }
        adapter.submit(rows,toDate)
        binding.chipAll.isSelected = filter == "ALL"
        binding.chipUnpaid.isSelected = filter == "UNPAID"
        binding.chipPaid.isSelected = filter == "PAID"
        binding.layoutEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }


    private fun openDetail(r: SalaryRow) {
        val id = r.settlementId ?: return
        // open your settlement/payslip detail screen; passing settlementId
        startActivity(Intent(this, SettlementDetailActivity::class.java).apply {
            putExtra("settlementId", id)
            putExtra("empName", r.empName)
        })
    }

    private fun openPay(r: SalaryRow) {
        startActivity(Intent(this, PayActivity::class.java).apply {
            putExtra("empCode", r.empCode); putExtra("empName", r.empName)
            putExtra("companyCode", companyCode); putExtra("btCode", btCode)
            putExtra("paidType", paidType)
            putExtra("fromDate", fromDate); putExtra("toDate", toDate)
        })
    }

    override fun onResume() { super.onResume(); if (companyCode.isNotBlank()) load() }

    private fun paidName(t: Int) = when (t) { 1 -> "Daily"; 2 -> "Weekly"; else -> "Monthly" }
    private fun short(d: Double) = if (d >= 1000) "${trim(d/1000)}k" else trim(d)
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else String.format("%.1f", d)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
