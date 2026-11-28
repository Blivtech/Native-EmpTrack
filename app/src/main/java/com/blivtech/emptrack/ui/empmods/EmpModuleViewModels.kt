package com.blivtech.emptrack.ui.empmods

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.data.repo.EmployeeModuleRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EmpAttendanceViewModel @Inject constructor(private val r: EmployeeModuleRepository) :
    ViewModel() {
    val loading = MutableLiveData(false);
    val error = MutableLiveData<String?>();
    val data = MutableLiveData<EmpAttendance?>()
    fun load(e: String, c: String, b: String, f: String, t: String) = viewModelScope.launch {
        loading.value = true; when (val x = r.attendance(e, c, b, f, t)) {
        is Resource.Success -> data.value = x.data; is Resource.Error -> error.value =
            x.message; else -> {}
    }; loading.value = false
    }
}

@HiltViewModel
class EmpWorkViewModel @Inject constructor(private val r: EmployeeModuleRepository) : ViewModel() {
    val loading = MutableLiveData(false);
    val error = MutableLiveData<String?>();
    val data = MutableLiveData<EmpWork?>()
    fun load(e: String, c: String, b: String, f: String, t: String) = viewModelScope.launch {
        loading.value = true; when (val x = r.work(e, c, b, f, t)) {
        is Resource.Success -> data.value = x.data; is Resource.Error -> error.value =
            x.message; else -> {}
    }; loading.value = false
    }
}

@HiltViewModel
class EmpAdvanceViewModel @Inject constructor(private val r: EmployeeModuleRepository) :
    ViewModel() {
    val loading = MutableLiveData(false);
    val error = MutableLiveData<String?>();
    val data = MutableLiveData<EmpAdvance?>()
    fun load(e: String, c: String, b: String, f: String, t: String) = viewModelScope.launch {
        loading.value = true; when (val x = r.advance(e, c, b, f, t)) {
        is Resource.Success -> data.value = x.data; is Resource.Error -> error.value =
            x.message; else -> {}
    }; loading.value = false
    }
}

@HiltViewModel
class EmpOvertimeViewModel @Inject constructor(private val r: EmployeeModuleRepository) :
    ViewModel() {
    val loading = MutableLiveData(false);
    val error = MutableLiveData<String?>();
    val data = MutableLiveData<EmpOvertime?>()
    fun load(e: String, c: String, b: String, f: String, t: String) = viewModelScope.launch {
        loading.value = true; when (val x = r.overtime(e, c, b, f, t)) {
        is Resource.Success -> data.value = x.data; is Resource.Error -> error.value =
            x.message; else -> {}
    }; loading.value = false
    }
}

@HiltViewModel
class EmpBonusViewModel @Inject constructor(private val r: EmployeeModuleRepository) : ViewModel() {
    val loading = MutableLiveData(false);
    val error = MutableLiveData<String?>();
    val data = MutableLiveData<EmpBonus?>()
    fun load(e: String, c: String, b: String, f: String, t: String) = viewModelScope.launch {
        loading.value = true; when (val x = r.bonus(e, c, b, f, t)) {
        is Resource.Success -> data.value = x.data; is Resource.Error -> error.value =
            x.message; else -> {}
    }; loading.value = false
    }
}
