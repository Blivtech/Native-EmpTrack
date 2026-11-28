package com.blivtech.emptrack.ui.salary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.databinding.ActivitySalaryPayBinding
import com.blivtech.emptrack.databinding.SheetManualDeductionBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class PayActivity : BaseActivity() {

    private lateinit var binding: ActivitySalaryPayBinding
    private val vm: PayViewModel by viewModels()
    @Inject lateinit var preferenceManager: PreferenceManager

    private val empCode by lazy { intent.getStringExtra("empCode") ?: "" }
    private val empName by lazy { intent.getStringExtra("empName") ?: "" }
    private val companyCode by lazy { intent.getStringExtra("companyCode") ?: "" }
    private val btCode by lazy { intent.getStringExtra("btCode") ?: "" }
    private val paidType by lazy { intent.getIntExtra("paidType", 3) }
    private val fromDate by lazy { intent.getStringExtra("fromDate") ?: "" }
    private val toDate by lazy { intent.getStringExtra("toDate") ?: "" }

    private var earnings: Earnings? = null
    private val manual = mutableListOf<SettleRequest.Ded>()   // manual deductions (editable)
    private var payMode = "CASH"

    // checkable OT/Advance state
    private val optChecked = mutableMapOf<String, Boolean>()   // key -> ticked?
    private val optAmount  = mutableMapOf<String, Double>()    // key -> amount applied (advance can be partial)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySalaryPayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener { finish() }
        binding.tvTitle.text = empName
        binding.tvAvatar.text = empName.trim().take(1).uppercase().ifBlank { "?" }
        binding.tvEmpName.text = empName
        binding.tvEmpCode.text = empCode
        binding.btnAddDed.setOnClickListener { showManualSheet() }
        binding.btnPay.setOnClickListener { showPaySheet()}
        // binding.btnPay.isEnabled= isPeriodEnded()

        vm.loading.observe(this) { binding.progressBar.visibility = if (it) View.VISIBLE else View.GONE }
        vm.error.observe(this) { it?.let { m -> Snackbar.make(binding.root, m, Snackbar.LENGTH_LONG).show() } }
        vm.earnings.observe(this) { it?.let { e -> earnings = e; renderEarnings(e); renderTotals() } }
        vm.paid.observe(this) { id -> id?.let {
            Snackbar.make(binding.root, "Paid ✅ ($it)", Snackbar.LENGTH_SHORT).show(); finish() } }

        lifecycleScope.launch {
            vm.loadEarnings(companyCode, btCode, empCode, fromDate, toDate)
        }
    }

    private fun renderEarnings(e: Earnings) {
        binding.tvCalc.text = if (e.calculationType == 2) "Work" else "Attendance"
        binding.tvType.text = if (e.salaryType == 2) "Fixed" else "Daily"
        binding.tvPaidType.text = "Paid ${paidName(e.paidType ?: paidType)}"

        // EARNINGS section = THIS PERIOD's positive lines (Fixed/Base + OT + Bonus) — pending shown separately
        binding.layoutEarnings.removeAllViews()
        e.earnings.filter { it.sign == "+" && it.key != PENDING_KEY }.forEach { ln ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_pay_line, binding.layoutEarnings, false)
            row.findViewById<TextView>(R.id.tvLbl).text = ln.label
            row.findViewById<TextView>(R.id.tvSub).apply { text = ln.sub ?: ""; visibility = if (ln.sub.isNullOrBlank()) View.GONE else View.VISIBLE }
            val amt = row.findViewById<TextView>(R.id.tvAmt)
            amt.text = "₹" + trim(ln.amount); amt.setTextColor(0xFF16A34A.toInt())
            binding.layoutEarnings.addView(row)
        }
        // ✅ previous pending = its own amber row, after this period's earnings
        val prev = previousPending()
        if (prev > 0) {
            val row = LayoutInflater.from(this).inflate(R.layout.item_pay_line, binding.layoutEarnings, false)
            row.findViewById<TextView>(R.id.tvLbl).text = "Previous pending"
            row.findViewById<TextView>(R.id.tvSub).apply { text = "Carried from earlier unpaid balance"; visibility = View.VISIBLE }
            val amt = row.findViewById<TextView>(R.id.tvAmt)
            amt.text = "+ ₹" + trim(prev); amt.setTextColor(0xFFB45309.toInt())
            binding.layoutEarnings.addView(row)
        }
        // subtotal = this period's earnings only (pending excluded)
        binding.tvAfterAuto.text = "₹${trim(periodEarnings())}"

        // init + render advance checkbox
        e.optionalItems.forEach { item ->
            if (!optChecked.containsKey(item.key)) optChecked[item.key] = item.defaultChecked
            if (!optAmount.containsKey(item.key))
                optAmount[item.key] = if (item.partial) item.amount.coerceAtMost(item.outstanding) else item.amount
        }
        renderOptional(e)   // renders fixed negatives (LOP) + advance checkbox into layoutOptional
    }

    // Deductions area: fixed negatives (LOP) as plain rows + Advance as a checkable row
    private fun renderOptional(e: Earnings) {
        binding.layoutOptional.removeAllViews()
        // 1) fixed auto-deductions (e.g. Loss of pay) — plain rows, not checkable
        e.earnings.filter { it.sign == "-" }.forEach { ln ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_pay_line, binding.layoutOptional, false)
            row.findViewById<TextView>(R.id.tvLbl).text = ln.label
            row.findViewById<TextView>(R.id.tvSub).apply { text = ln.sub ?: ""; visibility = if (ln.sub.isNullOrBlank()) View.GONE else View.VISIBLE }
            val amt = row.findViewById<TextView>(R.id.tvAmt)
            amt.text = "− ₹" + trim(ln.amount); amt.setTextColor(0xFFDC2626.toInt())
            binding.layoutOptional.addView(row)
        }
        // 2) optional items (Advance) — checkable
        e.optionalItems.forEach { item ->
            val on = optChecked[item.key] == true
            val row = LayoutInflater.from(this).inflate(R.layout.item_pay_optional, binding.layoutOptional, false)
            row.findViewById<TextView>(R.id.tvLbl).text = item.label
            row.findViewById<TextView>(R.id.tvSub).apply {
                text = item.sub ?: ""; visibility = if (item.sub.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            val cbx = row.findViewById<View>(R.id.cbx)
            cbx.isSelected = on
            val neg = item.sign == "-"
            val applied = optAmount[item.key] ?: item.amount
            val amt = row.findViewById<TextView>(R.id.tvAmt)
            amt.text = (if (neg) "− ₹" else "+ ₹") + trim(applied)
            amt.setTextColor(if (neg) 0xFFDC2626.toInt() else 0xFF16A34A.toInt())
            row.alpha = if (on) 1f else 0.5f
            val carry = row.findViewById<TextView>(R.id.tvCarry)
            carry.visibility = if (on) View.GONE else View.VISIBLE   // unticked → will carry

            // advance partial input (only when this is a partial item and ticked)
            val advRow = row.findViewById<View>(R.id.layoutAdvInput)
            if (item.partial) {
                advRow.visibility = if (on) View.VISIBLE else View.GONE
                val et = row.findViewById<android.widget.EditText>(R.id.etAdv)
                val max = row.findViewById<TextView>(R.id.tvMax)
                max.text = "of ₹${trim(item.outstanding)}"
                et.setText(trim(applied))
                et.addTextChangedListener(object : android.text.TextWatcher {
                    override fun afterTextChanged(s: android.text.Editable?) {
                        val v = (s?.toString()?.replace(",", "")?.toDoubleOrNull() ?: 0.0)
                            .coerceIn(0.0, item.outstanding)
                        optAmount[item.key] = v
                        renderTotals()
                    }
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                })
                row.findViewById<View>(R.id.tvFull).setOnClickListener {
                    optAmount[item.key] = item.outstanding; et.setText(trim(item.outstanding)); renderTotals()
                }
            } else {
                advRow.visibility = View.GONE
            }

            val toggle = View.OnClickListener {
                optChecked[item.key] = !(optChecked[item.key] == true)
                renderOptional(e); renderTotals()
            }
            cbx.setOnClickListener(toggle)
            row.findViewById<View>(R.id.rowHead).setOnClickListener(toggle)

            binding.layoutOptional.addView(row)
        }
    }

    // ---- pending helpers: server sends pending as a "+" line with key PENDING ----
    private fun previousPending(): Double =
        earnings?.earnings?.filter { it.sign == "+" && it.key == PENDING_KEY }?.sumOf { it.amount } ?: 0.0

    /** this period's earnings: positive lines except pending, plus ticked optional "+" items */
    private fun periodEarnings(): Double {
        val e = earnings ?: return 0.0
        return e.earnings.filter { it.sign == "+" && it.key != PENDING_KEY }.sumOf { it.amount } + optSum("+")
    }

    /** this period's net = period earnings − (LOP + ticked advance + manual) */
    private fun periodNet(): Double {
        val e = earnings ?: return 0.0
        val fixedNeg = e.earnings.filter { it.sign == "-" }.sumOf { it.amount }
        return periodEarnings() - fixedNeg - optSum("-") - manual.sumOf { it.amount }
    }

    // sum of ticked optional items by sign
    private fun optSum(sign: String): Double {
        val e = earnings ?: return 0.0
        return e.optionalItems.filter { it.sign == sign && optChecked[it.key] == true }
            .sumOf { optAmount[it.key] ?: it.amount }
    }

    private fun renderManual() {
        binding.layoutManual.removeAllViews()
        manual.forEach { d ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_pay_manual, binding.layoutManual, false)
            row.findViewById<TextView>(R.id.tvLbl).text = d.type
            row.findViewById<TextView>(R.id.tvSub).text = d.remarks ?: ""
            row.findViewById<TextView>(R.id.tvAmt).text = "− ₹${trim(d.amount)}"
            row.findViewById<View>(R.id.ivDel).setOnClickListener { manual.remove(d); renderManual(); renderTotals() }
            binding.layoutManual.addView(row)
        }
        // Total deductions = fixed negatives (LOP) + ticked advance + manual
        val e = earnings
        val fixedNeg = e?.earnings?.filter { it.sign == "-" }?.sumOf { it.amount } ?: 0.0
        val totalDed = fixedNeg + optSum("-") + manual.sumOf { it.amount }
        binding.tvManualTotal.text = "− ₹${trim(totalDed)}"
    }

    private fun renderTotals() {
        earnings ?: return
        // tvNet = TOTAL PAYABLE (this period net + previous pending) — same number the server uses
        val payable = currentNet()
        binding.tvNet.text = "₹${trim(payable)}"
        binding.btnPay.text = "Pay ₹${trim(payable)} ✓"
        renderManual()
    }

    /** total payable = this period net + previous pending (used by the pay sheet) */
    private fun currentNet(): Double = periodNet() + previousPending()

    private fun showManualSheet() {
        val sb = SheetManualDeductionBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(this); dialog.setContentView(sb.root)
        var type = "PF"
        val chips = mapOf("PF" to sb.chipPf, "FINE" to sb.chipFine, "DAMAGE" to sb.chipDamage, "LOAN" to sb.chipLoan, "OTHER" to sb.chipOther)
        fun paint() { chips.forEach { (k, v) -> v.isSelected = k == type
            v.setBackgroundResource(if (k == type) R.drawable.bg_chip_red_on else R.drawable.bg_chip_off)
            v.setTextColor(if (k == type) 0xFFB91C1C.toInt() else 0xFF475569.toInt()) } }
        chips.forEach { (k, v) -> v.setOnClickListener { type = k; paint() } }
        paint()
        sb.ivClose.setOnClickListener { dialog.dismiss() }
        sb.btnCancel.setOnClickListener { dialog.dismiss() }
        sb.btnAdd.setOnClickListener {
            val amt = sb.etAmount.text.toString().toDoubleOrNull()
            if (amt == null || amt <= 0) { Snackbar.make(binding.root, "Enter amount", Snackbar.LENGTH_SHORT).show(); return@setOnClickListener }
            manual.add(SettleRequest.Ded(type, amt, sb.etRemarks.text?.toString()?.ifBlank { null }))
            renderTotals(); dialog.dismiss()
        }
        dialog.show()
    }

    // open the pay-amount sheet (partial settle + pending)
    private fun showPaySheet() {
        earnings ?: return
        val net = currentNet()   // reflects ticked OT/advance + manual

        val sb = com.blivtech.emptrack.databinding.SheetPayAmountBinding.inflate(layoutInflater)
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        dialog.setContentView(sb.root)
        sb.tvNet.text = "₹${trim(net)}"
        // ✅ show the split so the user sees what "half" is half of
        val prev = previousPending()
        sb.tvSub.text = if (prev > 0)
            "$empName · This period ₹${trim(periodNet())} + Previous pending ₹${trim(prev)}"
        else
            "$empName · Net ₹${trim(net)}"
        sb.etSettle.setText(trim(net))

        fun recompute() {
            val settle = sb.etSettle.text.toString().replace(",", "").toDoubleOrNull() ?: 0.0
            val pend = (net - settle).coerceAtLeast(0.0)
            sb.tvPending.text = "₹${trim(pend)}"
            sb.btnPay.text = "Pay ₹${trim(settle)} ✓"
        }
        sb.etSettle.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s2: android.text.Editable?) = recompute()
            override fun beforeTextChanged(s2: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s2: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        sb.qHalf.setOnClickListener { sb.etSettle.setText(trim(net / 2)); recompute() }
        sb.qFull.setOnClickListener { sb.etSettle.setText(trim(net)); recompute() }

        var mode = "CASH"
        fun paintMode() { sb.mdCash.isSelected = mode == "CASH"; sb.mdBank.isSelected = mode == "BANK" }
        sb.mdCash.setOnClickListener { mode = "CASH"; paintMode() }
        sb.mdBank.setOnClickListener { mode = "BANK"; paintMode() }
        paintMode()

        sb.ivClose.setOnClickListener { dialog.dismiss() }
        sb.btnCancel.setOnClickListener { dialog.dismiss() }
        sb.btnPay.setOnClickListener {
            val settle = (sb.etSettle.text.toString().replace(",", "").toDoubleOrNull() ?: net).coerceIn(0.0, net)
            payMode = mode
            pay(settle)
            dialog.dismiss()
        }
        recompute()
        dialog.show()
    }

    private fun pay(settleAmount: Double) {
        val e = earnings ?: return

        // fixed earnings/deductions (always applied)
        val fixedPos = e.earnings.filter { it.sign == "+" }.sumOf { it.amount }
        val fixedNegLines = e.earnings.filter { it.sign == "-" }
        val autoDeds = fixedNegLines.map { SettleRequest.Ded(it.key, it.amount, it.label) }.toMutableList()

        // ticked optional items
        val optPos = optSum("+")                       // overtime (added to gross)
        val includedOptional = mutableListOf<SettleRequest.IncludedOptional>()
        e.optionalItems.filter { optChecked[it.key] == true }.forEach { item ->
            val amt = optAmount[item.key] ?: item.amount
            if (amt > 0) {
                includedOptional.add(SettleRequest.IncludedOptional(item.key, amt, item.refIds))
                // advance (sign "-") also becomes a deduction line so totals reconcile server-side
                if (item.sign == "-") autoDeds.add(SettleRequest.Ded(item.key, amt, item.label))
            }
        }

        // gross / net = THIS PERIOD only (server adds previous pending itself from the ledger)
        val gross = fixedPos - previousPending() + optPos
        val totalDed = autoDeds.sumOf { it.amount } + manual.sumOf { it.amount }
        val net = gross - totalDed

        val req = SettleRequest(
            companyCode = companyCode, btCode = btCode, empCode = empCode,
            calculationType = e.calculationType, salaryType = e.salaryType, paidType = paidType,
            periodFrom = fromDate, periodTo = toDate,
            grossEarnings = gross,
            autoDeductions = autoDeds, manualDeductions = manual.toList(),
            totalDeductions = totalDed, netPay = net, settleAmount = settleAmount,
            settleDays = e.settleDays,
            includedOptional = includedOptional,   // server consumes these OT/advance refs
            paidBy = btCode, payMode = payMode
        )
        vm.pay(req)
    }

    companion object { private const val PENDING_KEY = "PENDING" }   // matches server line key

    private fun paidName(t: Int) = when (t) { 1 -> "Daily"; 2 -> "Weekly"; else -> "Monthly" }
    private fun trim(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else String.format("%.2f", d)

    private fun isPeriodEnded(): Boolean {

        return try {
            val apiFmt =
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
                    isLenient = false
                }

            val endDate = apiFmt.parse(toDate)
                ?: return false

            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val end = Calendar.getInstance().apply {
                time = endDate

                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // toDate must be the correct period-ending date
            val validEndDate = when (paidType) {

                // Monthly → last day of month
                3 -> {
                    end.get(Calendar.DAY_OF_MONTH) ==
                            end.getActualMaximum(Calendar.DAY_OF_MONTH)
                }

                // Weekly → Sunday
                2 -> {
                    end.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                }

                else -> false
            }

            if (!validEndDate) {
                return false
            }

            // Enable on the ending date itself and after
            !today.before(end)

        } catch (e: Exception) {
            false
        }
    }
}