package com.example.proyecto_esfocar.data.remote.dto

// DTO para la edicion de un documento existente en ms-documentos
data class DocumentoUpdateDTO(
    val titulo: String? = null,
    val descripcion: String? = null,
    val categoria: String? = null,
    val urlArchivo: String? = null
)
