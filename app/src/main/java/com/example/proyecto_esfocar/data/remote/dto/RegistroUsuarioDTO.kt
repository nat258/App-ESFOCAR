package com.example.proyecto_esfocar.data.remote.dto

// DTO para enviar la solicitud de registro al microservicio ms-usuarios
data class RegistroUsuarioDTO(
    val run: String,
    val primerNombre: String,
    val segundoNombre: String? = null,
    val primerApellido: String,
    val segundoApellido: String? = null,
    val correo: String,
    val password: String,
    val telefono: String? = null,
    val fechaNacimiento: String? = null,
    val direccion: String? = null
)
