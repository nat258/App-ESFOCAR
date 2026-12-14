package com.example.proyecto_esfocar.data.remote.dto

import com.google.gson.annotations.SerializedName

// DTO para solicitar la actualización del rol de un usuario en ms-usuarios
data class CambiarRolDTO(
    @SerializedName("rol")
    val rol: String
)
