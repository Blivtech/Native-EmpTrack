package com.blivtech.emptrack.ui.workentry

import androidx.lifecycle.*
import com.blivtech.emptrack.data.local.*
import com.blivtech.emptrack.data.local.dao.EmployeeDao
import com.blivtech.emptrack.data.local.dao.ProductDao
import com.blivtech.emptrack.data.local.entity.EmployeeEntity
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import com.blivtech.emptrack.data.model.ProductEntryData
import com.blivtech.emptrack.data.repo.ProductEntryRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkEntryViewModel @Inject constructor(
    private val repo: ProductEntryRepository,
    private val employeeDao: EmployeeDao,      // your existing DAO
    private val productDao: ProductDao         // your existing DAO (product module)
) : ViewModel() {

    var company = ""; var bt = ""; var currentDate  = ""

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading
    private val _action = MutableLiveData<Resource<ProductEntryData>?>()
    val action: LiveData<Resource<ProductEntryData>?> = _action

    private val _employees = MutableLiveData<List<EmployeeEntity>>(emptyList())
    val employees: LiveData<List<EmployeeEntity>> = _employees

    // products (with processes) for the add-line pickers
    private val _products = MutableLiveData<List<ProductWithProcesses>>(emptyList())
    val products: LiveData<List<ProductWithProcesses>> = _products

    private val key = MutableStateFlow(Triple("", "", ""))
    val works: LiveData<List<EntryWorkEntity>> =
        key.flatMapLatest { (c, b, d) -> if (c.isBlank()) flowOf(emptyList()) else repo.observeWorks(c, b, d) }.asLiveData()

    fun start(company: String, bt: String, date: String) {
        this.company = company; this.bt = bt; this.currentDate  = date
        key.value = Triple(company, bt, date)
        loadLocal()
        refresh()
    }

    // renamed from setDate() — avoids JVM clash with the `date` property setter
    fun setDate(newDate: String) {
        this.currentDate  = newDate
        key.value = Triple(company, bt, newDate)
        refresh()
    }

    private fun loadLocal() = viewModelScope.launch {
        _employees.value = employeeDao.getActiveEmployees(company, bt)   // tbl_employees
        _products.value  = productDao.getActiveProducts(company, bt)     // product + processes
    }

    fun refresh() = viewModelScope.launch {
        _loading.value = true; repo.refresh(company, bt, currentDate ); _loading.value = false
    }

    suspend fun loadEmployeeDay(emp: String) = repo.loadEmployeeDay(company, bt, emp, currentDate )

    fun empName(empCode: String): String =
        _employees.value?.firstOrNull { it.empCode == empCode }?.name ?: empCode

    fun productName(code: String): String =
        _products.value
            ?.firstOrNull { it.product.productCode == code || it.product.localId == code }
            ?.product?.productName ?: code

    fun processName(productCode: String, processCode: String): String {
        val prod = _products.value?.firstOrNull {
            it.product.productCode == productCode || it.product.localId == productCode
        } ?: return processCode
        return prod.processes.firstOrNull {
            it.processCode == processCode || it.localProcessId == processCode
        }?.processName ?: processCode
    }
    fun save(header: ProductEntryEntity, works: List<EntryWorkEntity>) = viewModelScope.launch {
        _loading.value = true; _action.value = repo.saveEntry(header, works); _loading.value = false
    }
    fun resetAction() { _action.value = null }

}