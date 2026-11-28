package com.blivtech.emptrack.ui.employee

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.EmployeeEntity
import com.blivtech.emptrack.databinding.ActivityEmployeeDetailBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.empmods.EmpAdvanceActivity
import com.blivtech.emptrack.ui.empmods.EmpAttendanceActivity
import com.blivtech.emptrack.ui.empmods.EmpBonusActivity
import com.blivtech.emptrack.ui.empmods.EmpOvertimeActivity
import com.blivtech.emptrack.ui.empmods.EmpWorkActivity
import com.blivtech.emptrack.ui.salary.EmpSalaryActivity
import com.blivtech.emptrack.utils.EntityExtensions.toParcel
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class EmployeeDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityEmployeeDetailBinding
    private val viewModel: EmployeeListViewModel by viewModels()

    @Inject lateinit var preferenceManager: PreferenceManager

    private var companyCode  = ""
    private var companyName = ""
    private var btCode = ""

    private val empCode by lazy { intent.getStringExtra("empCode") ?: "" }
    private var employee: EmployeeEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmployeeDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            companyCode = preferenceManager.selectedCompanyCode.first()
            companyName = preferenceManager.selectedCompanyName.first()
            viewModel.loadEmployeeById(empCode, companyCode)
        }

        setupClickListeners()
        setupModuleTiles()
        observeViewModel()
    }

    private fun observeViewModel() {
        viewModel.employee.observe(this) { emp -> emp?.let { employee = it; bindData(it) } }
        viewModel.deleteState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {}
                is Resource.Success -> { Snackbar.make(binding.root, "Employee In Activate!", Snackbar.LENGTH_SHORT).show(); finish() }
                is Resource.Error -> Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun bindData(emp: EmployeeEntity) {
        val initials = emp.name.split(" ").take(2).joinToString("") { it.first().uppercase() }
        binding.tvAvatar.text = initials
        binding.tvEmpName.text = emp.name
        binding.tvEmpRole.text = companyName
        binding.tvEmpCode.text = emp.empCode
        binding.tvStatus.text = if (emp.status == 1) "Active" else "Inactive"

        // ✅ Status badge
        binding.tvStatus.setTextColor(
            ContextCompat.getColor(
                binding.root.context,
                if (emp.status == 1) R.color.green_stroke else R.color.red_dark
            )
        )
        binding.tvStatus.setBackgroundResource(
            if (emp.status == 1)
                R.drawable.bg_badge_green_light
            else
                R.drawable.bg_badge_red_light
        )
        if(emp.status==1){
            binding.btnEdit.visibility= View.VISIBLE
            binding.btnDelete.visibility= View.GONE
        }else{
            binding.btnEdit.visibility= View.GONE
            binding.btnDelete.visibility= View.GONE
        }

        binding.tvPhone.text = emp.phone ?: "Not set"
        binding.tvEmail.text = emp.email ?: "Not set"

        binding.tvGender.text = when (emp.gender) { 1 -> "Male"; 2 -> "Female"; 3 -> "Other"; else -> "Not set" }
        binding.tvDob.text = emp.dob ?: "Not set"
        binding.tvJoiningDate.text = emp.joiningDate ?: "Not set"


        binding.tvSalaryType.text = when (emp.salaryType) { 1 -> "Daily"; 2 -> "Weekly"; 3 -> "Monthly"; else -> "Not set" }
        binding.tvSalaryAmount.text = emp.salaryAmount?.let { "₹ ${String.format("%.2f", it)}" } ?: "Not set"



        // Calculation type: 1 Attendance / 2 Work
        binding.tvCalculation.text = when (emp.calculationType) {
            1 -> "Attendance"
            2 -> "Work"
            else -> "Not set"
        }

        binding.tileWork.visibility =
            if (emp.calculationType == 2) View.VISIBLE else View.GONE

        binding.tvSalaryType.text = when {
            emp.calculationType == 2 -> "Piece-rate"
            emp.salaryType == 1 -> "Daily"
            emp.salaryType == 2 -> "Fixed"
            else -> "Not set"
        }

// Paid type: 1 Daily / 2 Weekly / 3 Monthly
        binding.tvPaidType.text = when (emp.paidType) {
            1 -> "Daily"
            2 -> "Weekly"
            3 -> "Monthly"
            else -> "Not set"
        }

// Amount: Work = piece-rate (no fixed amount) → show a label, not ₹0
        binding.tvSalaryAmount.text = if (emp.calculationType == 2) {
            "Piece-rate (from work entries)"
        } else {
            emp.salaryAmount?.let { "₹ ${String.format("%.2f", it)}" } ?: "Not set"
        }


        viewModel.getDepartments(btCode).observe(this) { depts ->
            binding.tvDepartment.text = depts.firstOrNull { it.deptCode == emp.deptCode }?.name?:"New"
        }
        viewModel.getDesignations(btCode).observe(this) { designation ->
            binding.tvDesignation.text =  designation.firstOrNull { it.desgCode == emp.desgCode }?.name?:"New"

        }}

    private fun setupModuleTiles() {
        binding.tileAttendance.setOnClickListener { openModule("ATTENDANCE") }
        binding.tileWork.setOnClickListener       { openModule("WORK") }
        binding.tileSalary.setOnClickListener     { openModule("SALARY") }
        binding.tileAdvance.setOnClickListener    { openModule("ADVANCE") }
        binding.tileOvertime.setOnClickListener   { openModule("OVERTIME") }
        binding.tileBonus.setOnClickListener      { openModule("BONUS") }
    }

    private fun openModule(module: String) {
        val emp = employee
        // TODO: replace each target with your real module Activity. Extras carry the employee.
        val intent = when (module) {
             "ATTENDANCE" -> Intent(this, EmpAttendanceActivity::class.java)
             "WORK"       -> Intent(this, EmpWorkActivity::class.java)
             "SALARY"     -> Intent(this, EmpSalaryActivity::class.java)
             "ADVANCE"    -> Intent(this, EmpAdvanceActivity::class.java)
             "OVERTIME"   -> Intent(this, EmpOvertimeActivity::class.java)
             "BONUS"      -> Intent(this, EmpBonusActivity::class.java)
            else -> { Snackbar.make(binding.root, "$module — screen not wired yet", Snackbar.LENGTH_SHORT).show(); null }
        }
        intent?.apply {
            putExtra("empCode", empCode)
            putExtra("empName", emp?.name)
            putExtra("companyCode", companyCode)
            putExtra("btCode", btCode)
            startActivity(this)
        }
    }

    private fun setupClickListeners() {
        binding.ivBack.setOnClickListener { finish() }

        binding.layoutCall.setOnClickListener {
            employee?.phone?.let { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) }
                ?: Snackbar.make(binding.root, "No phone number!", Snackbar.LENGTH_SHORT).show()
        }
        binding.layoutMessage.setOnClickListener {
            employee?.phone?.let { startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$it"))) }
        }
        binding.layoutWhatsapp.setOnClickListener {
            employee?.phone?.let { phone ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW).apply {
                        data = Uri.parse("https://wa.me/$phone"); setPackage("com.whatsapp")
                    })
                } catch (e: Exception) {
                    Snackbar.make(binding.root, "WhatsApp not installed", Snackbar.LENGTH_SHORT).show()
                }
            }
        }
        binding.btnEdit.setOnClickListener {
            employee?.let { emp ->
                startActivity(Intent(this, AddEditEmployeeActivity::class.java).apply {
                    putExtra("btCode", btCode)
                    putExtra("employeeCode", emp.empCode)
                    putExtra("employee", emp.toParcel())
                })
            }
        }
        binding.btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("In Active employee")
                .setMessage("Are you sure you want to In Active ${employee?.name}?")
                .setPositiveButton("In Active") { _, _ -> viewModel.deleteEmployee(empCode, companyCode) }
                .setNegativeButton("Cancel", null).show()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadEmployeeById(empCode, companyCode)
    }
}