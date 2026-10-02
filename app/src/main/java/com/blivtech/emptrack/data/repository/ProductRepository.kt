package com.blivtech.emptrack.data.repository

import com.blivtech.emptrack.data.local.*
import com.blivtech.emptrack.data.local.dao.ProductDao
import com.blivtech.emptrack.data.local.entity.ProcessEntity
import com.blivtech.emptrack.data.local.entity.ProductEntity
import com.blivtech.emptrack.data.local.entity.ProductWithProcesses
import com.blivtech.emptrack.data.model.ProductData
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.data.repo.toEntities
import com.blivtech.emptrack.data.repo.toRequest
import com.blivtech.emptrack.utils.Resource
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepository @Inject constructor(
    private val api: ApiService,
    private val dao: ProductDao
) {
    // list is served straight from Room (offline-first)
    fun observeProducts(company: String, bt: String): Flow<List<ProductWithProcesses>> =
        dao.observeProducts(company, bt)

    suspend fun getProduct(company: String, bt: String, localId: String) =
        dao.getProduct(company, bt, localId)

    // pull server list -> replace Room
    suspend fun refresh(company: String, bt: String): Resource<Unit> = try {
        val res = api.getProductDetails(company, bt)
        if (res.isSuccessful) {
            val list = res.body().orEmpty()
            dao.deleteAllProcesses(company, bt)
            dao.deleteAllProducts(company, bt)
            list.forEach { d ->
                val (p, procs) = d.copy(companyCode = company, btCode = bt).toEntities()
                dao.saveProductWithProcesses(p, procs)
            }
            Resource.Success(Unit)
        } else Resource.Error(res.message() ?: "Failed to load products")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    // save to Room immediately, then push. NEW -> productCode/processCode empty; EDIT -> existing.
    suspend fun saveProduct(p: ProductEntity, procs: List<ProcessEntity>): Resource<ProductData> {
        dao.saveProductWithProcesses(p.copy(synced = false), procs)   // local first (offline-safe)
        return try {
            val request = ProductWithProcesses(p, procs).toRequest()
            val res = api.save(request)
            if (res.isSuccessful && res.body() != null) {
                // server returns the saved product WITH assigned codes -> replace local row
                val saved = res.body()!!.copy(companyCode = p.companyCode, btCode = p.btCode)
                val (np, nprocs) = saved.toEntities()
                // remove the old (possibly tmp) row, insert the synced one
                dao.deleteProduct(p.companyCode, p.btCode, p.localId)
                dao.clearProcesses(p.companyCode, p.btCode, p.localId)
                dao.saveProductWithProcesses(np.copy(synced = true), nprocs)
                Resource.Success(saved)
            } else Resource.Error(res.message() ?: "Save failed (kept offline)")
        } catch (e: Exception) { Resource.Error(e.message ?: "Saved offline — will sync later") }
    }

    suspend fun deleteProduct(p: ProductEntity): Resource<Unit> {
        dao.deleteProduct(p.companyCode, p.btCode, p.localId)
        dao.clearProcesses(p.companyCode, p.btCode, p.localId)
        return try {
            if (p.productCode.isNotBlank()) api.delete(p.productCode, p.companyCode, p.btCode)
            Resource.Success(Unit)
        } catch (e: Exception) { Resource.Error(e.message ?: "Deleted locally — sync pending") }
    }
}
