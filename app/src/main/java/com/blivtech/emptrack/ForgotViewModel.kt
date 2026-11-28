package com.blivtech.emptrack.ui.forgot

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blivtech.emptrack.data.repository.AuthRepository
import com.blivtech.emptrack.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ForgotViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _resetState = MutableLiveData<Resource<String>>()
    val resetState: LiveData<Resource<String>> = _resetState

    fun resetPassword(
        phoneNumber: String,
        idToken: String,
        newPassword: String
    ) {
        _resetState.value = Resource.Loading

        viewModelScope.launch {
            _resetState.value = authRepository.resetPassword(
                idToken,
                newPassword
            )
        }
    }
}
