package com.blivtech.emptrack.data.repo

import com.blivtech.emptrack.data.model.WorkReport
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.Resource
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkReportRepository @Inject constructor(
    private val api: ApiService
) {
    suspend fun rangeReport(company: String, bt: String, from: String, to: String): Resource<WorkReport> = try {
        val res = api.rangeReport(company, bt, from, to)
        val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed to load report")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }
}
