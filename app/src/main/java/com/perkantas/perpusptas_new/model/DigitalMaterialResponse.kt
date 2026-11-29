package com.perkantas.perpusptas_new.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class DigitalMaterialResponse(
    @SerializedName("success")
    val success: JsonElement,

    @SerializedName("message")
    val message: String,

    @SerializedName("pagination")
    val pagination: Pagination?,

    @SerializedName("data")
    val data: ArrayList<DataMaterial> = arrayListOf()
) {
    data class DataMaterial(
        @SerializedName("id")
        val id: Int,

        @SerializedName("title")
        val title: String,

        @SerializedName("author")
        val author: String? = null,

        @SerializedName("category")
        val category: String? = null,

        @SerializedName("description")
        val description: String? = null,

        @SerializedName("material_url")
        val materialUrl: String? = null,

        @SerializedName("source_type")
        val sourceType: String? = null,

        @SerializedName("cover_url")
        val coverUrl: String? = null,

        @SerializedName("access_count")
        var accessCount: Int = 0
    ) : Serializable

    data class Pagination(
        @SerializedName("page")
        val page: Int,

        @SerializedName("total_pages")
        val totalPages: Int
    ) : Serializable
}
