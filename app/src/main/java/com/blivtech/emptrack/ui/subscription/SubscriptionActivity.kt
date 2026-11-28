package com.blivtech.emptrack.ui.subscription

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.PlanPrice
import com.blivtech.emptrack.data.model.SubStatus
import com.blivtech.emptrack.databinding.ActivitySubscriptionBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Plan screen.
 *  - Shows CURRENT plan + status + expiry date (from /status).
 *  - Loads /plans, cycle toggle (Quarterly/Half/Yearly), Standard/Premium cards.
 *  - Subscribe → PaymentInstructionsActivity with the chosen plan+cycle+price.
 *  - Opened with blocked=true (expired gate) → back disabled.
 */
@AndroidEntryPoint
class SubscriptionActivity : BaseActivity() {

    private lateinit var binding: ActivitySubscriptionBinding
    private val vm: SubscriptionViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private var btCode = ""
    private val blocked by lazy { intent.getBooleanExtra("blocked", false) }

    private var cycle = "YEARLY"              // QUARTERLY / HALF_YEARLY / YEARLY
    private var plan = "PREMIUM"              // selected plan
    private var allPlans = listOf<PlanPrice>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySubscriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.visibility = if (blocked) View.GONE else View.VISIBLE
        binding.ivBack.setOnClickListener { finish() }

        setupCycleTabs()
        binding.cardStandard.setOnClickListener { plan = "STANDARD"; render() }
        binding.cardPremium.setOnClickListener { plan = "PREMIUM"; render() }
        binding.btnSubscribe.setOnClickListener { goPayment() }
        binding.tvHistory.setOnClickListener {
            startActivity(Intent(this, BillingHistoryActivity::class.java))
        }

