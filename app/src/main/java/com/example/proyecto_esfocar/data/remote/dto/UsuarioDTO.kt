package com.example.proyecto_esfocar.data.remote.dto

// DTO para recibir la respuesta del backend tras registrar o consultar un usuario
data class UsuarioDTO(
    val idUsuario: Long? = null,
    val run: String? = null,
    val primerNombre: String? = null,
    val segundoNombre: String? = null,
    val primerApellido: String? = null,
    val segundoApellido: String? = null,
    val correo: String? = null,
    val telefono: String? = null,
    val fechaNacimiento: String? = null,
    val direccion: String? = null,
    val fotoPerfilUrl: String? = null,
    val rol: String? = null,
    val activo: Boolean? = null,
    val fechaRegistro: String? = null,
    val fechaActualizacion: String? = null
)
