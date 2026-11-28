package com.blivtech.emptrack.data.model

data class FirebaseLoginRequest(
    val idToken: String,
    val fcmToken: String? = null,
    val deviceId: String? = null,
    val deviceName: String? = null,
    val appVersion: String? = null
)