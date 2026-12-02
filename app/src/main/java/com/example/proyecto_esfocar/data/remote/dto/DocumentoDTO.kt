package com.example.proyecto_esfocar.data.remote.dto

// DTO que representa un documento devuelto por el microservicio ms-documentos
data class DocumentoDTO(
    val idDocumento: Long? = null,
    val titulo: String? = null,
    val descripcion: String? = null,
    val categoria: String? = null,
    val fechaSubida: String? = null,
    val urlArchivo: String? = null,
    val idUsuarioCreador: Long? = null
)
