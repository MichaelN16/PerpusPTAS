package com.perkantas.perpusptas_new.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class DigitalMaterialCategoryResponse(
    @SerializedName("success")
    val success: JsonElement,

    @SerializedName("message")
    val message: String,

    @SerializedName("data")
    val data: ArrayList<String> = arrayListOf()
)
