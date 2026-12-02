package com.example.proyecto_esfocar.data.remote.dto

// DTO para la creacion de un nuevo documento en ms-documentos
data class DocumentoCreateDTO(
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val urlArchivo: String,
    val idUsuarioCreador: Long? = null
)
