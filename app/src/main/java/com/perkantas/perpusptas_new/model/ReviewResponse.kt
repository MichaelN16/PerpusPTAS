package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName

data class ReviewResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: ReviewData?
) {
    data class ReviewData(
        @SerializedName("average_rating")
        val averageRating: Float,

        @SerializedName("total_reviews")
        val totalReviews: Int,

        @SerializedName("distribution")
        val distribution: Map<String, Int>,

        @SerializedName("reviews")
        val reviews: List<ReviewItem>
    )

    data class ReviewItem(
        @SerializedName("id")
        val id: Int,

        @SerializedName("user_id")
        val userId: Int,

        @SerializedName("user_name")
        val userName: String,

        @SerializedName("rating")
        val rating: Int,

        @SerializedName("review")
        val review: String?,

        @SerializedName("created_at")
        val createdAt: String
    )
}
