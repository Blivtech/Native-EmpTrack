package com.blivtech.emptrack.ui.empmods

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.databinding.ActivityEmpWorkBinding
import com.blivtech.emptrack.ui.empmods.adapter.WorkDayAdapter
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class EmpWorkActivity : RangeBaseActivity() {
    private lateinit var binding: ActivityEmpWorkBinding
    private val vm: EmpWorkViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager
    private val adapter = WorkDayAdapter()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmpWorkBinding.inflate(layoutInflater); setContentView(binding.root)
        readExtras(); defaultRange()
        binding.headerBar.tvTitle.text = "Work";

        binding.rvDays.layoutManager = LinearLayoutManager(this); binding.rvDays.adapter = adapter
        binding.headerBar.ivBack.setOnClickListener { finish() }
        bindHeader(binding.headerBar.tvEmpName, binding.headerBar.tvEmpMeta, binding.headerBar.tvAvatar, "$empCode · piece-rate")
        wireRange(binding.headerBar.layoutFrom, binding.headerBar.tvFrom, binding.headerBar.layoutTo, binding.headerBar.tvTo) { reload() }
        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.data.observe(this) { d ->
            d ?: return@observe
            binding.tvDays.text = d.days.toString(); binding.tvQty.text = trim(d.totalQuantity); binding.tvAmount.text = "₹${trim(d.totalAmount)}"
            adapter.submit(d.entries); binding.layoutEmpty.visibility = if (d.entries.isEmpty()) View.VISIBLE else View.GONE
        }
        lifecycleScope.launch {
            if (btCode.isBlank()) btCode = preferenceManager.btCode.first()
            if (companyCode.isBlank()) companyCode = preferenceManager.selectedCompanyCode.first()
            reload()
        }
    }
    private fun reload() = vm.load(empCode, companyCode, btCode, fromDate, toDate)
}
