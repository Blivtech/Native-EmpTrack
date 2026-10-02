package com.blivtech.emptrack.data.repo

import com.blivtech.emptrack.data.local.*
import com.blivtech.emptrack.data.local.dao.EntryDao
import com.blivtech.emptrack.data.model.ProductEntryData
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.Resource
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductEntryRepository @Inject constructor(
    private val api: ApiService,
    private val dao: EntryDao
) {
    fun observeHeaders(c: String, b: String, date: String): Flow<List<ProductEntryEntity>> =
        dao.observeHeadersByDate(c, b, date)

    fun observeWorks(c: String, b: String, date: String): Flow<List<EntryWorkEntity>> =
        dao.observeWorksByDate(c, b, date)

    suspend fun loadEmployeeDay(c: String, b: String, emp: String, date: String)
            : Pair<ProductEntryEntity?, List<EntryWorkEntity>> =
        dao.getHeader(c, b, emp, date) to dao.getWorks(c, b, emp, date)

    // pull the whole day -> replace Room. READS THE ENVELOPE (body.data).
    suspend fun refresh(c: String, b: String, date: String): Resource<Unit> = try {
        val res = api.getByDate(c, b, date)
        val body = res.body()
        if (res.isSuccessful && body?.data != null) {
            dao.deleteWorksByDate(c, b, date)
            dao.deleteHeadersByDate(c, b, date)

            // The API can return several entries for the SAME emp+date (each its own entryNo).
            // Our Room header is keyed by emp+date, so keep the LATEST entryNo per employee.
            body.data
                .groupBy { it.empCode }
                .forEach { (_, entries) ->
                    val latest = entries.maxByOrNull { it.entryNo }   // latest ENTxxxx wins
                        ?: return@forEach
                    val (h, w) = latest.copy(companyCode = c, btCode = b, entryDate = date).toEntities()
                    dao.saveEntry(h.copy(synced = true), w)
                }
            Resource.Success(Unit)
        } else {
            Resource.Error(body?.message ?: res.message() ?: "Failed to load entries")
        }
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    // save one employee's day. FRESH entryNo="" -> insert ; else update. READS body.data.
    suspend fun saveEntry(header: ProductEntryEntity, works: List<EntryWorkEntity>): Resource<ProductEntryData> {
        dao.saveEntry(header.copy(synced = false), works)   // local first
        return try {
            val res = api.save(buildRequest(header, works))
            if (res.isSuccessful && res.body()?.code == 200) {
                // server doesn't return the object — just confirm + mark synced locally
                dao.saveEntry(header.copy(synced = true), works)
                // refresh so we pick up the server-assigned entryNo (for future updates)
                refresh(header.companyCode, header.btCode, header.entryDate)
                Resource.Success(buildRequest(header, works))
            } else {
                Resource.Error(res.body()?.message ?: res.message() ?: "Save failed (kept offline)")
            }
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Saved offline — will sync later")
        }
    }
}
