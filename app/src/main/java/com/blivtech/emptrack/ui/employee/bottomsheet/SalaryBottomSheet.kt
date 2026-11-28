package com.blivtech.emptrack.ui.employee.bottomsheet

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.blivtech.emptrack.R
import com.blivtech.emptrack.databinding.BottomsheetSalaryBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.text.NumberFormat
import java.util.Locale

/**
 * calcType   : 1 = ATTENDANCE, 2 = WORK
 * salaryType : 1 = DAILY, 2 = FIXED
 * paidType   : 1 = DAILY, 2 = WEEKLY, 3 = MONTHLY
 *
 * WORK → salaryType forced to DAILY, Salary Type section + Amount section are GONE,
 *        amount is not required (returned as 0.0).
 */
class SalaryBottomSheet(
    private val selectedCalcType: Int? = null,
    private val selectedType: Int? = null,       // salaryType Daily/Fixed
    private val selectedAmount: Double? = null,
    private val selectedPaidType: Int? = null,
    private val onConfirmed: (
        calcType: Int, calcTypeName: String,
        salaryType: Int, salaryTypeName: String,
        amount: Double,
        paidType: Int, paidTypeName: String
    ) -> Unit
) : BottomSheetDialogFragment() {

    private lateinit var binding: BottomsheetSalaryBinding

    private var calcType = selectedCalcType ?: 1     // default Attendance
    private var salaryType = selectedType ?: 1       // default Daily
    private var paidType = selectedPaidType ?: 1     // default Daily

    private val isWork get() = calcType == 2

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = BottomsheetSalaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        selectedAmount?.takeIf { it > 0 }?.let { binding.etAmount.setText(it.toString()) }
        applyCalc(calcType)      // forces Daily + hides sections if Work
        applyType(salaryType)
        applyPaid(paidType)
        updateSuffix()
        updateSummary()
        setupListeners()
    }

    private fun setupListeners() {
        binding.ivClose.setOnClickListener { dismiss() }

        // Salary calculation
        binding.layoutCalcAttendance.setOnClickListener { calcType = 1; applyCalc(1); updateSummary() }
        binding.layoutCalcWork.setOnClickListener       { calcType = 2; applyCalc(2); updateSummary() }

        // Salary type (section is hidden for Work, so no guard needed)
        binding.layoutTypeDaily.setOnClickListener { salaryType = 1; applyType(1); updateSuffix(); updateSummary() }
        binding.layoutTypeFixed.setOnClickListener { salaryType = 2; applyType(2); updateSuffix(); updateSummary() }

        // Paid type
        binding.layoutPaidDaily.setOnClickListener   { paidType = 1; applyPaid(1); updateSummary() }
        binding.layoutPaidWeekly.setOnClickListener  { paidType = 2; applyPaid(2); updateSummary() }
        binding.layoutPaidMonthly.setOnClickListener { paidType = 3; applyPaid(3); updateSummary() }

        binding.etAmount.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { updateSummary() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        binding.btnConfirmSalary.setOnClickListener {
            val amount: Double
            if (isWork) {
                amount = 0.0                       // ✅ Work → amount not needed
            } else {
                val entered = binding.etAmount.text.toString().toDoubleOrNull()
                if (entered == null || entered <= 0) {
                    binding.tilAmount.error = "Enter a valid amount"
                    return@setOnClickListener
                }
                amount = entered
            }
            binding.tilAmount.error = null
            onConfirmed(
                calcType, calcName(calcType),
                salaryType, typeName(salaryType),
                amount,
                paidType, paidName(paidType)
            )
            dismiss()
        }
    }

    // ---- selection painters ----
    private fun sel(box: View, title: TextView, sub: TextView, on: Boolean) {
        box.setBackgroundResource(if (on) R.drawable.bg_salary_type_selected else R.drawable.bg_salary_type)
        title.setTextColor(if (on) 0xFF0C447C.toInt() else 0xFF212121.toInt())
        sub.setTextColor(if (on) 0xFF185FA5.toInt() else 0xFF757575.toInt())
    }

    private fun applyCalc(type: Int) {
        sel(binding.layoutCalcAttendance, binding.tvCalcAttT, binding.tvCalcAttS, type == 1)
        sel(binding.layoutCalcWork, binding.tvCalcWorkT, binding.tvCalcWorkS, type == 2)

        val work = type == 2
        if (work) {
            // ✅ Work → Daily by default
            salaryType = 1
            applyType(1)
            updateSuffix()
            binding.tilAmount.error = null
        }
        // ✅ Work → hide Salary Type and Amount sections
        val vis = if (work) View.GONE else View.VISIBLE
        binding.layoutSalaryTypeSection.visibility = vis
        binding.layoutAmountSection.visibility = vis
    }

    private fun applyType(type: Int) {
        sel(binding.layoutTypeDaily, binding.tvTypeDailyT, binding.tvTypeDailyS, type == 1)
        sel(binding.layoutTypeFixed, binding.tvTypeFixedT, binding.tvTypeFixedS, type == 2)
    }

    private fun applyPaid(type: Int) {
        sel(binding.layoutPaidDaily, binding.tvPaidDaily, binding.tvPaidDailySub, type == 1)
        sel(binding.layoutPaidWeekly, binding.tvPaidWeekly, binding.tvPaidWeeklySub, type == 2)
        sel(binding.layoutPaidMonthly, binding.tvPaidMonthly, binding.tvPaidMonthlySub, type == 3)
    }

    private fun updateSuffix() {
        binding.tilAmount.suffixText = if (salaryType == 2) "/ fixed" else "/ day"
    }

    private fun updateSummary() {
        binding.tvSumCalc.text = calcName(calcType)
        binding.tvSumType.text = typeName(salaryType)
        binding.tvSumPaid.text = paidName(paidType)
        binding.tvSumAmount.text = if (isWork) {
            "As per work"
        } else {
            val amount = binding.etAmount.text.toString().toDoubleOrNull() ?: 0.0
            val fmt = NumberFormat.getNumberInstance(Locale("en", "IN"))
            "₹ ${fmt.format(amount)}"
        }
    }

    private fun calcName(t: Int) = if (t == 2) "Work" else "Attendance"
    private fun typeName(t: Int) = if (t == 2) "Fixed" else "Daily"
    private fun paidName(t: Int) = when (t) { 2 -> "Weekly"; 3 -> "Monthly"; else -> "Daily" }
}