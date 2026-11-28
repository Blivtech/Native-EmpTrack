package com.blivtech.emptrack.data.model

data class ResetPasswordRequest(
    val idToken: String,
    val newPassword: String
)