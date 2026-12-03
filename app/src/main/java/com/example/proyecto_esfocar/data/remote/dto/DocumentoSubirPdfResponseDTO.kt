package com.example.proyecto_esfocar.data.remote.dto

import com.google.gson.annotations.SerializedName

// DTO para recibir la URL pública del PDF devuelta por el backend al subir un archivo
data class DocumentoSubirPdfResponseDTO(
    @SerializedName("url")
    val url: String?
)
