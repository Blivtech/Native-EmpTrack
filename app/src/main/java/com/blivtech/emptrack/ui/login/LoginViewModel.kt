package com.blivtech.emptrack.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blivtech.emptrack.data.model.FirebaseLoginRequest
import com.blivtech.emptrack.data.model.LoginRequest
import com.blivtech.emptrack.data.model.LoginResponse
import com.blivtech.emptrack.data.repository.AuthRepository
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    // ============================================================
    // PASSWORD LOGIN STATE
    // ============================================================

    private val _loginState =
        MutableLiveData<Resource<LoginResponse>>()

    val loginState: LiveData<Resource<LoginResponse>> =
        _loginState


    // ============================================================
    // FIREBASE OTP LOGIN STATE
    // ============================================================

    private val _firebaseLoginState =
        MutableLiveData<Resource<LoginResponse>>()

    val firebaseLoginState: LiveData<Resource<LoginResponse>> =
        _firebaseLoginState


    // ============================================================
    // PASSWORD LOGIN
    // ============================================================

    fun login(request: LoginRequest) {

        _loginState.value = Resource.Loading

        viewModelScope.launch {

            _loginState.value =
                repository.login(request)
        }
    }


    // ============================================================
    // FIREBASE OTP LOGIN
    // ============================================================

    fun loginWithFirebase(
        idToken: String
    ) {

        _firebaseLoginState.value =
            Resource.Loading

        viewModelScope.launch {

            val request = FirebaseLoginRequest(
                idToken = idToken,
                fcmToken = null,
                deviceId = null,
                deviceName = android.os.Build.MODEL,
                appVersion = "1.0"
            )

            _firebaseLoginState.value =
                repository.loginFirebase(request)
        }
    }


    // ============================================================
    // SAVE LOGIN DATA
    // ============================================================

    suspend fun saveLoginData(
        token: String,
        btCode: String,
        userName: String,
        phone: String,
        mail: String,
        userType: Int
    ) {

        preferenceManager.saveLoginData(
            token = token,
            btCode = btCode,
            userName = userName,
            phone = phone,
            mail = mail,
            userType = userType
        )
    }
}