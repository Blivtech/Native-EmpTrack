package com.blivtech.emptrack.data.repo

import com.blivtech.emptrack.data.model.*
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.Resource
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmployeeModuleRepository @Inject constructor(private val api: ApiService) {
    private fun <T> unwrap(res: Response<ApiResponse<T>>): Resource<T> {
        val b = res.body()
        return if (res.isSuccessful && b?.data != null) Resource.Success(b.data)
        else Resource.Error(b?.message ?: res.message() ?: "Failed")
    }
    suspend fun attendance(e:String,c:String,b:String,f:String,t:String)=try{unwrap(api.attendance(e,c,b,f,t))}catch(x:Exception){Resource.Error(x.message?:"Network error")}
    suspend fun work(e:String,c:String,b:String,f:String,t:String)=try{unwrap(api.work(e,c,b,f,t))}catch(x:Exception){Resource.Error(x.message?:"Network error")}
    suspend fun advance(e:String,c:String,b:String,f:String,t:String)=try{unwrap(api.advance(e,c,b,f,t))}catch(x:Exception){Resource.Error(x.message?:"Network error")}
    suspend fun overtime(e:String,c:String,b:String,f:String,t:String)=try{unwrap(api.overtime(e,c,b,f,t))}catch(x:Exception){Resource.Error(x.message?:"Network error")}
    suspend fun bonus(e:String,c:String,b:String,f:String,t:String)=try{unwrap(api.bonus(e,c,b,f,t))}catch(x:Exception){Resource.Error(x.message?:"Network error")}
}
