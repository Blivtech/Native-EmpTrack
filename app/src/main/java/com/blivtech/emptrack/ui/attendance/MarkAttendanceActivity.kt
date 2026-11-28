package com.blivtech.emptrack.ui.attendance

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.EmployeeEntity
import com.blivtech.emptrack.databinding.ActivityMarkAttendanceBinding
import com.blivtech.emptrack.databinding.DialogConfirmAttendanceBinding
import com.blivtech.emptrack.databinding.DialogDeviationBinding
import com.blivtech.emptrack.databinding.DialogSelectAllBinding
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

        // dayPlanStatus codes
        const val ST_PRESENT = 1
        const val ST_WEEKOFF = 2
        const val ST_LEAVE   = 3
        const val ST_HOLIDAY = 4
    }

    private val isEdit get() = mode == "EDIT"

    private var currentTab   = TAB_UNSELECTED

    // NEW  → planned shift roster (from loadEmployees)
    private var allEmployees = listOf<EmployeeEntity>()
    // Full active company list (from loadEmployees' _allCompanyEmployees) — used to
    // resolve EDIT's marked employees even when they aren't in the planned roster.
    private var companyEmployees = listOf<EmployeeEntity>()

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

    // ─────────────────────────────────────
    // ✅ Which employees are shown
    //    NEW  → planned (shift-assigned) roster
    //    EDIT → ONLY the marked employees (from API) + deviation-added,
    //           resolved against the FULL company list so marked employees
    //           that were never in this shift's plan still appear.
    //    Final distinctBy guarantees no duplicate rows in either mode.
    // ─────────────────────────────────────
    private fun visibleEmployees(): List<EmployeeEntity> {
        val list = if (isEdit) {
            // prefer the full company list; fall back to the roster until it loads
            val source = companyEmployees.ifEmpty { allEmployees }
            source.filter {
                viewModel.statusMap.containsKey(it.empCode) ||
                        viewModel.deviationEmpCodes.contains(it.empCode)
            }
        } else {
            allEmployees
        }
        return list.distinctBy { it.empCode }
    }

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

        // ✅ Select all — opens the status popup (Present/Week-off/Leave/Holiday)
        binding.tvSelectAll.setOnClickListener { showSelectAllSheet() }

        // ✅ Deviation is always available (NEW + EDIT) — add unplanned-shift employees anytime.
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
        adapter = AttendanceEmployeeAdapter(
            onMark = { empCode, status, workType ->
                viewModel.updateStatus(empCode, status, workType)
                updateBottomBar(); filterAndRefresh()
            },
            onLongPress = { empCode -> confirmRemove(empCode) }   // ✅ long-press → remove
        )
        binding.rvEmployees.layoutManager = LinearLayoutManager(this)
        binding.rvEmployees.adapter       = adapter
    }

    // ─────────────────────────────────────
    // ✅ SELECT ALL — toolbar button → status popup → (Present → Full/Half)
    // ─────────────────────────────────────
    private fun showSelectAllSheet() {
        val targets = visibleEmployees().map { it.empCode }
        if (targets.isEmpty()) {
            Snackbar.make(binding.root, "No employees to mark", Snackbar.LENGTH_SHORT).show()
            return
        }

        val db = DialogSelectAllBinding.inflate(LayoutInflater.from(this))
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(db.root)

        db.tvSelectAllSub.text = "Set one status for all ${targets.size} employees in this list."

        // apply a status to everyone, refresh, close
        fun applyAll(status: Int, workType: Int = 1) {
            viewModel.markAll(targets, status, workType)
            dialog.dismiss()
            filterAndRefresh(); updateBottomBar(); updateTabUI(); toggleEmpty()
            Snackbar.make(binding.root, "All ${targets.size} employees marked", Snackbar.LENGTH_SHORT).show()
        }

        // step switching
        fun showStep1() { db.layoutStep2.visibility = View.GONE; db.layoutStep1.visibility = View.VISIBLE }
        fun showStep2() { db.layoutStep1.visibility = View.GONE; db.layoutStep2.visibility = View.VISIBLE }

        // Full / Half selection (Present only), default Full
        var workType = 1
        fun setWork(w: Int) {
            workType = w
            db.optFull.setBackgroundResource(if (w == 1) R.drawable.bg_fh_opt_sel else R.drawable.bg_fh_opt)
            db.optHalf.setBackgroundResource(if (w == 2) R.drawable.bg_fh_opt_sel else R.drawable.bg_fh_opt)
            db.rbFull.setBackgroundResource(if (w == 1) R.drawable.bg_radio_on else R.drawable.bg_radio_off)
            db.rbHalf.setBackgroundResource(if (w == 2) R.drawable.bg_radio_on else R.drawable.bg_radio_off)
        }
        setWork(1)

        // step-1 options
        db.optPresent.setOnClickListener { showStep2() }      // Present → choose Full/Half
        db.optWeekoff.setOnClickListener { applyAll(ST_WEEKOFF) }
        db.optLeave.setOnClickListener   { applyAll(ST_LEAVE) }
        db.optHoliday.setOnClickListener { applyAll(ST_HOLIDAY) }

        // step-2 full/half
        db.btnBack2.setOnClickListener { showStep1() }
        db.optFull.setOnClickListener  { setWork(1) }
        db.optHalf.setOnClickListener  { setWork(2) }
        db.btnApplyPresent.setOnClickListener { applyAll(ST_PRESENT, workType) }

        showStep1()
        dialog.show()
    }

    // ─────────────────────────────────────
    // ✅ Long-press → Remove from list (alert)
    // ─────────────────────────────────────
    private fun confirmRemove(empCode: String) {
        val name = (companyEmployees + allEmployees).firstOrNull { it.empCode == empCode }?.name ?: empCode
        AlertDialog.Builder(this)
            .setTitle("Remove from list?")
            .setMessage("Remove $name from this attendance list? They won't be included when you submit.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove") { _, _ ->
                viewModel.removeEmployee(empCode)
                filterAndRefresh(); updateBottomBar(); updateTabUI(); toggleEmpty()
                Snackbar.make(binding.root, "$name removed", Snackbar.LENGTH_SHORT).show()
            }
            .show()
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
        // Planned roster (NEW source)
        viewModel.employees.observe(this) { employees ->
            allEmployees = employees
            filterAndRefresh(); updateBottomBar()
            updateTabUI()      // pending-tab visibility may change after a deviation add / remove
            toggleEmpty()
        }

        // ✅ Full active company list (EDIT source — resolves marked employees not in the roster)
        viewModel.allCompanyEmployees.observe(this) { list ->
            companyEmployees = list
            if (isEdit) {
                filterAndRefresh(); updateBottomBar(); updateTabUI(); toggleEmpty()
            }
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
                        filterAndRefresh()
                        updateBottomBar()
                        updateTabUI()
                        toggleEmpty()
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
    // ✅ Filter and refresh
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

        // ✅ Both NEW and EDIT require every VISIBLE employee to be marked.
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

    // ─────────────────────────────────────
    // ✅ Deviation sheet — add unplanned-shift employees
    // ─────────────────────────────────────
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
            // Jump to the "All" tab so the just-added (unmarked) employees are visible.
            currentTab = TAB_ALL; updateTabUI()
            Snackbar.make(binding.root, " employees added ", Snackbar.LENGTH_SHORT).show()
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
            // ✅ Only submit statuses for currently-visible employees (marked + deviation),
            //    so a removed employee can never leak into the payload.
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