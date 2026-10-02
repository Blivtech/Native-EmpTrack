package com.blivtech.emptrack.ui.product

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.ProcessEntity
import com.blivtech.emptrack.data.local.entity.ProductEntity
import com.blivtech.emptrack.databinding.ActivityProductEditBinding
import com.blivtech.emptrack.databinding.SheetAddProcessBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class ProductEditActivity : BaseActivity() {

    private lateinit var binding: ActivityProductEditBinding
    private val viewModel: ProductViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var btCode = ""; private var companyCode = ""; private var companyName = ""
    private var createdBy = ""

    // editing state
    private var localId: String? = null
    private var productCode = ""              // "" => new
    private val processes = mutableListOf<ProcessEntity>()   // working copy

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        localId = intent.getStringExtra("localId")
        binding.ivBack.setOnClickListener { finish() }
        binding.btnAddProcess.setOnClickListener { showProcessSheet(null, -1) }
        binding.btnSave.setOnClickListener { save() }

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            companyName = preferenceManager.selectedCompanyName.first()
            createdBy = btCode
            viewModel.init(companyCode, btCode)
            if (localId != null) loadExisting(localId!!) else newProduct()
        }

        viewModel.action.observe(this) { r ->
            when (r) {
                is Resource.Success -> { Snackbar.make(binding.root, "Saved ✅", Snackbar.LENGTH_SHORT).show(); finish() }
                is Resource.Error   -> Snackbar.make(binding.root, r.message, Snackbar.LENGTH_LONG).show()
                else -> {}
            }
        }
    }

    private fun newProduct() {
        binding.tvTitle.text = "New Product"
        binding.tvCode.text = "New"
        productCode = ""; processes.clear(); renderProcesses()
    }

    private fun loadExisting(id: String) = lifecycleScope.launch {
        val pw = viewModel.load(id) ?: return@launch newProduct()
        binding.tvTitle.text = "Edit Product"
        binding.tvCode.text = pw.product.productCode.ifBlank { "Unsynced" }
        productCode = pw.product.productCode
        binding.etName.setText(pw.product.productName)
        binding.etCategory.setText(pw.product.categoryCode)
        binding.etType.setText(pw.product.productType)
        binding.etDescription.setText(pw.product.description)
        processes.clear(); processes.addAll(pw.processes); renderProcesses()
    }

    private fun renderProcesses() {
        binding.layoutProcesses.removeAllViews()
        processes.forEachIndexed { i, pr ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_process, binding.layoutProcesses, false)
            row.findViewById<TextView>(R.id.tvProcessName).text = pr.processName
            val unit = if (pr.rateType.isNotBlank()) " · ${pr.rateType}" else ""
            row.findViewById<TextView>(R.id.tvProcessRate).text = "₹${trim(pr.rate)}$unit"
            row.findViewById<View>(R.id.ivEditProcess).setOnClickListener { showProcessSheet(pr, i) }
            row.findViewById<View>(R.id.ivDeleteProcess).setOnClickListener { processes.removeAt(i); renderProcesses() }
            binding.layoutProcesses.addView(row)
        }
    }

    private fun showProcessSheet(existing: ProcessEntity?, index: Int) {
        val sb = SheetAddProcessBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sb.root)

        sb.tvSheetTitle.text = if (existing == null) "Add process" else "Edit process"
        existing?.let {
            sb.etProcessName.setText(it.processName)
            sb.etRate.setText(if (it.rate == 0.0) "" else trim(it.rate))
            sb.etUnit.setText(it.rateType)
        }
        sb.ivClose.setOnClickListener { dialog.dismiss() }
        sb.btnCancel.setOnClickListener { dialog.dismiss() }
        sb.btnAddProcess.setOnClickListener {
            val name = sb.etProcessName.text.toString().trim()
            val rate = sb.etRate.text.toString().toDoubleOrNull() ?: 0.0
            val unit = sb.etUnit.text.toString().trim()
            if (name.isEmpty()) { sb.etProcessName.error = "Enter process name"; return@setOnClickListener }

            val row = (existing ?: ProcessEntity(
                companyCode = companyCode, btCode = btCode,
                productLocalId = localId ?: "tmp",         // fixed on save
                localProcessId = "tmp_" + UUID.randomUUID(),
                processCode = "",                          // NEW process => empty
                processName = "", rate = 0.0, rateType = "", isActive = true
            )).copy(processName = name, rate = rate, rateType = unit)

            if (existing == null || index < 0) processes.add(row) else processes[index] = row
            renderProcesses()
            dialog.dismiss()
        }
        dialog.show()
    }

    // ---- save (NEW => codes empty ; EDIT => existing codes) ----
    private fun save() {
        val name = binding.etName.text.toString().trim()
        if (name.isEmpty()) { binding.etName.error = "Enter product name"; return }

        val lid = localId ?: ("tmp_" + UUID.randomUUID())
        val product = ProductEntity(
            companyCode = companyCode, btCode = btCode, localId = lid,
            productCode = productCode,                 // "" for new
            productName = name,
            categoryCode = binding.etCategory.text.toString().trim(),
            productType = binding.etType.text.toString().trim(),
            description = binding.etDescription.text.toString().trim(),
            isActive = true, createdBy = createdBy, synced = false
        )
        val procs = processes.map {
            it.copy(companyCode = companyCode, btCode = btCode, productLocalId = lid)
        }
        viewModel.save(product, procs)
    }

    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}
