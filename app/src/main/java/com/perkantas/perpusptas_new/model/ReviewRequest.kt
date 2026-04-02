package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName

data class ReviewRequest(
    @SerializedName("book_id")
    val bookId: Int,

    @SerializedName("rating")
    val rating: Int,

    @SerializedName("review")
    val review: String?
)
