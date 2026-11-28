package com.blivtech.emptrack.ui.subscription

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.databinding.ActivityBillingHistoryBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BillingHistoryActivity : BaseActivity() {

    private lateinit var binding: ActivityBillingHistoryBinding
    private val vm: SubscriptionViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBillingHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.ivBack.setOnClickListener { finish() }

        vm.history.observe(this) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.layoutRows.removeAllViews()
                    val rows = res.data.history
                    binding.tvEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                    rows.forEach { r ->
                        val v = LayoutInflater.from(this).inflate(R.layout.item_billing_row, binding.layoutRows, false)
                        v.findViewById<TextView>(R.id.tvTitle).text = "${pretty(r.plan)} · ${cycle(r.billingCycle)}"
                        v.findViewById<TextView>(R.id.tvMeta).text = "${r.startDate ?: ""}${r.expiryDate?.let { " – $it" } ?: ""} · ${r.action ?: ""}"
                        v.findViewById<TextView>(R.id.tvAmount).text = if ((r.amount ?: 0.0) <= 0) "Free" else "₹${fmt(r.amount!!)}"
                        binding.layoutRows.addView(v)
                    }
                }
                is Resource.Error -> { binding.progressBar.visibility = View.GONE }
            }
        }
        lifecycleScope.launch { vm.loadHistory(preferenceManager.btCode.first()) }
    }

    private fun pretty(p: String?) = when (p?.uppercase()) { "PREMIUM" -> "Premium"; "STANDARD" -> "Standard"; "TRIAL" -> "Free Trial"; else -> p ?: "" }
    private fun cycle(c: String?) = when (c?.uppercase()) { "QUARTERLY" -> "Quarterly"; "HALF_YEARLY" -> "Half-Yearly"; "YEARLY" -> "Yearly"; else -> c ?: "" }
    private fun fmt(d: Double) = if (d % 1.0 == 0.0) String.format("%,d", d.toInt()) else String.format("%,.0f", d)
}
