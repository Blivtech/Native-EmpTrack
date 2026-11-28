package com.blivtech.emptrack.ui.report

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.ShiftEntity
import com.blivtech.emptrack.data.model.WeeklyEmployeeSummaryDto
import com.blivtech.emptrack.databinding.ActivityWeeklyReportBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.report.adapter.WeeklyReportAdapter
import com.blivtech.emptrack.utils.PdfFileOpener
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.blivtech.emptrack.utils.ShimmerHelper
import com.blivtech.emptrack.utils.WeeklyReportPdfBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WeeklyReportActivity : BaseActivity() {

    private lateinit var binding: ActivityWeeklyReportBinding
    private val viewModel: WeeklyReportViewModel by viewModels()
    private val weeklyAdapter by lazy {
        WeeklyReportAdapter { emp, type -> openEmployeeDetail(emp, type) }
    }

    @Inject
    lateinit var preferenceManager: PreferenceManager

    private var btCode      = ""
    private var companyCode = ""
    private var companyName = ""

    // ✅ State
    private var currentTab    = "OVERALL"
    private var selectedShift: ShiftEntity? = null
    private var shifts        = listOf<ShiftEntity>()

    // ✅ Storage permission (only used on Android 9 and below)
    private val requestWrite =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) generateAndDownloadPdf()
            else Snackbar.make(
                binding.root, "Storage permission needed to save", Snackbar.LENGTH_SHORT
            ).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWeeklyReportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycleScope.launch {
            btCode      = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            companyName = preferenceManager.selectedCompanyName.first()

            setupUI()
            setupTabs()
            observeData()
            setupDownloadBar()
        }
    }

    // ─────────────────────────────────
    // ✅ Setup UI
    // ─────────────────────────────────
    private fun setupUI() {
        binding.tvCompanyName.text = companyName
        binding.ivBack.setOnClickListener { finish() }

        binding.btnPrevWeek.setOnClickListener {
            viewModel.prevWeek()
            loadData()
        }
        binding.btnNextWeek.setOnClickListener {
            viewModel.nextWeek()
            loadData()
        }
        binding.rvWeeklyRows.layoutManager =
            androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.rvWeeklyRows.adapter = weeklyAdapter
    }


    private fun setupTabs() {
        binding.tabOverall.setOnClickListener {
            if (currentTab != "OVERALL") {
                currentTab = "OVERALL"
                updateTabUI()
                binding.scrollShiftChips.visibility = View.GONE
                loadData()
            }
        }

        binding.tabShiftWise.setOnClickListener {
            if (currentTab != "SHIFT") {
                currentTab = "SHIFT"
                updateTabUI()
                binding.scrollShiftChips.visibility = View.VISIBLE
                loadData()
            }
        }

        updateTabUI()
    }

    private fun updateTabUI() {
        binding.tabOverall.isSelected   = currentTab == "OVERALL"
        binding.tabShiftWise.isSelected = currentTab == "SHIFT"
    }

    // ─────────────────────────────────
    // ✅ Build shift chips
    // ─────────────────────────────────
    private fun buildShiftChips(shiftList: List<ShiftEntity>) {
        shifts = shiftList
        binding.layoutShiftChips.removeAllViews()

        shiftList.forEachIndexed { index, shift ->
            val chip = TextView(this).apply {
                text = "${viewModel.shiftEmoji(shift.shiftName)} ${shift.shiftName}"
                textSize = 12f
                setTextColor(Color.parseColor("#9E9E9E"))
                setPadding(28, 14, 28, 14)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 10 }
                setBackgroundResource(R.drawable.bg_badge_grey)
            }

            chip.setOnClickListener {
                selectedShift = shift
                // ✅ Reset all chips
                for (i in 0 until binding.layoutShiftChips.childCount) {
                    val v = binding.layoutShiftChips.getChildAt(i) as? TextView
                    v?.setBackgroundResource(R.drawable.bg_badge_grey)
                    v?.setTextColor(Color.parseColor("#9E9E9E"))
                }
                // ✅ Highlight selected
                chip.setBackgroundResource(R.drawable.bg_card_working)
                chip.setTextColor(Color.parseColor("#27500A"))
                loadData()
            }

            // ✅ Auto select first
            if (index == 0) {
                selectedShift = shift
                chip.setBackgroundResource(R.drawable.bg_card_working)
                chip.setTextColor(Color.parseColor("#27500A"))
            }

            binding.layoutShiftChips.addView(chip)
        }
    }

    private fun observeData() {

        viewModel.weekLabel.observe(this) {
            binding.tvWeekLabel.text = it
        }
        viewModel.weekSubLabel.observe(this) {
            binding.tvWeekSubLabel.text = it
        }

        // ✅ Loading
        viewModel.loading.observe(this) { isLoading ->
            if (isLoading) {
                ShimmerHelper.show(
                    binding.shimmerLayout,
                    binding.layoutTable,
                    binding.layoutSummaryStrip
                )
            } else {
                ShimmerHelper.hide(
                    binding.shimmerLayout,
                    binding.layoutTable,
                    binding.layoutSummaryStrip
                )
            }
        }

        // ✅ Error
        viewModel.error.observe(this) { error ->
            error ?: return@observe
            Snackbar.make(binding.root, error, Snackbar.LENGTH_LONG).show()


            viewModel.resetError()
        }

        // ✅ Overall report
        viewModel.overallReport.observe(this) { report ->
            if (report == null) {
                buildTable(emptyList())
                return@observe
            }

            updateSummaryStrip(
                report.totalPresent,
                report.totalAbsent,
                report.totalHoliday,
                report.totalWeekOff
            )
            buildTable(report.employees)
        }

        // ✅ Shift report
        viewModel.shiftReport.observe(this) { report ->
            if (report == null) {
                buildTable(emptyList())
                return@observe
            }
            report ?: return@observe
            updateSummaryStrip(
                report.totalPresent,
                report.totalAbsent,
                report.totalHoliday,
                report.totalWeekOff
            )
            buildTable(report.employees)
        }

        // ✅ Shifts from Room
        viewModel.getShifts(companyCode).observe(this) { shiftList ->
            buildShiftChips(shiftList)
        }

        loadData()
    }

    // ─────────────────────────────────
    // ✅ Load data based on tab
    // ─────────────────────────────────
    private fun loadData() {
        if (currentTab == "OVERALL") {
            binding.tabOverall.isSelected   = currentTab == "OVERALL"
            viewModel.loadOverallReport(btCode, companyCode)
        } else {
            val shift = selectedShift ?: return
            viewModel.loadShiftReport(
                btCode, companyCode, shift.shiftCode
            )
        }
    }

    // ─────────────────────────────────
    // ✅ Update summary strip
    // ─────────────────────────────────
    private fun updateSummaryStrip(
        present: Double, absent: Double,
        holiday: Int, weekOff: Int
    ) {
        binding.tvPresent.text = formatNumber(present)
        binding.tvLeave.text  = formatNumber(absent)
        binding.tvHoliday.text = holiday.toString()
        binding.tvWeekOff.text = weekOff.toString()
    }


    private fun buildTable(employees: List<WeeklyEmployeeSummaryDto>) {
        if (employees.isEmpty()) {
            binding.layoutEmpty.visibility     = View.VISIBLE
            binding.rvWeeklyRows.visibility    = View.GONE
        } else {
            binding.layoutEmpty.visibility     = View.GONE
            binding.rvWeeklyRows.visibility    = View.VISIBLE
            weeklyAdapter.submitList(employees)
        }
        binding.layoutTable.visibility = View.VISIBLE
    }


    private fun openEmployeeDetail(
        emp: WeeklyEmployeeSummaryDto,
        type: String
    ) {
        if (currentTab == "OVERALL") {
            // Overall → combined across shifts
            startActivity(
                Intent(this, WeeklyOverallDetailActivity::class.java).apply {
                    putExtra("btCode",      btCode)
                    putExtra("companyCode", companyCode)
                    putExtra("weekStart",   viewModel.weekStart.value)   // yyyy-MM-dd Monday (API)
                    putExtra("weekLabel",   viewModel.weekLabel.value)   // display
                    putExtra("empCode",     emp.empCode)
                    putExtra("empName",     emp.empName)
                    putExtra("department",  emp.deptName)
                    putExtra("type",        type)
                }
            )
        } else {
            // Shift-wise → your existing screen (unchanged)
            startActivity(
                Intent(this, EmployeeWeeklyDetailActivity::class.java).apply {
                    putExtra("btCode",      btCode)
                    putExtra("companyCode", companyCode)
                    putExtra("shiftCode",   emp.shiftCode)
                    putExtra("shiftName",   emp.shiftName)
                    putExtra("shiftEmoji",  viewModel.shiftEmoji(emp.shiftName))
                    putExtra("weekStart",   viewModel.weekStart.value)
                    putExtra("weekEnd",     viewModel.weekEnd.value)
                    putExtra("weekLabel",   viewModel.weekLabel.value)
                    putExtra("empCode",     emp.empCode)
                    putExtra("empName",     emp.empName)
                    putExtra("department",  emp.deptName)
                    putExtra("type",        type)
                }
            )
        }
    }

    // ─────────────────────────────────
    // ✅ Download bar
    // ─────────────────────────────────
    private fun setupDownloadBar() {
        // NOTE: id per the weekly layout pack. If your download view id differs,
        // change binding.btnDownload to your actual id (e.g. binding.imgDownload).
        binding.btnDownload.setOnClickListener {
            downloadWithPermission()
        }
    }

    private fun downloadWithPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val perm = android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            if (checkSelfPermission(perm) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestWrite.launch(perm)
                return
            }
        }
        generateAndDownloadPdf()
    }

    private fun generateAndDownloadPdf() {
        val weekLabel = viewModel.weekLabel.value ?: return
        val weekSub   = viewModel.weekSubLabel.value ?: ""

        val file = when (currentTab) {
            "OVERALL" -> {
                val report = viewModel.overallReport.value ?: run {
                    Snackbar.make(binding.root, "No data to export", Snackbar.LENGTH_SHORT).show()
                    return
                }
                WeeklyReportPdfBuilder.buildOverallPdf(
                    context      = this,
                    companyName  = companyName,
                    weekLabel    = weekLabel,
                    weekSubLabel = weekSub,
                    totalPresent = report.totalPresent,
                    totalAbsent  = report.totalAbsent,
                    totalHoliday = report.totalHoliday,
                    totalWeekOff = report.totalWeekOff,
                    employees    = report.employees
                )
            }
            "SHIFT" -> {
                // ✅ Currently selected shift only — to export ALL shifts, load each first
                // (same fetchShiftReportOnce() pattern as the monthly report).
                val report = viewModel.shiftReport.value ?: run {
                    Snackbar.make(binding.root, "No data to export", Snackbar.LENGTH_SHORT).show()
                    return
                }
                val shiftName = selectedShift?.shiftName
                    ?: report.employees.firstOrNull()?.shiftName ?: "Shift"
                WeeklyReportPdfBuilder.buildShiftWisePdf(
                    context      = this,
                    companyName  = companyName,
                    weekLabel    = weekLabel,
                    weekSubLabel = weekSub,
                    shiftReports = listOf(
                        WeeklyReportPdfBuilder.WeeklyShiftReport(
                            shiftName = shiftName,
                            present   = report.totalPresent,
                            absent    = report.totalAbsent,
                            holiday   = report.totalHoliday,
                            weekOff   = report.totalWeekOff,
                            employees = report.employees
                        )
                    )
                )
            }
            else -> return
        }

        val uri = PdfFileOpener.saveToDownloads(this, file)
        if (uri != null) {
            Snackbar.make(binding.root, "Saved to Downloads ✓", Snackbar.LENGTH_LONG)
                .setAction("Open") { PdfFileOpener.openUri(this, uri) }
                .show()
        } else {
            Snackbar.make(binding.root, "Couldn't save the report", Snackbar.LENGTH_SHORT).show()
        }
    }
    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            value.toString()
        }
    }
    private fun showWeekPicker() {
        val cal = java.util.Calendar.getInstance()
        viewModel.weekStart.value?.let { ws ->
            try {
                val p = ws.split("-")
                cal.set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt())
            } catch (_: Exception) {}
        }
        val dp = android.app.DatePickerDialog(
            this,
            { _, y, m, d -> viewModel.goToWeek(y, m + 1, d); loadData() },  // m is 0-based
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH),
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
        dp.datePicker.maxDate = System.currentTimeMillis()   // no future weeks
        dp.show()
    }

}
