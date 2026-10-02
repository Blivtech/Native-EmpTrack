package com.blivtech.emptrack.ui.product

import androidx.lifecycle.*
import com.blivtech.emptrack.data.local.entity.ProcessEntity
import com.blivtech.emptrack.data.local.entity.ProductEntity
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import com.blivtech.emptrack.data.model.ProductData
import com.blivtech.emptrack.data.repository.ProductRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProductViewModel @Inject constructor(
    private val repo: ProductRepository
) : ViewModel() {

    private var company = ""; private var bt = ""

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading
    private val _action = MutableLiveData<Resource<ProductData>?>()
    val action: LiveData<Resource<ProductData>?> = _action

    private val trigger = MutableStateFlow(Pair("", ""))
    val products: LiveData<List<ProductWithProcesses>> =
        trigger.flatMapLatest { (c, b) ->
            if (c.isBlank()) flowOf(emptyList()) else repo.observeProducts(c, b)
        }.asLiveData()

    fun init(company: String, bt: String) {
        this.company = company; this.bt = bt
        trigger.value = company to bt
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        _loading.value = true
        repo.refresh(company, bt)   // Room updates flow -> UI
        _loading.value = false
    }

    suspend fun load(localId: String) = repo.getProduct(company, bt, localId)

    fun save(p: ProductEntity, procs: List<ProcessEntity>) = viewModelScope.launch {
        _loading.value = true
        _action.value = repo.saveProduct(p, procs)
        _loading.value = false
    }

    fun delete(p: ProductEntity) = viewModelScope.launch {
        _action.value = when (val r = repo.deleteProduct(p)) {
            is Resource.Error -> Resource.Error(r.message)
            else -> Resource.Success(ProductData())
        }
    }

    fun resetAction() { _action.value = null }
}
