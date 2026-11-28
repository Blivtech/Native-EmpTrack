package com.blivtech.emptrack.ui.empmods

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.R
import com.blivtech.emptrack.databinding.ActivityEmpListBinding
import com.blivtech.emptrack.ui.empmods.adapter.EntryListAdapter
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class EmpBonusActivity : RangeBaseActivity() {
    private lateinit var binding: ActivityEmpListBinding
    private val vm: EmpBonusViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager
    private val accent = 0xFF7C3AED.toInt()
    private val adapter = EntryListAdapter(accent)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmpListBinding.inflate(layoutInflater); setContentView(binding.root)
        readExtras(); defaultRange()
        binding.header.setBackgroundResource(R.drawable.bg_head_violet)
        binding.headerBar.tvTitle.text = "Bonus"; binding.tvTotalLabel.text = "TOTAL BONUS"
        binding.rvEntries.layoutManager = LinearLayoutManager(this); binding.rvEntries.adapter = adapter
        binding.headerBar.ivBack.setOnClickListener { finish() }
        bindHeader(binding.headerBar.tvEmpName, binding.headerBar.tvEmpMeta, binding.headerBar.tvAvatar, empCode)
        wireRange(binding.headerBar.layoutFrom, binding.headerBar.tvFrom, binding.headerBar.layoutTo, binding.headerBar.tvTo) { reload() }
        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.data.observe(this) { d ->
            d ?: return@observe
            binding.tvTotal.text = "₹${trim(d.totalAmount)}"; binding.tvTotal.setTextColor(accent)
            binding.tvCount.text = "${d.count} entries"
            val rows = d.entries.map { EntryListAdapter.Row(it.date, it.remarks, it.amount, typePill = it.bonusType.ifBlank { null },it.settled,0.0) }
            adapter.submit(rows); binding.layoutEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        }
        lifecycleScope.launch {
            if (btCode.isBlank()) btCode = preferenceManager.btCode.first()
            if (companyCode.isBlank()) companyCode = preferenceManager.selectedCompanyCode.first()
            reload()
        }
    }
    private fun reload() = vm.load(empCode, companyCode, btCode, fromDate, toDate)
}