        observe()
        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            vm.checkStatus(btCode)   // current plan + trial banner
            vm.loadPlans()
        }
    }

    private fun setupCycleTabs() {
        binding.tabQuarterly.setOnClickListener { cycle = "QUARTERLY"; render() }
        binding.tabHalf.setOnClickListener { cycle = "HALF_YEARLY"; render() }
        binding.tabYearly.setOnClickListener { cycle = "YEARLY"; render() }
    }

    private fun observe() {
        vm.plans.observe(this) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> { binding.progressBar.visibility = View.GONE; allPlans = res.data.plans; render() }
                is Resource.Error -> { binding.progressBar.visibility = View.GONE; Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show() }
            }
        }
        vm.status.observe(this) { res ->
            if (res is Resource.Success) {
                renderCurrentPlan(res.data)
                renderBanner(res.data)
            }
        }
    }

    // ── CURRENT PLAN card ──
    private fun renderCurrentPlan(s: SubStatus) {
        if (s.plan.equals("NONE", true)) { binding.currentPlanCard.visibility = View.GONE; return }
        binding.currentPlanCard.visibility = View.VISIBLE

        binding.tvCurrentPlan.text = when (s.plan.uppercase()) {
            "TRIAL"    -> "Free Trial"
            "STANDARD" -> "Standard" + cycleSuffix(s.billingCycle)
            "PREMIUM"  -> "Premium" + cycleSuffix(s.billingCycle)
            else       -> s.plan
        }

        val chip = binding.tvCurrentStatus
        when (s.status.uppercase()) {
            "ACTIVE"  -> { chip.text = "Active";  chip.setBackgroundResource(R.drawable.bg_tag_green); chip.setTextColor(0xFF15803D.toInt()) }
            "TRIAL"   -> { chip.text = "Trial";   chip.setBackgroundResource(R.drawable.bg_tag_blue);  chip.setTextColor(0xFF1D4ED8.toInt()) }
            "PENDING" -> { chip.text = "Pending"; chip.setBackgroundResource(R.drawable.bg_trial);     chip.setTextColor(0xFFB45309.toInt()) }
            else      -> { chip.text = "Expired"; chip.setBackgroundResource(R.drawable.bg_chip_red_on);   chip.setTextColor(0xFFDC2626.toInt()) }
        }

        binding.tvCurrentExpiry.text = when {
            s.expiryDate.isNullOrBlank() -> ""
            s.expired                    -> "Expired on ${s.expiryDate}"
            else                         -> "Expires ${s.expiryDate} · ${s.daysLeft} days left"
        }
    }

    // ── small banner (trial / expired / pending) ──
    private fun renderBanner(s: SubStatus) {
        when (s.status.uppercase()) {
            "TRIAL" -> { binding.trialBanner.visibility = View.VISIBLE
                binding.tvTrialText.text = "Trial: ${s.daysLeft} days left"
                binding.tvTrialSub.text = "Subscribe now to keep access" }
            "EXPIRED", "NONE" -> { binding.trialBanner.visibility = View.VISIBLE
                binding.tvTrialText.text = "Plan expired"
                binding.tvTrialSub.text = if (s.trialUsed) "Trial already used · choose a plan" else "Choose a plan to continue" }
            "PENDING" -> { binding.trialBanner.visibility = View.VISIBLE
                binding.tvTrialText.text = "Payment under verification"
                binding.tvTrialSub.text = "We'll activate your plan shortly" }
            else -> binding.trialBanner.visibility = View.GONE
        }
    }

    private fun priceOf(plan: String, cycle: String): PlanPrice? =
        allPlans.firstOrNull { it.plan.equals(plan, true) && it.billingCycle.equals(cycle, true) }

    private fun render() {
        styleTab(binding.tabQuarterly, cycle == "QUARTERLY")
        styleTab(binding.tabHalf, cycle == "HALF_YEARLY")
        styleTab(binding.tabYearly, cycle == "YEARLY")

        val std = priceOf("STANDARD", cycle)
        val prem = priceOf("PREMIUM", cycle)
        val per = when (cycle) { "QUARTERLY" -> "/ 3 months"; "HALF_YEARLY" -> "/ 6 months"; else -> "/ year" }

        std?.let {
            binding.tvStdPrice.text = "₹${fmt(it.finalPrice)}"
            binding.tvStdPer.text = per
            binding.tvStdStrike.visibility = if (it.discountPercent > 0) View.VISIBLE else View.GONE
            binding.tvStdStrike.text = "₹${fmt(it.basePrice)}"
            binding.tvStdStrike.paintFlags = binding.tvStdStrike.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
        }
        prem?.let {
            binding.tvPremPrice.text = "₹${fmt(it.finalPrice)}"
            binding.tvPremPer.text = per
            binding.tvPremStrike.visibility = if (it.discountPercent > 0) View.VISIBLE else View.GONE
            binding.tvPremStrike.text = "₹${fmt(it.basePrice)}"
            binding.tvPremStrike.paintFlags = binding.tvPremStrike.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
        }

        binding.cardStandard.setBackgroundResource(if (plan == "STANDARD") R.drawable.bg_plan_sel else R.drawable.bg_plan)
        binding.cardPremium.setBackgroundResource(if (plan == "PREMIUM") R.drawable.bg_plan_sel_prem else R.drawable.bg_plan_prem)
        binding.radioStandard.setBackgroundResource(if (plan == "STANDARD") R.drawable.bg_radio_on else R.drawable.bg_radio_off)
        binding.radioPremium.setBackgroundResource(if (plan == "PREMIUM") R.drawable.bg_radio_on_prem else R.drawable.bg_radio_off)

        val sel = priceOf(plan, cycle)
        binding.tvPaySummary.text = "$plan · ${cycleLabel(cycle)}"
        binding.tvPayAmount.text = "₹${fmt(sel?.finalPrice ?: 0.0)}"
        binding.btnSubscribe.text = "Subscribe · ₹${fmt(sel?.finalPrice ?: 0.0)}"
    }

    private fun goPayment() {
        val sel = priceOf(plan, cycle) ?: return
        startActivity(Intent(this, PaymentInstructionsActivity::class.java).apply {
            putExtra("plan", plan)
            putExtra("billingCycle", cycle)
            putExtra("amount", sel.finalPrice)
            putExtra("cycleMonths", sel.cycleMonths)
        })
    }

    private fun styleTab(tv: TextView, on: Boolean) {
        tv.setBackgroundResource(if (on) R.drawable.bg_cycle_sel else 0)
        tv.setTextColor(getColor(if (on) R.color.blue_dark else android.R.color.darker_gray))
    }

    private fun cycleLabel(c: String) = when (c) { "QUARTERLY" -> "Quarterly"; "HALF_YEARLY" -> "Half-Yearly"; else -> "Yearly" }
    private fun cycleSuffix(c: String?) = when (c?.uppercase()) { "QUARTERLY" -> " · Quarterly"; "HALF_YEARLY" -> " · Half-Yearly"; "YEARLY" -> " · Yearly"; else -> "" }
    private fun fmt(d: Double) = if (d % 1.0 == 0.0) String.format("%,d", d.toInt()) else String.format("%,.0f", d)

    override fun onBackPressed() { if (!blocked) super.onBackPressed() }
}