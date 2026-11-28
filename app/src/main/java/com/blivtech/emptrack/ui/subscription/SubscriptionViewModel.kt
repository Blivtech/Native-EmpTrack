package com.blivtech.emptrack.ui.subscription

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.data.repository.SubscriptionRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val repo: SubscriptionRepository
) : ViewModel() {

    private val _plans = MutableLiveData<Resource<PlansResponse>>()
    val plans: LiveData<Resource<PlansResponse>> = _plans

    private val _status = MutableLiveData<Resource<SubStatus>>()
    val status: LiveData<Resource<SubStatus>> = _status

    private val _markPaid = MutableLiveData<Resource<SubStatus>?>()
    val markPaid: LiveData<Resource<SubStatus>?> = _markPaid

    private val _history = MutableLiveData<Resource<SubHistoryResponse>>()
    val history: LiveData<Resource<SubHistoryResponse>> = _history

    fun loadPlans() { _plans.value = Resource.Loading; viewModelScope.launch { _plans.value = repo.getPlans() } }
    fun checkStatus(btCode: String) { _status.value = Resource.Loading; viewModelScope.launch { _status.value = repo.getStatus(btCode) } }
    fun markPaid(req: SubscribeRequest) { _markPaid.value = Resource.Loading; viewModelScope.launch { _markPaid.value = repo.markPaid(req) } }
    fun loadHistory(btCode: String) { _history.value = Resource.Loading; viewModelScope.launch { _history.value = repo.getHistory(btCode) } }
    fun resetMarkPaid() { _markPaid.value = null }
}
