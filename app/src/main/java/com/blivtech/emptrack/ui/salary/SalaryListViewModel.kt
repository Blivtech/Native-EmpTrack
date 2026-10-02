package com.blivtech.emptrack.ui.salary

import androidx.lifecycle.*
import com.blivtech.emptrack.data.local.dao.EmployeeDao
import com.blivtech.emptrack.data.model.SalaryList
import com.blivtech.emptrack.data.repository.SalaryRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SalaryListViewModel @Inject constructor(
    private val repo: SalaryRepository,
    private val employeeDao: EmployeeDao
) : ViewModel() {

    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val data = MutableLiveData<SalaryList?>()
    // distinct paidTypes present among local employees → which tabs to show
    val availablePaidTypes = MutableLiveData<List<Int>>(emptyList())

    fun loadPaidTypes(c: String, b: String) = viewModelScope.launch {
        availablePaidTypes.value = employeeDao.getAvailablePaidTypes(c, b).sorted()
    }

    fun load(c: String, b: String, paidType: Int, from: String, to: String) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.list(c, b, paidType, from, to)) {
            is Resource.Success -> data.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }
}
