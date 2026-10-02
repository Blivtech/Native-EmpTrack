package com.blivtech.emptrack.ui.workentry

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.EntryWorkEntity
import com.blivtech.emptrack.data.local.ProductEntryEntity
import com.blivtech.emptrack.data.local.entity.ProcessEntity
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import com.blivtech.emptrack.databinding.ActivityWorkEntryBinding
import com.blivtech.emptrack.databinding.SheetAddWorkLineBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class WorkEntryActivity : BaseActivity() {

    private lateinit var binding: ActivityWorkEntryBinding
    private val viewModel: WorkEntryViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var btCode = ""; private var companyCode = ""; private var createdBy = ""
    private lateinit var empCode: String
    private lateinit var entryDate: String
    private var entryNo = ""
    private var remarks = ""
    private val lines = mutableListOf<EntryWorkEntity>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWorkEntryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        empCode = intent.getStringExtra("empCode") ?: run { finish(); return }
        entryDate = intent.getStringExtra("entryDate") ?: ""

        binding.ivBack.setOnClickListener { finish() }
        binding.btnAddLine.setOnClickListener { showLineSheet(null, null) }
        binding.btnSave.setOnClickListener { save() }

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            createdBy = btCode
            viewModel.start(companyCode, btCode, entryDate)   // loads products for the pickers
            delay(100)
            loadEmployeeDay()
        }

        viewModel.action.observe(this) { r ->
            when (r) {
                is Resource.Success -> { Snackbar.make(binding.root, "Saved ✅", Snackbar.LENGTH_SHORT).show(); finish() }
                is Resource.Error   -> Snackbar.make(binding.root, r.message, Snackbar.LENGTH_LONG).show()
                else -> {}
            }
        }
    }

    private fun loadEmployeeDay() = lifecycleScope.launch {
        val (header, works) = viewModel.loadEmployeeDay(empCode)
        entryNo = header?.entryNo.orEmpty()
        remarks = header?.remarks.orEmpty()
        val name = viewModel.empName(empCode)
        binding.tvTitle.text = name
        binding.tvSubtitle.text = "$empCode · $entryDate"
        binding.tvAvatar.text = name.trim().take(1).uppercase().ifBlank { "?" }
        binding.tvEmpName.text = name
        binding.tvEmpMeta.text = if (entryNo.isBlank()) "New entry" else "Entry $entryNo"
        lines.clear(); lines.addAll(works)
        render()
    }

    private fun render() {
        binding.layoutProducts.removeAllViews()
        val grouped = lines.filter { it.isActive }.groupBy { it.productCode }
        grouped.forEach { (productCode, rows) ->
            val card = LayoutInflater.from(this).inflate(R.layout.item_entry_product, binding.layoutProducts, false)
            card.findViewById<TextView>(R.id.tvProductName).text = viewModel.productName(productCode)
            card.findViewById<TextView>(R.id.tvSubtotal).text = "₹${trim(rows.sumOf { it.amount })}"
            val host = card.findViewById<android.widget.LinearLayout>(R.id.layoutRows)
            rows.forEach { line ->
                val rv = LayoutInflater.from(this).inflate(R.layout.item_entry_work, host, false)
                rv.findViewById<TextView>(R.id.tvProcess).text = viewModel.processName(productCode, line.processCode)
                rv.findViewById<TextView>(R.id.tvCalc).text = "${trim(line.quantity)} × ₹${trim(line.rate)}"
                rv.findViewById<TextView>(R.id.tvAmount).text = "₹${trim(line.amount)}"
                rv.findViewById<View>(R.id.ivEdit).setOnClickListener { showLineSheet(line, productCode) }
                rv.findViewById<View>(R.id.ivDelete).setOnClickListener {
                    lines.remove(line); render()
                }
                host.addView(rv)
            }
            card.findViewById<View>(R.id.btnAddProcess).setOnClickListener { showLineSheet(null, productCode) }
            binding.layoutProducts.addView(card)
        }
        binding.tvDayTotal.text = "₹${trim(lines.filter { it.isActive }.sumOf { it.amount })}"
    }

    // ---- add / edit line with product + process pickers from Room ----

    private fun showLineSheet(existing: EntryWorkEntity?, presetProductCode: String?) {
        val sb = SheetAddWorkLineBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sb.root)
        sb.tvSheetTitle.text = if (existing == null) "Add work line" else "Edit work line"

        val products = viewModel.products.value.orEmpty()

        // what's already used today (exclude the line we're editing)
        val used = lines.filter { it.isActive && it.localLineId != existing?.localLineId }
        fun usedProcessesFor(productCode: String) =
            used.filter { it.productCode == productCode }.map { it.processCode }.toSet()
        fun productFullyUsed(p: ProductWithProcesses): Boolean {
            val active = p.processes.filter { it.isActive }
            if (active.isEmpty()) return false
            val u = usedProcessesFor(p.product.productCode.ifBlank { p.product.localId })
            return active.all { (it.processCode.ifBlank { it.localProcessId }) in u }
        }

        val startProductCode = existing?.productCode ?: presetProductCode
        var selProduct: ProductWithProcesses? = products.firstOrNull {
            it.product.productCode == startProductCode || it.product.localId == startProductCode
        }
        var selProcess: ProcessEntity? = selProduct?.processes?.firstOrNull {
            it.processCode == existing?.processCode || it.localProcessId == existing?.processCode
        }

        fun recompute() {
            val qty = sb.etQty.text.toString().toDoubleOrNull() ?: 0.0
            sb.tvAmount.text = "₹${trim(qty * (selProcess?.rate ?: 0.0))}"
        }
        fun bindProduct() { sb.tvProduct.text = selProduct?.product?.productName ?: "Select product" }
        fun bindProcess() {
            sb.tvProcess.text = selProcess?.let { "${it.processName} · ₹${trim(it.rate)} / ${it.rateType}" } ?: "Select process"
            recompute()
        }
        bindProduct(); bindProcess()
        existing?.let { sb.etQty.setText(if (it.quantity == 0.0) "" else trim(it.quantity)) }
        sb.etQty.addTextChangedListenerCompat { recompute() }

        // ---- PRODUCT picker: only products that still have a free process ----
        val productLocked = (existing != null) || (presetProductCode != null)   // editing / add-to-this-product
        if (productLocked) { sb.tvProduct.isEnabled = false; sb.tvProduct.alpha = 0.6f }
        else {
            sb.tvProduct.isEnabled = true; sb.tvProduct.alpha = 1f
            sb.tvProduct.setOnClickListener {
                val available = products.filter { !productFullyUsed(it) }
                if (available.isEmpty()) { toast("All products already selected"); return@setOnClickListener }
                val names = available.map { it.product.productName }.toTypedArray()
                AlertDialog.Builder(this).setTitle("Select product")
                    .setItems(names) { _, i -> selProduct = available[i]; selProcess = null; bindProduct(); bindProcess() }
                    .show()
            }
        }

        // ---- PROCESS picker: hide processes already used for this product ----
        sb.tvProcess.setOnClickListener {
            val product = selProduct ?: run { toast("Pick a product first"); return@setOnClickListener }
            val usedSet = usedProcessesFor(product.product.productCode.ifBlank { product.product.localId })
            val available = product.processes.filter {
                it.isActive && (it.processCode.ifBlank { it.localProcessId }) !in usedSet
            }
            if (available.isEmpty()) { toast("All processes already selected for this product"); return@setOnClickListener }
            val names = available.map { "${it.processName}  ₹${trim(it.rate)}/${it.rateType}" }.toTypedArray()
            AlertDialog.Builder(this).setTitle("Select process")
                .setItems(names) { _, i -> selProcess = available[i]; bindProcess() }
                .show()
        }

        sb.ivClose.setOnClickListener { dialog.dismiss() }
        sb.btnCancel.setOnClickListener { dialog.dismiss() }
        sb.btnAdd.setOnClickListener {
            val product = selProduct; val process = selProcess
            val qty = sb.etQty.text.toString().toDoubleOrNull() ?: 0.0
            if (product == null || process == null || qty <= 0) { toast("Pick product, process and quantity"); return@setOnClickListener }

            // final guard: this product+process pair must not already exist (excluding the edited line)
            val pCode = product.product.productCode.ifBlank { product.product.localId }
            val prCode = process.processCode.ifBlank { process.localProcessId }
            val clash = used.any { it.productCode == pCode && it.processCode == prCode }
            if (clash) { toast("Already selected — this process is already added"); return@setOnClickListener }

            val row = (existing ?: EntryWorkEntity(
                companyCode = companyCode, btCode = btCode, empCode = empCode, entryDate = entryDate,
                localLineId = java.util.UUID.randomUUID().toString(),
                productCode = "", processCode = "", quantity = 0.0, rate = 0.0, amount = 0.0
            )).copy(productCode = pCode, processCode = prCode, quantity = qty, rate = process.rate, amount = qty * process.rate, isActive = true)

            if (existing == null) lines.add(row)
            else lines[lines.indexOfFirst { it.localLineId == existing.localLineId }] = row
            render(); dialog.dismiss()
        }
        dialog.show()
    }

    private fun toast(msg: String) =
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
    private fun save() {
        if (lines.none { it.isActive }) { Snackbar.make(binding.root, "Add at least one work line", Snackbar.LENGTH_SHORT).show(); return }
        val header = ProductEntryEntity(
            companyCode = companyCode, btCode = btCode, empCode = empCode, entryDate = entryDate,
            entryNo = entryNo,                       // "" => create ; value => update
            remarks = remarks.ifBlank { "Employee daily work" },
            isActive = true, createdBy = createdBy, synced = false
        )
        viewModel.save(header, lines.toList())
    }

    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()
}

// tiny helper so we don't depend on core-ktx version
private inline fun android.widget.EditText.addTextChangedListenerCompat(crossinline after: () -> Unit) {
    addTextChangedListener(object : android.text.TextWatcher {
        override fun afterTextChanged(s: android.text.Editable?) = after()
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
    })
}