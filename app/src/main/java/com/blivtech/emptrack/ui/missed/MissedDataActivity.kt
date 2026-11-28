package com.blivtech.emptrack.ui.missed

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.data.model.MissedData
import com.blivtech.emptrack.data.model.MissedDay
import com.blivtech.emptrack.databinding.ActivityMissedDataBinding
import com.blivtech.emptrack.ui.missed.adapter.MissedDayAdapter
import com.blivtech.emptrack.ui.workentry.EmployeeSelectionActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class MissedDataActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMissedDataBinding
    private val vm: MissedViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var companyCode = ""; private var btCode = ""
    private var tab = "ATT"                 // ATT | WORK
    private val cal = Calendar.getInstance()
    private val monthApi = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    private val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    private val attAdapter = MissedDayAdapter(isAttendance = true)  { openMark(it) }
    private val workAdapter = MissedDayAdapter(isAttendance = false) { openAdd(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMissedDataBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rv.layoutManager = LinearLayoutManager(this)
        binding.rv.adapter = attAdapter
        binding.ivBack.setOnClickListener { finish() }
        binding.btnPrev.setOnClickListener { cal.add(Calendar.MONTH, -1); load() }
        binding.btnNext.setOnClickListener { cal.add(Calendar.MONTH, +1); load() }
        binding.tabAtt.setOnClickListener { switchTab("ATT") }
        binding.tabWork.setOnClickListener { switchTab("WORK") }
        binding.tabAtt.isSelected = true

        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.data.observe(this) { it?.let { d -> render(d) } }

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            load()
        }
    }

    private fun load() {
        binding.tvMonth.text = monthLabel.format(cal.time)
        vm.load(companyCode, btCode, monthApi.format(cal.time))
    }

    private fun switchTab(t: String) {
        tab = t
        binding.tabAtt.isSelected = t == "ATT"
        binding.tabWork.isSelected = t == "WORK"
        binding.tvTabAttLbl.setTextColor(if (t == "ATT") 0xFF1D4ED8.toInt() else 0xFFCFE0FF.toInt())
        binding.tvTabWorkLbl.setTextColor(if (t == "WORK") 0xFF1D4ED8.toInt() else 0xFFCFE0FF.toInt())
        binding.rv.adapter = if (t == "ATT") attAdapter else workAdapter
        vm.data.value?.let { render(it) }
    }

    private fun render(d: MissedData) {
        binding.tvAttCount.text = d.attendanceCount.toString()
        binding.tvWorkCount.text = d.workEntryCount.toString()
        binding.tvAttCount.visibility = if (d.attendanceCount > 0) View.VISIBLE else View.GONE
        binding.tvWorkCount.visibility = if (d.workEntryCount > 0) View.VISIBLE else View.GONE

        val list = if (tab == "ATT") d.attendance else d.workEntry
        if (tab == "ATT") attAdapter.submit(d.attendance) else workAdapter.submit(d.workEntry)

        // summary banner
        val count = if (tab == "ATT") d.attendanceCount else d.workEntryCount
        binding.tvSummary.text = if (tab == "ATT") "$count days not marked" else "$count days missing entry"
        binding.tvSummarySub.text = if (tab == "ATT") "Attendance missing this month" else "No work entry recorded this month"
        binding.tvSummaryVal.text = count.toString()

        val empty = list.isEmpty()
        binding.layoutEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        binding.summaryCard.visibility = if (empty) View.GONE else View.VISIBLE
        binding.rv.visibility = if (empty) View.GONE else View.VISIBLE
        binding.tvEmpty.text = if (tab == "ATT") "No missed attendance this month" else "No missed work entry this month"
    }

    // ✅ Mark → back to Home, which opens the Attendance tab on that date (no new activity)
    private fun openMark(m: MissedDay) {
        setResult(RESULT_OK, Intent().putExtra(EXTRA_ATTENDANCE_DATE, m.date))   // m.date = "yyyy-MM-dd"
        finish()
    }

    // ✅ Add → Work Entry employee list opened on that date
    private fun openAdd(m: MissedDay) {
        startActivity(
            Intent(this, EmployeeSelectionActivity::class.java)
                .putExtra(EmployeeSelectionActivity.EXTRA_DATE, m.date)
        )
    }

    override fun onResume() { super.onResume(); if (companyCode.isNotBlank()) load() }

    companion object {
        const val EXTRA_ATTENDANCE_DATE = "attendanceDate"
    }
}