package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName

data class DeleteReviewResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String
)
