package com.blivtech.emptrack.ui.missed

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.MissedData
import com.blivtech.emptrack.data.repository.MissedRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MissedViewModel @Inject constructor(private val repo: MissedRepository) : ViewModel() {
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>()
    val data = MutableLiveData<MissedData?>()

    fun load(c: String, b: String, month: String) = viewModelScope.launch {
        loading.value = true
        when (val r = repo.missed(c, b, month)) {
            is Resource.Success -> data.value = r.data
            is Resource.Error -> error.value = r.message
            else -> {}
        }
        loading.value = false
    }
}
