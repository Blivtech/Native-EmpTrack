package com.blivtech.emptrack.ui.product

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import com.blivtech.emptrack.databinding.ActivityProductListBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.product.adapter.ProductAdapter
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ProductListActivity : BaseActivity() {

    private lateinit var binding: ActivityProductListBinding
    private val viewModel: ProductViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var btCode = ""; private var companyCode = ""
    private lateinit var adapter: ProductAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = ProductAdapter(onEdit = ::openEditor, onDelete = ::confirmDelete)
        binding.rvProducts.layoutManager = LinearLayoutManager(this)
        binding.rvProducts.adapter = adapter

        binding.ivBack.setOnClickListener { finish() }
        binding.btnAdd.setOnClickListener { openEditor(null) }
        binding.etSearch.addTextChangedListener { e -> filter(e?.toString().orEmpty()) }

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            binding.tvCompanyName.text = preferenceManager.selectedCompanyName.first()
            viewModel.init(companyCode, btCode)
        }

        observe()
    }

    private var all = listOf<ProductWithProcesses>()
    private fun observe() {
        viewModel.loading.observe(this) {
            binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE
        }
        viewModel.products.observe(this) {
            all = it
            filter(binding.etSearch.text?.toString().orEmpty())
        }
        viewModel.action.observe(this) { r ->
            r ?: return@observe
            when (r) {
                is Resource.Success -> Snackbar.make(binding.root, "Saved ✅", Snackbar.LENGTH_SHORT).show()
                is Resource.Error   -> Snackbar.make(binding.root, r.message, Snackbar.LENGTH_LONG).show()
                else -> {}
            }
            viewModel.resetAction()
        }
    }

    private fun filter(q: String) {
        val query = q.trim().lowercase()
        val list = if (query.isBlank()) all else all.filter {
            it.product.productName.lowercase().contains(query) ||
            it.product.categoryCode.lowercase().contains(query) ||
            it.product.productType.lowercase().contains(query)
        }
        adapter.submit(list)
        binding.tvCount.text = "${list.size} products"
        binding.layoutEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openEditor(pw: ProductWithProcesses?) {
        startActivity(Intent(this, ProductEditActivity::class.java).apply {
            putExtra("localId", pw?.product?.localId)   // null => NEW (codes empty)
        })
    }

    private fun confirmDelete(pw: ProductWithProcesses) {
        AlertDialog.Builder(this)
            .setTitle("Delete product?")
            .setMessage("${pw.product.productName}\n\nThis cannot be undone.")
            .setPositiveButton("Delete") { _, _ -> viewModel.delete(pw.product) }
            .setNegativeButton("Cancel", null).show()
    }
}
