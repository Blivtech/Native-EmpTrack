package com.blivtech.emptrack.ui.salary

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.SettlementView
import com.blivtech.emptrack.data.repository.SalaryRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettlementDetailViewModel @Inject constructor(private val repo: SalaryRepository) : ViewModel() {
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val data = MutableLiveData<SettlementView?>()
    val voided = MutableLiveData<Boolean>(false)

    fun load(id: String) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.settlement(id)) {
            is Resource.Success -> data.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }

    fun voidIt(id: String, reason: String?) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.voidSettlement(id, reason)) {
            is Resource.Success -> voided.value = true
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }
}
