package com.example.proyecto_esfocar.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// Entidad para almacenar en cache local de Room las preguntas y alternativas cargadas
@Entity(tableName = "preguntas_cache")
data class PreguntaCacheEntity(
    @PrimaryKey
    val keyComposite: String, // "${idUsuario}_${idIntento}_${idPregunta}"
    val idIntento: Int,
    val idPregunta: Int,
    val idUsuario: Long,
    val enunciado: String,
    val orden: Int,
    val respondida: Boolean,
    val idAlternativaSeleccionada: Int?,
    val idAlternativaCorrecta: Int?,
    val esCorrecta: Boolean?,
    val retroalimentacion: String?,
    val jsonAlternativas: String // Cadena JSON formateada con Gson para la lista de alternativas
)
