package com.blivtech.emptrack.ui.workentry

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.data.local.entity.EmployeeEntity
import com.blivtech.emptrack.databinding.ActivityEmployeeSelectionBinding
import com.blivtech.emptrack.ui.workentry.adapter.EmployeeSelectAdapter
import com.blivtech.emptrack.utils.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class EmployeeSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmployeeSelectionBinding
    private val viewModel: WorkEntryViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var btCode = ""; private var companyCode = ""
    private val apiFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dispFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    private var date = apiFmt.format(Date())
    private lateinit var adapter: EmployeeSelectAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmployeeSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = EmployeeSelectAdapter { openEntry(it) }
        binding.rvEmployees.layoutManager = LinearLayoutManager(this)
        binding.rvEmployees.adapter = adapter

        binding.ivBack.setOnClickListener { finish() }
        binding.layoutDate.setOnClickListener { pickDate() }
        binding.etSearch.addTextChangedListener { render() }

        viewModel.employees.observe(this) { render() }   // employees load -> render
        viewModel.works.observe(this) { render() }       // entries layer tick/total on top
        viewModel.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }

        // ✅ Opened for a specific date (e.g. from Missed Data) → start on that date
        intent.getStringExtra(EXTRA_DATE)
            ?.takeIf { s -> runCatching { apiFmt.parse(s) }.getOrNull() != null }
            ?.let { date = it }

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            updateDateLabel()
            viewModel.start(companyCode, btCode, date)    // loads employees + products + entries
        }
    }

    companion object {
        const val EXTRA_DATE = "date"                     // "yyyy-MM-dd"
    }

    private fun render() {
        val employees = viewModel.employees.value.orEmpty()
        val works = viewModel.works.value.orEmpty()
        val byEmp = works.groupBy { it.empCode }
        val q = binding.etSearch.text?.toString()?.trim()?.lowercase().orEmpty()

        val rows = employees
            .filter { q.isBlank() || it.name.lowercase().contains(q) || it.empCode.lowercase().contains(q) }
            .map { e ->
                val w = byEmp[e.empCode].orEmpty()
                EmployeeSelectAdapter.Row(e, w.size, w.sumOf { it.amount })
            }
        adapter.submit(rows)

        val entered = rows.count { it.lineCount > 0 }
        binding.tvEntered.text = entered.toString()
        binding.tvPending.text = (rows.size - entered).toString()
        binding.tvDayTotal.text = "₹${trim(works.sumOf { it.amount })}"
        binding.tvCount.text = "${rows.size} employees"
    }

    private fun openEntry(e: EmployeeEntity) {
        startActivity(Intent(this, WorkEntryActivity::class.java).apply {
            putExtra("empCode", e.empCode)
            putExtra("entryDate", date)
        })
    }

    private fun pickDate() {
        val cal = Calendar.getInstance().apply { time = apiFmt.parse(date) ?: Date() }
        val dialog = DatePickerDialog(this, { _, y, m, d ->
            cal.set(y, m, d); date = apiFmt.format(cal.time)
            updateDateLabel(); viewModel.setDate(date)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        // ✅ Same as Attendance: future dates blocked (work entry also rejects them)
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    private fun updateDateLabel() {
        bindDateCard(apiFmt.parse(date) ?: Date())
    }

    // ─────────────────────────────────
    // ✅ Blue date card — day name, date tile, Today/Yesterday chip
    // ─────────────────────────────────
    private fun bindDateCard(d: Date) {
        val loc = Locale.ENGLISH
        binding.tvDateNum.text = SimpleDateFormat("d", loc).format(d)                    // 25
        binding.tvDateMon.text = SimpleDateFormat("MMM", loc).format(d).uppercase(loc)   // OCT
        binding.tvDayName.text = SimpleDateFormat("EEEE", loc).format(d)                 // Sunday
        binding.tvDate.text    = SimpleDateFormat("MMMM yyyy", loc).format(d)            // October 2026

        val days = daysFromToday(d)
        if (days == 0 || days == -1) {
            binding.tvDateChip.text       = if (days == 0) "Today" else "Yesterday"
            binding.tvDateChip.visibility = View.VISIBLE
        } else {
            binding.tvDateChip.visibility = View.GONE
        }
    }

    private fun daysFromToday(d: Date): Int {
        fun startOfDay(x: Date): Long = Calendar.getInstance().apply {
            time = x
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return Math.round((startOfDay(d) - startOfDay(Date())) / 86_400_000.0).toInt()
    }
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()

    override fun onResume() { super.onResume(); if (companyCode.isNotBlank()) viewModel.refresh() }
}