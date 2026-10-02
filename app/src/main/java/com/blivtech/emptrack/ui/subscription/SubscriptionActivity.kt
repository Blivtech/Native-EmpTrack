package com.blivtech.emptrack.ui.subscription

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.R
import com.blivtech.emptrack.databinding.ActivitySubscriptionBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SubscriptionActivity : BaseActivity() {

    private lateinit var binding: ActivitySubscriptionBinding
    private var plan = Plan.STANDARD
    private var cycle = Cycle.HALF_YEARLY
    private val cycleRows = mutableMapOf<Cycle, View>()

    // trial state (pass via intent, or read from your prefs/subscription status)
    private var trialUsed = false          // true if this company already used the trial
    private var trialDaysLeft = 0          // >0 if currently on trial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySubscriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        trialUsed = intent.getBooleanExtra("trialUsed", false)
        trialDaysLeft = intent.getIntExtra("trialDaysLeft", 0)

        binding.ivBack.setOnClickListener { finish() }
        binding.ptStandard.setOnClickListener { selectPlan(Plan.STANDARD) }
        binding.ptPremium.setOnClickListener { selectPlan(Plan.PREMIUM) }
        binding.ctaTrial.setOnClickListener { startTrial() }
        binding.cta.setOnClickListener { subscribe() }

        buildCycleRows()
        selectPlan(Plan.STANDARD)
        bindTrialState()
    }

    private fun bindTrialState() {
        when {
            trialDaysLeft > 0 -> {   // already on trial
                binding.trialCard.visibility = View.VISIBLE
                binding.trialTitle.text = "Trial active — $trialDaysLeft days left"
                binding.trialSub.text = "Subscribe now to keep access after it ends"
                binding.trialBadge.text = "$trialDaysLeft DAYS"
                binding.ctaTrial.visibility = View.GONE      // can't start again
                binding.orPay.visibility = View.GONE
            }
            trialUsed -> {           // trial finished/used
                binding.trialCard.visibility = View.GONE
                binding.ctaTrial.visibility = View.GONE
                binding.orPay.visibility = View.GONE
            }
            else -> {                // eligible for free trial
                binding.trialCard.visibility = View.VISIBLE
                binding.trialTitle.text = "Start with a 7-day free trial"
                binding.trialSub.text = "No charge today · cancel anytime"
                binding.trialBadge.text = "FREE 7 DAYS"
                binding.ctaTrial.visibility = View.VISIBLE
                binding.orPay.visibility = View.VISIBLE
            }
        }
    }

    private fun selectPlan(p: Plan) {
        plan = p
        val prem = p == Plan.PREMIUM
        binding.ptStandard.setBackgroundResource(if (!prem) R.drawable.bg_tab_blue else R.drawable.bg_tab_off)
        binding.ptPremium.setBackgroundResource(if (prem) R.drawable.bg_tab_gold else R.drawable.bg_tab_off)
        binding.ptStandard.setTextColor(if (!prem) 0xFFFFFFFF.toInt() else 0xFF64748B.toInt())
        binding.ptPremium.setTextColor(if (prem) 0xFFFFFFFF.toInt() else 0xFF64748B.toInt())
        binding.tvBase.text = "₹${plan.monthlyBase} / month + GST"
        binding.tvFeatHead.text = "${plan.title.uppercase()} INCLUDES"
        refreshCycles()
    }

    private fun buildCycleRows() {
        binding.cyclesContainer.removeAllViews(); cycleRows.clear()
        Cycle.values().forEach { c ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_cycle, binding.cyclesContainer, false)
            row.setOnClickListener { cycle = c; refreshCycles() }
            binding.cyclesContainer.addView(row); cycleRows[c] = row
        }
    }

    private fun refreshCycles() {
        val prem = plan == Plan.PREMIUM
        Cycle.values().forEach { c ->
            val row = cycleRows[c] ?: return@forEach
            val sel = c == cycle
            row.setBackgroundResource(when { sel && prem -> R.drawable.bg_cycle_sel_gold; sel -> R.drawable.bg_cycle_sel_blue; else -> R.drawable.bg_cycle })
            row.findViewById<View>(R.id.radioDot).visibility = if (sel) View.VISIBLE else View.GONE
            row.findViewById<View>(R.id.radio).setBackgroundResource(if (sel) (if (prem) R.drawable.bg_radio_gold else R.drawable.bg_radio_blue) else R.drawable.bg_radio_off)
            row.findViewById<TextView>(R.id.tvName).text = c.label
            val save = row.findViewById<TextView>(R.id.tvSave)
            if (c.discountPct > 0) { save.visibility = View.VISIBLE; save.text = "Save ${c.discountPct}%" } else save.visibility = View.GONE
            row.findViewById<TextView>(R.id.tvSub).text = if (c.months == 1) "Billed every month" else "${c.months} months · ₹${Pricing.perMonth(plan, c)}/mo"
            row.findViewById<TextView>(R.id.tvAmt).text = "₹${format(Pricing.total(plan, c))}"
            row.findViewById<TextView>(R.id.tvGst).text = "₹${format(Pricing.net(plan, c))} + ${Pricing.GST_PCT}% GST"
        }
        val total = Pricing.total(plan, cycle)
        binding.tvPayLabel.text = if (trialDaysLeft > 0 || !trialUsed) "${plan.title} · ${cycle.label} · then" else "${plan.title} · ${cycle.label}"
        binding.tvPayTotal.text = "₹${format(total)}"
        binding.cta.text = "Subscribe · Pay ₹${format(total)}"
        binding.cta.setBackgroundResource(if (prem) R.drawable.bg_btn_gold else R.drawable.bg_btn_blue)
    }

    private fun startTrial() {
        // TODO: POST /api/subscription/start-trial {companyCode, btCode, plan}
        // On success: unlock app for 7 days, set trialUsed=true / trialDaysLeft=7, finish().
        Snackbar.make(binding.root, "Starting 7-day free trial · ${plan.title}", Snackbar.LENGTH_LONG).show()
    }

    private fun subscribe() {
        // TODO: launch payment for plan + cycle + Pricing.total(plan, cycle)
        Snackbar.make(binding.root, "Subscribe ${plan.title} · ${cycle.label} · ₹${format(Pricing.total(plan, cycle))}", Snackbar.LENGTH_LONG).show()
    }

    private fun format(v: Int) = "%,d".format(v)
}
