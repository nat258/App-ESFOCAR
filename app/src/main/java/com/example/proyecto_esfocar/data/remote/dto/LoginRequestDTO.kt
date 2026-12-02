package com.example.proyecto_esfocar.data.remote.dto

// DTO para enviar credenciales de inicio de sesion a ms-usuarios
data class LoginRequestDTO(
    val correo: String,
    val password: String
)
