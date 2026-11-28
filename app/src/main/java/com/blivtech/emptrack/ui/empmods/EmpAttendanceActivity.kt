package com.blivtech.emptrack.ui.empmods

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.databinding.ActivityEmpAttendanceBinding
import com.blivtech.emptrack.ui.empmods.adapter.AttendanceDayAdapter
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class EmpAttendanceActivity : RangeBaseActivity() {
    private lateinit var binding: ActivityEmpAttendanceBinding
    private val vm: EmpAttendanceViewModel by viewModels()
    @Inject
    lateinit var preferenceManager: PreferenceManager
    private val adapter = AttendanceDayAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmpAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        readExtras(); defaultRange()
        binding.headerBar.tvTitle.text = "Attendance";
        binding.rvDays.layoutManager = LinearLayoutManager(this); binding.rvDays.adapter = adapter
        binding.headerBar.ivBack.setOnClickListener { finish() }
        bindHeader(
            binding.headerBar.tvEmpName,
            binding.headerBar.tvEmpMeta,
            binding.headerBar.tvAvatar,
            "$empCode"
        )
        wireRange(
            binding.headerBar.layoutFrom,
            binding.headerBar.tvFrom,
            binding.headerBar.layoutTo,
            binding.headerBar.tvTo
        ) { reload() }

        vm.loading.observe(this) {
            binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE
        }
        vm.error.observe(this) {
            it?.let { m ->
                Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show()
            }
        }
        vm.data.observe(this) { d ->
            d ?: return@observe
            binding.tvPresent.text = formatNumber(d.present); binding.tvLeave.text = formatNumber(d.leave)
            binding.tvHoliday.text = d.holiday.toString(); binding.tvWeekOff.text =
            d.weekOff.toString()
            binding.tvPct.text = "${d.attendancePercent}%"
            binding.pctFill.layoutParams = binding.pctFill.layoutParams.apply { }
            binding.pctFill.post {
                val w = (binding.pctTrack.width * (d.attendancePercent / 100f)).toInt()
                binding.pctFill.layoutParams = binding.pctFill.layoutParams.apply { width = w }
            }
            adapter.submit(d.days)
            binding.layoutEmpty.visibility = if (d.days.isEmpty()) View.VISIBLE else View.GONE
        }

        lifecycleScope.launch {
            if (btCode.isBlank()) btCode = preferenceManager.btCode.first()
            if (companyCode.isBlank()) companyCode = preferenceManager.selectedCompanyCode.first()
            reload()
        }
    }

    private fun reload() = vm.load(empCode, companyCode, btCode, fromDate, toDate)

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            value.toString()
        }
    }
}
