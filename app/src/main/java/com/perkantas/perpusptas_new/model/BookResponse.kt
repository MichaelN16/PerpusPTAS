package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class BookResponse(
    @SerializedName("success")
    val success: com.google.gson.JsonElement,

    @SerializedName("message")
    val message: String,

    @SerializedName("pagination")
    val pagination: Pagination,

    @SerializedName("data")
    val dataBook: ArrayList<DataBook>
) {
    data class DataBook (
        @SerializedName("id")
        var id: Int,

        @SerializedName("book_code")
        var bookCode: String,

        @SerializedName("book_title")
        var bookTitle: String,

        @SerializedName("author")
        var author: String,

        @SerializedName("category")
        var category: String,

        @SerializedName("publisher")
        var publisher: String,

        @SerializedName("stock")
        var stock: Int,

        @SerializedName("book_cover")
        var bookCover: String,

        @SerializedName("book_desc")
        var bookDesc: String,

        @SerializedName("average_rating")
        var averageRating: Float = 0f,

        @SerializedName("rent_count")
        var rentCount: Int = 0,

        //progress bar to load book cover
        var isLoading: Boolean = false
    ) : Serializable

    data class Pagination (
        @SerializedName("page")
        var page: Int,

        @SerializedName("total_pages")
        var totalPages: Int
    ):Serializable
}