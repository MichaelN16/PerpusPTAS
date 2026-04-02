package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName

data class MyReviewResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: ReviewResponse.ReviewItem?
)
