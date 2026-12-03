package com.example.proyecto_esfocar.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DocumentoUpdateDTO(
    @SerializedName("titulo")
    val titulo: String,

    @SerializedName("descripcion")
    val descripcion: String?,

    @SerializedName("url")
    val url: String,

    @SerializedName("idCategoria")
    val idCategoria: Int
)