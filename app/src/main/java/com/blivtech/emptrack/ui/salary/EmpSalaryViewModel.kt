package com.blivtech.emptrack.ui.salary

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.EmpSalaryHistory
import com.blivtech.emptrack.data.model.EmpSalarySummary
import com.blivtech.emptrack.data.repository.SalaryRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EmpSalaryViewModel @Inject constructor(private val repo: SalaryRepository) : ViewModel() {
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val summary = MutableLiveData<EmpSalarySummary?>()
    val history = MutableLiveData<EmpSalaryHistory?>()

    fun load(c: String, b: String, emp: String, year: Int?) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.employeeSummary(c, b, emp, year)) {
            is Resource.Success -> summary.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        when (val r = repo.employeeHistory(c, b, emp)) {
            is Resource.Success -> history.value = r.data
            is Resource.Error -> {}
            else -> {}
        }
        loading.value = false
    }
}
