package com.blivtech.emptrack.ui.report

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.OverallEmployeeDetail
import com.blivtech.emptrack.data.repo.OverallDetailRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OverallDetailViewModel @Inject constructor(private val repo: OverallDetailRepository) : ViewModel() {
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val data = MutableLiveData<OverallEmployeeDetail?>()
    fun load(c: String, b: String, emp: String, month: String) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.overall(c, b, emp, month)) {
            is Resource.Success -> data.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }
}
