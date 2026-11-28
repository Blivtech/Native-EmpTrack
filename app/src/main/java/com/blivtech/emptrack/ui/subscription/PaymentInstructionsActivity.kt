package com.blivtech.emptrack.ui.subscription

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.data.model.SubscribeRequest
import com.blivtech.emptrack.databinding.ActivityPaymentInstructionsBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.home.HomeActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.blivtech.emptrack.utils.SubscriptionGate
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Manual payment. Shows your GPay number + WhatsApp number.
 * "I've paid" → POST /mark-paid (status PENDING) + store local mark-paid date (1-day grace) → Home.
 */
@AndroidEntryPoint
class PaymentInstructionsActivity : BaseActivity() {

    private lateinit var binding: ActivityPaymentInstructionsBinding
    private val vm: SubscriptionViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    // 🔧 EDIT THESE — your real numbers
    private val gpayNumber = "+91 93455 45728"
    private val whatsappNumber = "+91 93455 45728"
    private val whatsappDigits = "+91 93455 45728"   // for wa.me link (country code + number, no +/spaces)

    private var btCode = ""
    private val plan by lazy { intent.getStringExtra("plan") ?: "PREMIUM" }
    private val cycle by lazy { intent.getStringExtra("billingCycle") ?: "YEARLY" }
    private val amount by lazy { intent.getDoubleExtra("amount", 0.0) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentInstructionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener { finish() }

        binding.tvPlanBadge.text = "${plan} · ${cycleLabel(cycle)}"
        binding.tvAmount.text = "₹${fmt(amount)}"
        binding.tvGpayNumber.text = gpayNumber
        binding.tvWhatsappNumber.text = whatsappNumber
        binding.tvNote.text = "Pay the exact amount ₹${fmt(amount)} and include your registered phone number in the message for faster activation."

        binding.btnCopy.setOnClickListener { copy(gpayNumber) }
        binding.btnWhatsApp.setOnClickListener { openWhatsApp() }
        binding.tvPaidDone.setOnClickListener { markPaid() }

        observe()
        lifecycleScope.launch { btCode = preferenceManager.btCode.first() }
    }

    private fun observe() {
        vm.markPaid.observe(this) { res ->
            res ?: return@observe
            when (res) {
                is Resource.Loading -> binding.tvPaidDone.isEnabled = false
                is Resource.Success -> {
                    // ✅ start the local 1-day grace
                    SubscriptionGate.recordMarkPaid(this)
                    vm.resetMarkPaid()
                    Snackbar.make(binding.root, "Payment noted — we'll verify & activate soon ✅", Snackbar.LENGTH_SHORT).show()
                    binding.root.postDelayed({ goHome() }, 900)
                }
                is Resource.Error -> {
                    binding.tvPaidDone.isEnabled = true
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun markPaid() {
        if (btCode.isBlank()) { Snackbar.make(binding.root, "Please wait…", Snackbar.LENGTH_SHORT).show(); return }
        vm.markPaid(SubscribeRequest(btCode = btCode, plan = plan, billingCycle = cycle))
    }

    private fun openWhatsApp() {
        val msg = Uri.encode("Hi, I've paid ₹${fmt(amount)} for the $plan ${cycleLabel(cycle)} plan. My registered phone: ")
        val url = "https://wa.me/$whatsappDigits?text=$msg"
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Snackbar.make(binding.root, "WhatsApp not installed", Snackbar.LENGTH_LONG).show()
        }
    }

    private fun copy(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("gpay", text.replace(" ", "")))
        Snackbar.make(binding.root, "Number copied", Snackbar.LENGTH_SHORT).show()
    }

    private fun goHome() {
        startActivity(Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun cycleLabel(c: String) = when (c) { "QUARTERLY" -> "Quarterly"; "HALF_YEARLY" -> "Half-Yearly"; else -> "Yearly" }
    private fun fmt(d: Double) = if (d % 1.0 == 0.0) String.format("%,d", d.toInt()) else String.format("%,.0f", d)
}
