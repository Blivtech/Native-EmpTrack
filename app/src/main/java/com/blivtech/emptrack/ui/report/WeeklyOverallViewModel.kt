package com.blivtech.emptrack.ui.report

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.WeeklyOverallDetail
import com.blivtech.emptrack.data.repo.WeeklyOverallRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WeeklyOverallViewModel @Inject constructor(private val repo: WeeklyOverallRepository) : ViewModel() {
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val data = MutableLiveData<WeeklyOverallDetail?>()
    fun load(c: String, b: String, emp: String, weekStart: String) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.overall(c, b, emp, weekStart)) {
            is Resource.Success -> data.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }
}
