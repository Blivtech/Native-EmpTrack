package com.blivtech.emptrack.ui.attendance

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blivtech.emptrack.data.local.entity.EmployeeEntity
import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.data.repository.AttendanceRepository
import com.blivtech.emptrack.data.repository.EmployeeRepository
import com.blivtech.emptrack.data.repository.ShiftPlanRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class MarkAttendanceViewModel @Inject constructor(
    private val attendanceRepository: AttendanceRepository,
    private val employeeRepository: EmployeeRepository,
    private val shiftPlanRepository: ShiftPlanRepository
) : ViewModel() {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // ─────────────────────────────────────
    // LiveData
    // ─────────────────────────────────────
    private val _employees = MutableLiveData<List<EmployeeEntity>>()
    val employees: LiveData<List<EmployeeEntity>> = _employees

    private val _allCompanyEmployees = MutableLiveData<List<EmployeeEntity>>()
    val allCompanyEmployees: LiveData<List<EmployeeEntity>> = _allCompanyEmployees

    private val _existingAttendance = MutableLiveData<Resource<AttendanceResponse>>()
    val existingAttendance: LiveData<Resource<AttendanceResponse>> = _existingAttendance

    private val _yesterdayAttendance = MutableLiveData<Resource<AttendanceResponse>>()
    val yesterdayAttendance: LiveData<Resource<AttendanceResponse>> = _yesterdayAttendance

    // nullable so it can be reset after a submit
    private val _submitState = MutableLiveData<Resource<AttendanceResponse>?>()
    val submitState: LiveData<Resource<AttendanceResponse>?> = _submitState

    private val _showDeviation = MutableLiveData<Boolean>()
    val showDeviation: LiveData<Boolean> = _showDeviation

    // empCode -> marked status
    val statusMap = mutableMapOf<String, AttendanceDetailRequest>()
    // employees added via the Deviation sheet (unplanned shift — must show even before they're marked)
    val deviationEmpCodes = mutableSetOf<String>()
    // employees the user long-pressed to REMOVE — kept out even if the DB flow re-emits
    val removedEmpCodes = mutableSetOf<String>()

    // ─────────────────────────────────────
    // ✅ Load employees for shift
    //    NEW  → shift-wise PLANNED (assigned) list
    //    (deviation-added stay visible, removed stay hidden)
    //    Also publishes the full active company list so EDIT can resolve
    //    marked employees that aren't in this shift's plan.
    // ─────────────────────────────────────
    fun loadEmployees(companyCode: String, shiftCode: String) {
        viewModelScope.launch {
            val shiftCount = shiftPlanRepository.getShiftCount(companyCode)

            employeeRepository.getEmployees(companyCode)
                .collect { allEmps ->
                    // ✅ dedup by empCode so a JOINed/duplicate DB row can't double a person
                    val activeEmps = allEmps.filter { it.status == 1 }.distinctBy { it.empCode }
                    _allCompanyEmployees.value = activeEmps

                    // deviation-added employees must stay in the list across refreshes
                    val deviationExtras = activeEmps.filter { it.empCode in deviationEmpCodes }

                    val baseList = if (shiftCount <= 0) {
                        // Single shift — everyone
                        _showDeviation.value = false
                        activeEmps
                    } else {
                        // Multiple shifts — PLANNED list only (fallback to all if none assigned)
                        val assignedCodes = shiftPlanRepository.getAssignedEmpCodes(companyCode, shiftCode)
                        _showDeviation.value = true
                        if (assignedCodes.isEmpty()) activeEmps
                        else activeEmps.filter { it.empCode in assignedCodes }
                    }

                    // union base + deviation extras (dedup), minus anything long-press removed
                    _employees.value = (baseList + deviationExtras)
                        .distinctBy { it.empCode }
                        .filterNot { it.empCode in removedEmpCodes }
                }
        }
    }

    // ─────────────────────────────────────
    // ✅ Load existing attendance (EDIT)
    // ─────────────────────────────────────
    fun loadExistingAttendance(attendanceId: String) {
        _existingAttendance.value = Resource.Loading
        viewModelScope.launch {
            _existingAttendance.value = attendanceRepository.getAttendanceById(attendanceId)
        }
    }

    // ─────────────────────────────────────
    // ✅ Load yesterday attendance (prefill availability)
    // ─────────────────────────────────────
    fun loadYesterdayAttendance(btCode: String, companyCode: String, shiftCode: String) {
        viewModelScope.launch {
            val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yesterdayStr = dateFmt.format(yesterday.time)
            val attendanceId = "ATT-$btCode-${yesterdayStr.replace("-", "")}-$shiftCode"

            _yesterdayAttendance.value = Resource.Loading
            _yesterdayAttendance.value = attendanceRepository.getAttendanceById(attendanceId)
        }
    }

    // ─────────────────────────────────────
    // ✅ Prefill from yesterday
    // ─────────────────────────────────────
    fun prefillFromYesterday() {
        val yesterday = _yesterdayAttendance.value
        if (yesterday is Resource.Success) {
            val att = yesterday.data
            if (att.isMarked && att.employees != null) {
                att.employees.forEach { detail ->
                    val exists = _employees.value?.any { it.empCode == detail.empCode } == true
                    if (exists) {
                        updateStatus(
                            empCode       = detail.empCode,
                            dayPlanStatus = detail.dayPlanStatus,
                            workType      = detail.workType,
                            remarks       = detail.remarks ?: ""
                        )
                    }
                }
            }
        }
    }

    // ─────────────────────────────────────
    // ✅ Add deviation employees (unplanned shift) — works in NEW and EDIT
    // ─────────────────────────────────────
    fun addDeviationEmployees(shiftCode: String, companyCode: String, empCodes: List<String>) {
        val allEmps = _allCompanyEmployees.value ?: return
        val currentList = _employees.value?.toMutableList() ?: mutableListOf()

        empCodes.forEach { empCode ->
            deviationEmpCodes.add(empCode)   // keep visible even before marking
            removedEmpCodes.remove(empCode)  // re-adding undoes a previous remove

            val emp = allEmps.find { it.empCode == empCode }
            if (emp != null && currentList.none { it.empCode == empCode }) {
                currentList.add(emp)
            }
//            viewModelScope.launch {
//                shiftPlanRepository.updateDeviationShift(empCode, companyCode, shiftCode)
//            }
        }
        _employees.value = currentList.distinctBy { it.empCode }
    }

    // ─────────────────────────────────────
    // ✅ Remove an employee from the list (long-press → confirm)
    //    Drops their status + visibility + submission, and stays removed across refreshes.
    // ─────────────────────────────────────
    fun removeEmployee(empCode: String) {
        removedEmpCodes.add(empCode)
        statusMap.remove(empCode)
        deviationEmpCodes.remove(empCode)
        _employees.value = _employees.value?.filterNot { it.empCode == empCode }
    }

    // ─────────────────────────────────────
    // ✅ Update employee status
    // ─────────────────────────────────────
    fun updateStatus(
        empCode: String,
        dayPlanStatus: Int,
        workType: Int = 1,
        remarks: String = ""
    ) {
        val presentCount = when {
            dayPlanStatus == 1 && workType == 1 -> 1.0
            dayPlanStatus == 1 && workType == 2 -> 0.5
            else -> 0.0
        }
        val absentCount  = if (dayPlanStatus == 3) 1 else 0
        val isDeviation  = empCode in deviationEmpCodes

        statusMap[empCode] = AttendanceDetailRequest(
            empCode       = empCode,
            dayPlanStatus = dayPlanStatus,
            workType      = workType,
            presentCount  = presentCount,
            absentCount   = absentCount,
            remarks       = remarks,
            isDeviation   = isDeviation
        )
    }

    // ─────────────────────────────────────
    // ✅ SELECT ALL — mark every given employee with one status in a single pass.
    //    dayPlanStatus: 1=Present 2=WeekOff 3=Leave 4=Holiday
    //    workType is only meaningful for Present (1=Full, 2=Half).
    //    Activity passes the currently-visible empCodes, so it respects
    //    the shift roster / marked set and never touches removed employees.
    // ─────────────────────────────────────
    fun markAll(empCodes: List<String>, dayPlanStatus: Int, workType: Int = 1) {
        val wt = if (dayPlanStatus == 1) workType else 1
        empCodes.forEach { updateStatus(it, dayPlanStatus, wt) }
    }

    // ─────────────────────────────────────
    // ✅ Helper functions
    // ─────────────────────────────────────
    fun allMarked()      = statusMap.size == (_employees.value?.size ?: 0)
    fun pendingCount()   = (_employees.value?.size ?: 0) - statusMap.size
    fun getCount(s: Int) = statusMap.values.count { it.dayPlanStatus == s }

    /**
     * Company employees not already shown — the Deviation picker source (unplanned).
     * Excludes the planned roster, anyone already marked, and anyone already added
     * as a deviation, so the picker never offers someone who's already on screen.
     */
    fun getDeviationEmployees(): List<EmployeeEntity> {
        val allEmps = _allCompanyEmployees.value ?: return emptyList()

        val shownCodes = (statusMap.keys + deviationEmpCodes).toSet()

        return allEmps.filter { it.empCode !in shownCodes }
    }

    fun resetSaveState() { _submitState.value = null }

    // ─────────────────────────────────────
    // ✅ Submit attendance
    //    onlyEmpCodes: restrict the payload to the currently-visible set,
    //    so a removed / no-longer-shown employee can never be submitted.
    // ─────────────────────────────────────
    fun submit(
        mode: String,
        attendanceId: String?,
        btCode: String,
        companyCode: String,
        shiftCode: String,
        date: String,
        markedBy: Long,
        onlyEmpCodes: Set<String>? = null
    ) {
        _submitState.value = Resource.Loading
        viewModelScope.launch {
            val details = statusMap.values
                .filter { onlyEmpCodes == null || it.empCode in onlyEmpCodes }
                .toList()

            val request = AttendanceRequest(
                btCode         = btCode,
                companyCode    = companyCode,
                shiftCode      = shiftCode,
                attendanceDate = date,
                markedBy       = markedBy,
                employees      = details
            )
            _submitState.value = if (mode == "EDIT" && attendanceId != null) {
                attendanceRepository.updateAttendance(attendanceId, request)
            } else {
                attendanceRepository.markAttendance(request)
            }
        }
    }
}