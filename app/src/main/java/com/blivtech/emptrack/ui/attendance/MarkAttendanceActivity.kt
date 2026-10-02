package com.blivtech.emptrack.ui.attendance

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.EmployeeEntity
import com.blivtech.emptrack.databinding.ActivityMarkAttendanceBinding
import com.blivtech.emptrack.databinding.DialogConfirmAttendanceBinding
import com.blivtech.emptrack.databinding.DialogDeviationBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.attendance.adapter.AttendanceEmployeeAdapter
import com.blivtech.emptrack.ui.attendance.adapter.ConfirmAttendanceAdapter
import com.blivtech.emptrack.ui.attendance.adapter.DeviationAdapter
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.blivtech.emptrack.utils.ShimmerHelper
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MarkAttendanceActivity : BaseActivity() {

    private lateinit var binding: ActivityMarkAttendanceBinding
    private val viewModel: MarkAttendanceViewModel by viewModels()
    private lateinit var adapter: AttendanceEmployeeAdapter

    @Inject
    lateinit var preferenceManager: PreferenceManager

    // ✅ Intent extras
    private val btCode by lazy { intent.getStringExtra("btCode") ?: "" }
    private val companyCode by lazy { intent.getStringExtra("companyCode") ?: "" }
    private val companyName by lazy { intent.getStringExtra("companyName") ?: "" }
    private val shiftCode by lazy { intent.getStringExtra("shiftCode") ?: "" }
    private val shiftName by lazy { intent.getStringExtra("shiftName") ?: "" }
    private val shiftStartTime by lazy { intent.getStringExtra("shiftStartTime") ?: "" }
    private val shiftEndTime by lazy { intent.getStringExtra("shiftEndTime") ?: "" }
    private val date by lazy { intent.getStringExtra("date") ?: "" }
    private val mode by lazy { intent.getStringExtra("mode") ?: "NEW" }
    private val attendanceId by lazy { intent.getStringExtra("attendanceId") }

    // ✅ Tab constants
    companion object {
        const val TAB_UNSELECTED = 0
        const val TAB_ALL        = 1
        const val TAB_WORKING    = 2
        const val TAB_WEEKOFF    = 3
        const val TAB_LEAVE      = 4
        const val TAB_HOLIDAY    = 5
    }

    private val isEdit get() = mode == "EDIT"

    private var currentTab   = TAB_UNSELECTED
    private var allEmployees = listOf<EmployeeEntity>()
    private var searchQuery  = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMarkAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupRecyclerView()
        setupTabs()
        setupSearch()
        observeData()

        viewModel.loadEmployees(companyCode, shiftCode)

        if (isEdit && attendanceId != null) {
            viewModel.loadExistingAttendance(attendanceId!!)
        } else {
            // prefill availability (NEW only)
            viewModel.loadYesterdayAttendance(btCode, companyCode, shiftCode)
        }
    }

    // ✅ EDIT mode → employees that already have marked attendance OR were added via deviation
    //    (a freshly-added deviation employee isn't marked yet, but must still be shown so it can be marked).
    //    NEW mode → full roster.
    private fun visibleEmployees(): List<EmployeeEntity> =
        if (isEdit) allEmployees.filter {
            viewModel.statusMap.containsKey(it.empCode) ||
                    viewModel.deviationEmpCodes.contains(it.empCode)
        }
        else allEmployees

    // whether any visible employee is still unmarked
    private fun hasPending(): Boolean =
        visibleEmployees().any { !viewModel.statusMap.containsKey(it.empCode) }

    // ─────────────────────────────────────
    // ✅ Setup UI
    // ─────────────────────────────────────
    private fun setupUI() {
        currentTab = if (isEdit) TAB_ALL else TAB_UNSELECTED   // edit: show all marked by default
        binding.ivBack.setOnClickListener { finish() }
        binding.tvShiftBanner.text = "$shiftName · $companyName"
        binding.tvShiftTime.text   = "${shiftStartTime.take(5)} – ${shiftEndTime.take(5)} · $date"
        binding.tvProgress.text    = "0/0"
        binding.btnSubmit.text     = if (isEdit) "Update attendance →" else "Submit attendance →"

        // ✅ Deviation is always available (NEW + EDIT) — you can add a new employee even while editing.
        binding.btnDeviation.visibility = View.VISIBLE
        binding.btnDeviation.setOnClickListener { showDeviationSheet() }

        // Prefill only makes sense in NEW mode.
        binding.btnPrefill.visibility = View.GONE
        binding.btnPrefill.setOnClickListener {
            viewModel.prefillFromYesterday()
            filterAndRefresh(); updateBottomBar()
            binding.layoutPrefillBanner.visibility = View.VISIBLE
            binding.btnPrefill.visibility = View.GONE
            Snackbar.make(binding.root, "Pre-filled from yesterday's attendance!", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun setupRecyclerView() {
        adapter = AttendanceEmployeeAdapter { empCode, status, workType ->
            viewModel.updateStatus(empCode, status, workType)
            updateBottomBar(); filterAndRefresh()
        }
        binding.rvEmployees.layoutManager = LinearLayoutManager(this)
        binding.rvEmployees.adapter       = adapter
    }

    private fun setupTabs() {
        listOf(binding.tabUnselected, binding.tabAll, binding.tabWorking,
            binding.tabWeekoff, binding.tabLeave, binding.tabHoliday)
            .forEachIndexed { index, tab -> tab.setOnClickListener { currentTab = index; updateTabUI(); filterAndRefresh() } }
        updateTabUI()
    }

    private fun updateTabUI() {
        listOf(binding.tabUnselected, binding.tabAll, binding.tabWorking,
            binding.tabWeekoff, binding.tabLeave, binding.tabHoliday)
            .forEachIndexed { index, tab ->
                if (index == currentTab) {
                    tab.setBackgroundResource(R.drawable.bg_tab_active); tab.setTextColor(getColor(R.color.blue_dark))
                } else {
                    tab.setBackgroundResource(R.drawable.bg_tab_inactive); tab.setTextColor(getColor(android.R.color.darker_gray))
                }
            }
        // Pending tab: always in NEW; in EDIT only when a (deviation-added) employee is still unmarked.
        binding.tabUnselected.visibility = if (isEdit && !hasPending()) View.GONE else View.VISIBLE
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim()?.lowercase() ?: ""
                binding.ivClearSearch.visibility = if (searchQuery.isNotEmpty()) View.VISIBLE else View.GONE
                filterAndRefresh()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        binding.ivClearSearch.setOnClickListener {
            binding.etSearch.setText(""); searchQuery = ""
            binding.ivClearSearch.visibility = View.GONE; filterAndRefresh()
        }
    }

    private fun observeData() {
        viewModel.employees.observe(this) { employees ->
            allEmployees = employees
            filterAndRefresh(); updateBottomBar()
            updateTabUI()      // pending-tab visibility may change after a deviation add
            toggleEmpty()
        }

        viewModel.yesterdayAttendance.observe(this) { resource ->
            binding.btnPrefill.visibility =
                if (!isEdit && resource is Resource.Success && resource.data.isMarked) View.VISIBLE else View.GONE
        }

        viewModel.existingAttendance.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> ShimmerHelper.show(binding.shimmerLayout, binding.layoutMain)
                is Resource.Success -> {
                    ShimmerHelper.hide(binding.shimmerLayout, binding.layoutMain)
                    val att = resource.data
                    if (att.isMarked && att.employees != null) {
                        att.employees.forEach { detail ->
                            viewModel.updateStatus(
                                empCode = detail.empCode, dayPlanStatus = detail.dayPlanStatus,
                                workType = detail.workType, remarks = detail.remarks ?: ""
                            )
                        }
                        filterAndRefresh(); updateBottomBar(); updateTabUI(); toggleEmpty()
                    }
                }
                is Resource.Error -> {
                    ShimmerHelper.hide(binding.shimmerLayout, binding.layoutMain)
                    Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.submitState.observe(this) { resource ->
            resource ?: return@observe
            when (resource) {
                is Resource.Loading -> { binding.btnSubmit.isEnabled = false; binding.btnSubmit.text = "Submitting..." }
                is Resource.Success -> {
                    Snackbar.make(binding.root, if (isEdit) "Attendance updated! ✅" else "Attendance submitted! ✅", Snackbar.LENGTH_SHORT).show()
                    viewModel.resetSaveState()
                    finish()
                }
                is Resource.Error -> {
                    binding.btnSubmit.isEnabled = true
                    binding.btnSubmit.text = if (isEdit) "Update attendance →" else "Submit attendance →"
                    Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun toggleEmpty() {
        val empty = visibleEmployees().isEmpty()
        binding.layoutEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        binding.rvEmployees.visibility = if (empty) View.GONE else View.VISIBLE
    }

    // ─────────────────────────────────────
    // ✅ Filter and refresh (edit → marked + deviation-added)
    // ─────────────────────────────────────
    private fun filterAndRefresh() {
        val base = visibleEmployees()
        var filtered = when (currentTab) {
            TAB_UNSELECTED -> base.filter { !viewModel.statusMap.containsKey(it.empCode) }
            TAB_ALL        -> base
            TAB_WORKING    -> base.filter { viewModel.statusMap[it.empCode]?.dayPlanStatus == 1 }
            TAB_WEEKOFF    -> base.filter { viewModel.statusMap[it.empCode]?.dayPlanStatus == 2 }
            TAB_LEAVE      -> base.filter { viewModel.statusMap[it.empCode]?.dayPlanStatus == 3 }
            TAB_HOLIDAY    -> base.filter { viewModel.statusMap[it.empCode]?.dayPlanStatus == 4 }
            else           -> base
        }

        if (searchQuery.isNotEmpty()) {
            filtered = filtered.filter { emp ->
                emp.name.lowercase().contains(searchQuery) ||
                        emp.empCode.lowercase().contains(searchQuery) ||
                        (emp.phone?.lowercase()?.contains(searchQuery) == true)
            }
        }

        // On "All": unmarked first (so newly-added deviation employees are easy to find), then by name.
        val sorted = if (currentTab == TAB_ALL) {
            filtered.sortedWith(
                compareBy<EmployeeEntity> { viewModel.statusMap.containsKey(it.empCode) } // false (unmarked) first
                    .thenByDescending { viewModel.deviationEmpCodes.contains(it.empCode) } // deviation next
                    .thenBy { it.name }
            )
        } else filtered.sortedBy { it.name }

        adapter.submitList(sorted, viewModel.statusMap)
        updateTabCounts()
    }

    private fun updateTabCounts() {
        val base = visibleEmployees()
        val total      = base.size
        val unselected = total - base.count { viewModel.statusMap.containsKey(it.empCode) }
        binding.tabUnselected.text = "Pending ($unselected)"
        binding.tabAll.text        = "All ($total)"
        binding.tabWorking.text    = "Working (${base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 1 }})"
        binding.tabWeekoff.text    = "Off (${base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 2 }})"
        binding.tabLeave.text      = "Leave (${base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 3 }})"
        binding.tabHoliday.text    = "Holiday (${base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 4 }})"
    }

    private fun updateBottomBar() {
        val base = visibleEmployees()
        val total   = base.size
        val marked  = base.count { viewModel.statusMap.containsKey(it.empCode) }
        val pending = total - marked

        binding.tvProgress.text     = "$marked/$total"
        binding.tvCountWorking.text = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 1 }.toString()
        binding.tvCountWeekoff.text = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 2 }.toString()
        binding.tvCountLeave.text   = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 3 }.toString()
        binding.tvCountHoliday.text = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 4 }.toString()
        binding.tvCountPending.text = pending.toString()

        // ✅ Both NEW and EDIT require every VISIBLE employee to be marked, so a deviation-added
        //    employee is never silently dropped from the submission.
        val ready = total > 0 && pending == 0
        if (ready) {
            binding.btnSubmit.isEnabled = true
            binding.btnSubmit.text      = if (isEdit) "Update attendance →" else "Submit attendance →"
            binding.btnSubmit.backgroundTintList =
                android.content.res.ColorStateList.valueOf(getColor(android.R.color.holo_blue_dark))
            binding.btnSubmit.setOnClickListener { showConfirmDialog() }
        } else {
            binding.btnSubmit.isEnabled = false
            binding.btnSubmit.text      = "$pending employees pending"
            binding.btnSubmit.backgroundTintList =
                android.content.res.ColorStateList.valueOf(getColor(android.R.color.darker_gray))
        }
    }

    private fun showDeviationSheet() {
        val dialogBinding = DialogDeviationBinding.inflate(LayoutInflater.from(this))
        val dialog = BottomSheetDialog(this); dialog.setContentView(dialogBinding.root)

        // employees not already in the current list (works for NEW and EDIT alike)
        val deviationEmps = viewModel.getDeviationEmployees()
        val selectedCodes = mutableSetOf<String>()
        val deviationAdapter = DeviationAdapter { empCode, isSelected ->
            if (isSelected) selectedCodes.add(empCode) else selectedCodes.remove(empCode)
            dialogBinding.tvSelectedCount.text =
                if (selectedCodes.isEmpty()) "Select employees" else "${selectedCodes.size} employees selected"
            dialogBinding.btnAddDeviation.isEnabled = selectedCodes.isNotEmpty()
        }
        deviationAdapter.submitList(deviationEmps)
        dialogBinding.rvDeviation.layoutManager = LinearLayoutManager(this)
        dialogBinding.rvDeviation.adapter = deviationAdapter

        dialogBinding.etDeviationSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase() ?: ""
                deviationAdapter.submitList(deviationEmps.filter { it.name.lowercase().contains(q) || it.empCode.lowercase().contains(q) })
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        dialogBinding.btnCancelDeviation.setOnClickListener { dialog.dismiss() }
        dialogBinding.btnAddDeviation.setOnClickListener {
            viewModel.addDeviationEmployees(shiftCode, companyCode, selectedCodes.toList())
            dialog.dismiss()
            // employees LiveData will re-emit → observer calls filterAndRefresh/updateBottomBar/updateTabUI.
            // Jump to the "All" tab so the just-added (unmarked) employees are visible.
            currentTab = TAB_ALL; updateTabUI()
            Snackbar.make(binding.root, "${selectedCodes.size} employees added!", Snackbar.LENGTH_SHORT).show()
        }
        dialog.show()
    }

    private fun showConfirmDialog() {
        val dialogBinding = DialogConfirmAttendanceBinding.inflate(LayoutInflater.from(this))
        val dialog = BottomSheetDialog(this); dialog.setContentView(dialogBinding.root)

        val base = visibleEmployees()
        dialogBinding.tvConfirmTitle.text = if (isEdit) "Update attendance" else "Confirm attendance"
        dialogBinding.tvConfirmShift.text = "$shiftName · $companyName"
        dialogBinding.tvConfirmTime.text  = "${shiftStartTime.take(5)} – ${shiftEndTime.take(5)} · $date"
        dialogBinding.tvConfirmWorking.text = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 1 }.toString()
        dialogBinding.tvConfirmWeekoff.text = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 2 }.toString()
        dialogBinding.tvConfirmLeave.text   = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 3 }.toString()
        dialogBinding.tvConfirmHoliday.text = base.count { viewModel.statusMap[it.empCode]?.dayPlanStatus == 4 }.toString()
        dialogBinding.tvConfirmTotal.text   = "${base.size} employees"

        val fullDay = base.count { viewModel.statusMap[it.empCode]?.let { s -> s.dayPlanStatus == 1 && s.workType == 1 } == true }
        val halfDay = base.count { viewModel.statusMap[it.empCode]?.let { s -> s.dayPlanStatus == 1 && s.workType == 2 } == true }
        dialogBinding.tvWorkingDetail.text = "$fullDay full · $halfDay half day"

        val confirmAdapter = ConfirmAttendanceAdapter()
        val sortedByStatus = base
            .filter { viewModel.statusMap.containsKey(it.empCode) }
            .sortedBy { viewModel.statusMap[it.empCode]?.dayPlanStatus }
        confirmAdapter.submitList(sortedByStatus, viewModel.statusMap)
        dialogBinding.rvConfirmList.layoutManager = LinearLayoutManager(this)
        dialogBinding.rvConfirmList.adapter       = confirmAdapter

        dialogBinding.btnEdit.setOnClickListener { dialog.dismiss() }
        dialogBinding.btnConfirm.setOnClickListener {
            dialog.dismiss()
            val markedBy = runBlocking { preferenceManager.btCode.first().hashCode().toLong() }
            // ✅ Only submit statuses for employees that are actually visible (marked + deviation-added),
            //    so a leftover status from a removed employee can't leak into the payload.
            val visibleCodes = base.map { it.empCode }.toSet()
            viewModel.submit(
                mode = mode, attendanceId = attendanceId, btCode = btCode,
                companyCode = companyCode, shiftCode = shiftCode, date = date, markedBy = markedBy,
                onlyEmpCodes = visibleCodes
            )
        }
        dialog.show()
    }
}