package com.blivtech.emptrack.ui.report

import androidx.lifecycle.*
import com.blivtech.emptrack.data.model.WorkReport
import com.blivtech.emptrack.data.repo.WorkReportRepository
import com.blivtech.emptrack.data.repository.CompanyRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkReportViewModel @Inject constructor(
    private val repo: WorkReportRepository, private val companyRepository: CompanyRepository
) : ViewModel() {

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading
    private val _report = MutableLiveData<WorkReport?>()
    val report: LiveData<WorkReport?> = _report
    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun load(company: String, bt: String, from: String, to: String) = viewModelScope.launch {
        _loading.value = true
        when (val r = repo.rangeReport(company, bt, from, to)) {
            is Resource.Success -> _report.value = r.data
            is Resource.Error -> { _report.value = null; _error.value = r.message }
            else -> {}
        }
        _loading.value = false
    }
    fun clearError() { _error.value = null }


  suspend  fun getCompanyAddress(companyCode:String) : String{
      return companyRepository.getCompanyById(companyCode)?.address ?:""


    }
}
