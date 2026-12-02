package com.example.proyecto_esfocar.data.remote.dto

// DTO de respuesta del backend tras un login o registro exitoso con token JWT
data class AuthResponseDTO(
    val token: String? = null,
    val tipoToken: String? = "Bearer",
    val usuario: UsuarioDTO? = null
)
