package com.blivtech.emptrack.data.repository

import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.Resource
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionRepository @Inject constructor(private val api: ApiService) {
    suspend fun getPlans(): Resource<PlansResponse> = safe { api.getPlans() }
    suspend fun getStatus(btCode: String): Resource<SubStatus> = safe { api.getStatus(btCode) }
    suspend fun subscribe(req: SubscribeRequest): Resource<SubStatus> = safe { api.subscribe(req) }
    suspend fun markPaid(req: SubscribeRequest): Resource<SubStatus> = safe { api.markPaid(req) }
    suspend fun getHistory(btCode: String): Resource<SubHistoryResponse> = safe { api.getHistory(btCode) }

    private inline fun <T> safe(call: () -> Response<ApiResponse<T>>): Resource<T> =
        try {
            val res = call(); val body = res.body()
            if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
            else Resource.Error(body?.message ?: res.message() ?: "Something went wrong")
        } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }
}
