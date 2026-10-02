package com.blivtech.emptrack.data.repository

import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.Resource
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SalaryRepository @Inject constructor(private val api: ApiService) {

    suspend fun list(c: String, b: String, paidType: Int, from: String, to: String): Resource<SalaryList> = try {
        val res = api.list(c, b, paidType, from, to); val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    suspend fun earnings(c: String, b: String, emp: String, from: String, to: String): Resource<Earnings> = try {
        val res = api.earnings(c, b, emp, from, to); val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    suspend fun settle(req: SettleRequest): Resource<String> = try {
        val res = api.settle(req); val body = res.body()
        if (res.isSuccessful && body?.code == 200 && body.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Pay failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    suspend fun employeeSummary(c: String, b: String, emp: String, year: Int?): Resource<com.blivtech.emptrack.data.model.EmpSalarySummary> = try {
        val res = api.employeeSummary(c, b, emp, year); val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    suspend fun employeeHistory(c: String, b: String, emp: String): Resource<com.blivtech.emptrack.data.model.EmpSalaryHistory> = try {
        val res = api.employeeHistory(c, b, emp); val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    suspend fun settlement(id: String): Resource<com.blivtech.emptrack.data.model.SettlementView> = try {
        val res = api.settlement(id); val body = res.body()
        if (res.isSuccessful && body?.data != null) Resource.Success(body.data)
        else Resource.Error(body?.message ?: res.message() ?: "Failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }

    suspend fun voidSettlement(id: String, reason: String?): Resource<String> = try {
        val res = api.voidSettlement(id, reason); val body = res.body()
        if (res.isSuccessful && body?.code == 200) Resource.Success(body.data ?: id)
        else Resource.Error(body?.message ?: res.message() ?: "Void failed")
    } catch (e: Exception) { Resource.Error(e.message ?: "Network error") }
}
