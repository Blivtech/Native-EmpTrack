package com.blivtech.emptrack.data.repo

import com.blivtech.emptrack.data.model.WeeklyOverallDetail
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.Resource
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeeklyOverallRepository @Inject constructor(private val api: ApiService) {
    suspend fun overall(c: String, b: String, emp: String, weekStart: String): Resource<WeeklyOverallDetail> = try {
        val res = api.overalll(c, b, emp, weekStart)
        val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed to load")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }
}
