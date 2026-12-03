package com.example.proyecto_esfocar.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DocumentoDTO(
    @SerializedName("idDocumento")
    val idDocumento: Int? = null,

    @SerializedName("titulo")
    val titulo: String? = null,

    @SerializedName("descripcion")
    val descripcion: String? = null,

    @SerializedName("url")
    val url: String? = null,

    @SerializedName("idCategoria")
    val idCategoria: Int? = null,

    @SerializedName("nombreCategoria")
    val nombreCategoria: String? = null,

    @SerializedName("idUsuarioCreador")
    val idUsuarioCreador: Int? = null,

    @SerializedName("fechaSubida")
    val fechaSubida: String? = null,

    @SerializedName("fechaActualizacion")
    val fechaActualizacion: String? = null,

    @SerializedName("activo")
    val activo: Boolean? = null
)