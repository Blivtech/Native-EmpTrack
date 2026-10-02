package com.blivtech.emptrack.ui.salary

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.Earnings
import com.blivtech.emptrack.data.model.SettleRequest
import com.blivtech.emptrack.data.repository.SalaryRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PayViewModel @Inject constructor(private val repo: SalaryRepository) : ViewModel() {
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val earnings = MutableLiveData<Earnings?>()
    val paid = MutableLiveData<String?>()   // settlementId on success

    fun loadEarnings(c: String, b: String, emp: String, from: String, to: String) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.earnings(c, b, emp, from, to)) {
            is Resource.Success -> earnings.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }

    fun pay(req: SettleRequest) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.settle(req)) {
            is Resource.Success -> paid.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }
}
