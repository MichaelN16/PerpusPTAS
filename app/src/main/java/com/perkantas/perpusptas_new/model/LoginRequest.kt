package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    @SerializedName("email")
    var email: String,

    @SerializedName("password")
    var password: String,

    @SerializedName("fcm_token")
    var fcm_token: String? = null
)

data class GoogleLoginRequest(
    @SerializedName("id_token")
    var idToken: String,

    @SerializedName("fcm_token")
    var fcmToken: String? = null
)
