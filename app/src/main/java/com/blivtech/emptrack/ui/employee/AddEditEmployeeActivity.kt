package com.blivtech.emptrack.ui.employee

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.data.local.entity.DepartmentEntity
import com.blivtech.emptrack.data.local.entity.DesignationEntity
import com.blivtech.emptrack.data.model.EmployeeRequest
import com.blivtech.emptrack.databinding.ActivityAddEditEmployeeBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.employee.bottomsheet.DepartmentBottomSheet
import com.blivtech.emptrack.ui.employee.bottomsheet.DesignationBottomSheet
import com.blivtech.emptrack.ui.employee.bottomsheet.GenderBottomSheet
import com.blivtech.emptrack.ui.employee.bottomsheet.SalaryBottomSheet
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class AddEditEmployeeActivity : BaseActivity() {

    private lateinit var binding: ActivityAddEditEmployeeBinding
    private val viewModel: AddEditEmployeeViewModel by viewModels()

    private var btCode = ""
    private var companyCode = ""
    private var companyName = ""
    private val editEmployeeCode by lazy { intent.getStringExtra("employeeCode") ?: "" }
    private val isEditMode get() = editEmployeeCode != ""

    @Inject
    lateinit var preferenceManager: PreferenceManager

    private var selectedDepartment: DepartmentEntity? = null
    private var selectedDesignation: DesignationEntity? = null
    private var selectedGender: Int? = null

    private var selectedSalaryAmount: Double? = null
    private var selectedDob: String? = null
    private var selectedJoiningDate: String? = null

    private var selectedCalcType: Int = 1      // 1 Attendance / 2 Work
    private var selectedSalaryType: Int = 1     // 1 Daily / 2 Fixed
    private var selectedPaidType: Int = 1       // 1 Daily / 2 Weekly / 3 Monthly

    // ─────────────────────────────────────────
    // Cached lists
    // ─────────────────────────────────────────
    private var departments = listOf<DepartmentEntity>()
    private var designations = listOf<DesignationEntity>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditEmployeeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            companyName = preferenceManager.selectedCompanyName.first()

            binding.tvCompanyName.text = companyName

            observeViewModel()

            if (isEditMode) prefillData()
        }
    }

    private fun setupUI() {
        binding.tvHeaderTitle.text = if (isEditMode) "Edit employee" else "Add employee"
    }

    private fun setupClickListeners() {
        binding.actvGender.setOnClickListener { showGenderBottomSheet() }
        binding.tilGender.setEndIconOnClickListener { showGenderBottomSheet() }

        binding.actvDepartment.setOnClickListener { showDepartmentBottomSheet() }
        binding.tilDepartment.setEndIconOnClickListener { showDepartmentBottomSheet() }

        binding.ivBack.setOnClickListener { finish() }

        binding.actvDesignation.setOnClickListener { showDesignationBottomSheet() }
        binding.tilDesignation.setEndIconOnClickListener { showDesignationBottomSheet() }

        binding.etSalary.setOnClickListener {
            SalaryBottomSheet(
                selectedCalcType = selectedCalcType,
                selectedType = selectedSalaryType,
                selectedAmount = selectedSalaryAmount,
                selectedPaidType = selectedPaidType,
                onConfirmed = { calcType, calcName, salaryType, salaryName, amount, paidType, paidName ->
                    selectedCalcType = calcType
                    selectedSalaryType = salaryType
                    selectedPaidType = paidType
                    // ✅ Work = piece-rate → no fixed salary amount
                    selectedSalaryAmount = if (calcType == 2) null else amount
                    renderSalaryField(calcName, salaryName, paidName)
                }
            ).show(supportFragmentManager, "SalarySheet")
        }

        // ✅ Date of birth picker
        binding.etDob.setOnClickListener {
            showDatePicker { date ->
                selectedDob = date
                setFieldSelected(binding.tilDob, binding.etDob, formatDateDisplay(date))
            }
        }

        // ✅ Joining date picker
        binding.etJoiningDate.setOnClickListener {
            showDatePicker { date ->
                selectedJoiningDate = date
                setFieldSelected(binding.tilJoining, binding.etJoiningDate, formatDateDisplay(date))
            }
        }

        // ✅ Save button
        binding.btnSaveEmployee.setOnClickListener {
            if (validateInputs()) saveEmployee()
        }
    }

    // ─────────────────────────────────────────
    // ✅ Salary field renderer — Work hides the amount
    // ─────────────────────────────────────────
    private fun renderSalaryField(calcName: String, salaryName: String, paidName: String) {
        val text = if (selectedCalcType == 2) {
            // Work → piece-rate, no amount shown
            "$calcName · Piece-rate · Paid $paidName"
        } else {
            val fmt = NumberFormat.getNumberInstance(Locale("en", "IN"))
            val amt = selectedSalaryAmount ?: 0.0
            "$calcName · $salaryName · ₹ ${fmt.format(amt)} · Paid $paidName"
        }
        setFieldSelected(binding.tilSalary, binding.etSalary, text)
    }

    private fun showDepartmentBottomSheet() {
        DepartmentBottomSheet(
            departments = departments,
            selectedId = selectedDepartment?.id,
            onSelected = { dept ->
                selectedDepartment = dept
                setFieldSelected(binding.tilDepartment, binding.actvDepartment, dept.name)
            },
            onAddNew = { name, desc -> viewModel.createDepartment(btCode, name, desc) }
        ).show(supportFragmentManager, "DeptSheet")
    }

    private fun showDesignationBottomSheet() {
        DesignationBottomSheet(
            designations = designations,
            selectedId = selectedDesignation?.id,
            onSelected = { desg ->
                selectedDesignation = desg
                setFieldSelected(binding.tilDesignation, binding.actvDesignation, desg.name)
            },
            onAddNew = { name, desc -> viewModel.createDesignation(btCode, name, desc) }
        ).show(supportFragmentManager, "DesgSheet")
    }

    private fun showGenderBottomSheet() {
        GenderBottomSheet(
            selectedGender = selectedGender,
            onSelected = { gender, name ->
                selectedGender = gender
                setFieldSelected(binding.tilGender, binding.actvGender, name)
            }
        ).show(supportFragmentManager, "GenderSheet")
    }

    private fun observeViewModel() {

        // ✅ Load departments from Room
        viewModel.getDepartments(btCode).observe(this) { depts ->
            departments = depts
            if (isEditMode && selectedDepartment == null) {
                val emp = intent.getParcelableExtra<com.blivtech.emptrack.data.model.parcel.EmployeeParcel>("employee")
                emp?.let {
                    selectedDepartment = departments.firstOrNull { dept -> dept.deptCode == it.deptCode }
                    selectedDepartment?.let { dept ->
                        setFieldSelected(binding.tilDepartment, binding.actvDepartment, dept.name)
                    }
                }
            }
        }

        // ✅ Load designations from Room
        viewModel.getDesignations(btCode).observe(this) { desgs ->
            designations = desgs
            if (isEditMode && selectedDesignation == null) {
                val emp = intent.getParcelableExtra<com.blivtech.emptrack.data.model.parcel.EmployeeParcel>("employee")
                emp?.let {
                    selectedDesignation = designations.firstOrNull { desg -> desg.desgCode == it.desgCode }
                    selectedDesignation?.let { desg ->
                        setFieldSelected(binding.tilDesignation, binding.actvDesignation, desg.name)
                    }
                }
            }
        }

        // ✅ Save state
        viewModel.saveState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSaveEmployee.isEnabled = false
                    binding.btnSaveEmployee.text = "Saving..."
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSaveEmployee.isEnabled = true
                    binding.btnSaveEmployee.text = if (isEditMode) "Update employee" else "Save employee"
                    Snackbar.make(binding.root, "Employee saved! 🎉", Snackbar.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSaveEmployee.isEnabled = true
                    binding.btnSaveEmployee.text = if (isEditMode) "Update employee" else "Save employee"
                    Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        // ✅ New department created → refresh list
        viewModel.deptCreated.observe(this) { dept ->
            dept?.let {
                departments = departments + it
                selectedDepartment = it
                setFieldSelected(binding.tilDepartment, binding.actvDepartment, it.name)
                Snackbar.make(binding.root, "${it.name} added!", Snackbar.LENGTH_SHORT).show()
            }
        }

        // ✅ New designation created → refresh list
        viewModel.desgCreated.observe(this) { desg ->
            desg?.let {
                designations = designations + it
                selectedDesignation = it
                setFieldSelected(binding.tilDesignation, binding.actvDesignation, it.name)
                Snackbar.make(binding.root, "${it.name} added!", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    // ─────────────────────────────────────────
    // ✅ Prefill (EDIT) — restores calcType + salaryType + paidType + amount
    // ─────────────────────────────────────────
    private fun prefillData() {
        val emp = intent.getParcelableExtra<com.blivtech.emptrack.data.model.parcel.EmployeeParcel>("employee")
        emp?.let { e ->
            binding.etFullName.setText(e.name)
            binding.etPhone.setText(e.phone)
            binding.etEmail.setText(e.email)

            e.gender?.let { g ->
                selectedGender = g
                setFieldSelected(
                    binding.tilGender, binding.actvGender,
                    when (g) { 1 -> "Male"; 2 -> "Female"; else -> "Other" }
                )
            }
            e.dob?.let { d ->
                selectedDob = d
                setFieldSelected(binding.tilDob, binding.etDob, formatDateDisplay(d))
            }
            e.joiningDate?.let { j ->
                selectedJoiningDate = j
                setFieldSelected(binding.tilJoining, binding.etJoiningDate, formatDateDisplay(j))
            }

            // ✅ Full salary config restore
            selectedCalcType   = e.calculationType ?: 1      // 1 Attendance / 2 Work
            selectedSalaryType = e.salaryType ?: 1           // 1 Daily / 2 Fixed
            selectedPaidType   = e.paidType ?: 1             // 1 Daily / 2 Weekly / 3 Monthly
            // Work = piece-rate → ignore any stored amount
            selectedSalaryAmount = if (selectedCalcType == 2) null else e.salaryAmount

            val calcName = if (selectedCalcType == 2) "Work" else "Attendance"
            val typeName = if (selectedSalaryType == 2) "Fixed" else "Daily"
            val paidName = when (selectedPaidType) { 1 -> "Daily"; 2 -> "Weekly"; else -> "Monthly" }

            // only render the salary field if there's something to show
            if (selectedCalcType == 2 || selectedSalaryAmount != null) {
                renderSalaryField(calcName, typeName, paidName)
            }
        }
    }

    private fun setFieldSelected(
        layout: View,
        valueView: android.widget.TextView,
        value: String
    ) {
        valueView.text = value
    }

    // ✅ Date picker dialog
    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val date = String.format("%04d-%02d-%02d", year, month + 1, day)
                onDateSelected(date)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // ✅ Format date for display: 2023-01-15 → 15 Jan 2023
    private fun formatDateDisplay(date: String): String {
        return try {
            val input = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val output = java.text.SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            output.format(input.parse(date) ?: return date)
        } catch (e: Exception) { date }
    }

    // ─────────────────────────────────────────
    // Validation
    // ─────────────────────────────────────────
    private fun validateInputs(): Boolean {
        var isValid = true

        val name = binding.etFullName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val joiningDate = binding.etJoiningDate.text.toString().trim()

        if (name.isEmpty()) {
            Snackbar.make(binding.root, "Name is required", Snackbar.LENGTH_SHORT).show()
            isValid = false
        }
        if (joiningDate.isEmpty() ) {
            Snackbar.make(binding.root, "JoiningDate is required", Snackbar.LENGTH_SHORT).show()
            isValid = false
        }

        if (phone.isEmpty()) {
            Snackbar.make(binding.root, "Phone is required", Snackbar.LENGTH_SHORT).show()
            isValid = false
        } else if (phone.length < 10) {
            Snackbar.make(binding.root, "Enter valid phone number", Snackbar.LENGTH_SHORT).show()
            isValid = false
        }

        if (selectedDepartment == null) {
            Snackbar.make(binding.root, "Please select a department", Snackbar.LENGTH_SHORT).show()
            isValid = false
        }

        if (selectedDesignation == null) {
            Snackbar.make(binding.root, "Please select a designation", Snackbar.LENGTH_SHORT).show()
            isValid = false
        }

        // ✅ Attendance-based needs an amount; Work does not
        if (selectedCalcType != 2 && (selectedSalaryAmount == null || selectedSalaryAmount == 0.0)) {
            Snackbar.make(binding.root, "Please set salary details", Snackbar.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    // ─────────────────────────────────────────
    // Save Employee
    // ─────────────────────────────────────────
    private fun saveEmployee() {
        val empCode = if (isEditMode) editEmployeeCode else ""

        val request = EmployeeRequest(
            btCode = btCode,
            empCode = empCode,
            companyCode = companyCode,
            deptCode = selectedDepartment?.deptCode ?: "",
            desgCode = selectedDesignation?.desgCode ?: "",
            name = binding.etFullName.text.toString().trim(),
            email = binding.etEmail.text.toString().trim().ifEmpty { null },
            phone = binding.etPhone.text.toString().trim(),
            gender = selectedGender,
            dob = selectedDob,
            joiningDate = selectedJoiningDate,
            salaryType = selectedSalaryType,
            calculationType = selectedCalcType,
            paidType = selectedPaidType,
            // ✅ Work → no fixed amount stored
            salaryAmount = if (selectedCalcType == 2) null else selectedSalaryAmount,
            status = 1
        )

        Log.d("CHECK", "calcType=$selectedCalcType salaryType=$selectedSalaryType paidType=$selectedPaidType amount=${request.salaryAmount}")

        if (isEditMode) viewModel.updateEmployee(editEmployeeCode, request)
        else viewModel.createEmployee(request)
    }
}