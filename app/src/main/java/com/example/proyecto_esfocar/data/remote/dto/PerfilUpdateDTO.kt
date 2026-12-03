package com.example.proyecto_esfocar.data.remote.dto

// DTO para actualizar los datos personales del usuario logueado en ms-usuarios
data class PerfilUpdateDTO(
    val primerNombre: String? = null,
    val segundoNombre: String? = null,
    val primerApellido: String? = null,
    val segundoApellido: String? = null,
    val correo: String? = null,
    val telefono: String? = null,
    val fechaNacimiento: String? = null,
    val direccion: String? = null,
    val fotoPerfilUrl: String? = null
)
