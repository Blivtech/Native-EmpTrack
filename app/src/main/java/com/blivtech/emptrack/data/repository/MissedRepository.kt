package com.blivtech.emptrack.data.repository

import com.blivtech.emptrack.data.model.MissedData
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.Resource
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MissedRepository @Inject constructor(private val api: ApiService) {
    suspend fun missed(c: String, b: String, month: String): Resource<MissedData> = try {
        val res = api.missed(c, b, month); val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }
}
