package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName

data class AppVersionResponse(
    @SerializedName("version_code")
    val versionCode: Int,

    @SerializedName("version_name")
    val versionName: String?,

    @SerializedName("changelog")
    val changelog: String?,

    @SerializedName("force_update")
    val forceUpdate: Boolean = false,

    @SerializedName("download_url")
    val downloadUrl: String?
)
