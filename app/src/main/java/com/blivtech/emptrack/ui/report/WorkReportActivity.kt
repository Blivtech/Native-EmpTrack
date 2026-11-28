package com.blivtech.emptrack.ui.report

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.data.model.WorkReport
import com.blivtech.emptrack.databinding.ActivityWorkReportBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.report.adapter.ReportEmployeeAdapter
import com.blivtech.emptrack.utils.PdfFileOpener
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class WorkReportActivity : BaseActivity() {

    private lateinit var binding: ActivityWorkReportBinding
    private val viewModel: WorkReportViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var btCode = ""; private var companyCode = "" ;private var companyName = "";private var addres = ""
    private val apiFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dispFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    private var from = ""; private var to = apiFmt.format(Date())
    private lateinit var adapter: ReportEmployeeAdapter
    private var current: WorkReport? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWorkReportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ✅ default: this month (1st..today)
        val cal = Calendar.getInstance(); cal.set(Calendar.DAY_OF_MONTH, 1)
        from = apiFmt.format(cal.time)

        adapter = ReportEmployeeAdapter {}
        binding.rvEmployees.layoutManager = LinearLayoutManager(this)
        binding.rvEmployees.adapter = adapter

        binding.ivBack.setOnClickListener { finish() }
        binding.layoutFrom.setOnClickListener { pick(true) }
        binding.layoutTo.setOnClickListener { pick(false) }
        binding.chipWeek.setOnClickListener { quickWeek() }
        binding.chipMonth.setOnClickListener { quickMonth() }
        binding.btnPdf.setOnClickListener { exportPdf() }


        observe()
        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
             addres=viewModel.getCompanyAddress(companyCode)
            updateLabels(); reload()
        }


    }

    private fun observe() {
        viewModel.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        viewModel.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show(); viewModel.clearError() } }
        viewModel.report.observe(this) { r ->
            current = r
            if (r == null) { adapter.submit(emptyList()); binding.layoutEmpty.visibility = View.VISIBLE; return@observe }
            binding.layoutEmpty.visibility = if (r.employees.isEmpty()) View.VISIBLE else View.GONE
            binding.tvSumEmp.text = r.totalEmployees.toString()
            binding.tvSumQty.text = trim(r.totalQuantity)
            binding.tvSumAmt.text = "₹${trim(r.totalAmount)}"
            adapter.submit(r.employees)
        }
    }

    private fun reload() { viewModel.load(companyCode, btCode, from, to) }

    private fun pick(isFrom: Boolean) {
        val base = if (isFrom) from else to
        val cal = Calendar.getInstance().apply { time = apiFmt.parse(base) ?: Date() }
        DatePickerDialog(this, { _, y, m, d ->
            cal.set(y, m, d); val v = apiFmt.format(cal.time)
            if (isFrom) from = v else to = v
            updateLabels(); reload()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }
    // ✅ This week = Monday..today. Steps back to Monday, so on a Sunday it no longer jumps to tomorrow.
    private fun quickWeek() {
        val cal = Calendar.getInstance()
        val daysSinceMonday = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7      // Mon=0 … Sun=6
        cal.add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
        from = apiFmt.format(cal.time); to = apiFmt.format(Date()); updateLabels(); reload()
    }
    private fun quickMonth() {
        val cal = Calendar.getInstance(); cal.set(Calendar.DAY_OF_MONTH, 1)
        from = apiFmt.format(cal.time); to = apiFmt.format(Date()); updateLabels(); reload()
    }
    private fun updateLabels() {
        binding.tvFrom.text = dispFmt.format(apiFmt.parse(from)!!)
        binding.tvTo.text = dispFmt.format(apiFmt.parse(to)!!)
    }

    private fun exportPdf() {
        val r = current ?: run { Snackbar.make(binding.root, "No data to export", Snackbar.LENGTH_SHORT).show(); return }
        if (r.employees.isEmpty()) { Snackbar.make(binding.root, "No data to export", Snackbar.LENGTH_SHORT).show(); return }
        val file = WorkReportPdfBuilder.build(this, r,companyName,addres)
        val uri = PdfFileOpener.saveToDownloads(this, file)
        if (uri != null) Snackbar.make(binding.root, "Saved to Downloads ✓", Snackbar.LENGTH_LONG)
            .setAction("Open") { PdfFileOpener.openUri(this, uri) }.show()
        else Snackbar.make(binding.root, "Couldn't save report", Snackbar.LENGTH_SHORT).show()
    }

    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}