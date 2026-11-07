package com.perkantas.perpusptas_new.model

import com.google.gson.annotations.SerializedName

data class SectionResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: ArrayList<DataSection>
) {
    data class DataSection(
        @SerializedName("id")
        val id: Int,

        @SerializedName("name")
        val name: String,

        @SerializedName("books")
        val books: ArrayList<BookResponse.DataBook>
    )
}