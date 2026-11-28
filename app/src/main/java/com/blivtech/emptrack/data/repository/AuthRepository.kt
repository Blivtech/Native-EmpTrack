package com.blivtech.emptrack.data.repository

import com.blivtech.emptrack.data.model.ApiResponse
import com.blivtech.emptrack.data.model.FirebaseLoginRequest
import com.blivtech.emptrack.data.model.LoginRequest
import com.blivtech.emptrack.data.model.LoginResponse
import com.blivtech.emptrack.data.model.RegisterRequest
import com.blivtech.emptrack.data.model.ResetPasswordRequest
import com.blivtech.emptrack.data.network.ApiService
import com.blivtech.emptrack.utils.CommonClass
import com.blivtech.emptrack.utils.CommonClass.parseErrorMessage
import com.blivtech.emptrack.utils.Resource
import com.google.gson.Gson
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val apiService: ApiService
) {

    suspend fun register(
        request: RegisterRequest
    ): Resource<Any> {

        return try {

            val response = apiService.register(request)

            if (response.isSuccessful && response.body() != null) {

                val body = response.body()!!

                if (body.code == 200) {
                    Resource.Success(body.data ?: Any())
                } else {
                    Resource.Error(body.message)
                }

            } else {

                val errorBody = response.errorBody()?.string()

                val errorMessage =
                    CommonClass.parseErrorMessage(errorBody)
                        ?: "Failed to create employee"

                Resource.Error(errorMessage)
            }

        } catch (e: Exception) {

            Resource.Error(
                e.localizedMessage ?: "Network error occurred"
            )
        }
    }


    // ============================================================
    // PASSWORD LOGIN
    // ============================================================

    suspend fun login(
        request: LoginRequest
    ): Resource<LoginResponse> {

        return try {

            val response = apiService.login(request)

            if (response.isSuccessful && response.body() != null) {

                val body = response.body()!!

                if (body.code == 200 && body.data != null) {

                    Resource.Success(body.data)

                } else {

                    Resource.Error(body.message)
                }

            } else {

                val errorBody = response.errorBody()?.string()

                val errorResponse = try {

                    Gson().fromJson(
                        errorBody,
                        ApiResponse::class.java
                    )

                } catch (e: Exception) {
                    null
                }

                Resource.Error(
                    errorResponse?.message
                        ?: "Request failed: ${response.code()}"
                )
            }

        } catch (e: Exception) {

            Resource.Error(
                e.localizedMessage ?: "Network error occurred"
            )
        }
    }


    // ============================================================
    // FIREBASE OTP LOGIN
    // ============================================================

    suspend fun loginFirebase(
        request: FirebaseLoginRequest
    ): Resource<LoginResponse> {

        return try {

            val response =
                apiService.loginFirebase(request)

            if (response.isSuccessful &&
                response.body() != null
            ) {

                val body = response.body()!!

                if (body.code == 200 &&
                    body.data != null
                ) {

                    Resource.Success(body.data)

                } else {

                    Resource.Error(body.message)
                }

            } else {

                val errorBody =
                    response.errorBody()?.string()

                val errorMessage =
                    CommonClass.parseErrorMessage(errorBody)
                        ?: "OTP login failed"

                Resource.Error(errorMessage)
            }

        } catch (e: Exception) {

            Resource.Error(
                e.localizedMessage
                    ?: "Network error occurred"
            )
        }
    }
    suspend fun resetPassword(
        idToken: String,
        newPassword: String
    ): Resource<String> {

        return try {

            val request = ResetPasswordRequest(
                idToken = idToken,
                newPassword = newPassword
            )

            val response = apiService.resetPassword(request)

            if (response.isSuccessful) {

                val body = response.body()

                if (body?.code == 200) {
                    Resource.Success(
                        body.message ?: "Password updated successfully"
                    )
                } else {
                    Resource.Error(
                        body?.message ?: "Password reset failed"
                    )
                }

            } else {
                Resource.Error(
                    parseErrorMessage(response.errorBody()?.string())
                        ?: "Password reset failed"
                )
            }

        } catch (e: Exception) {
            Resource.Error(
                e.message ?: "Something went wrong"
            )
        }
    }
}