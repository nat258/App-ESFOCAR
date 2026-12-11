package com.example.proyecto_esfocar.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// Entidad para almacenar la cola local de respuestas pendientes de sincronizacion
@Entity(tableName = "respuestas_pendientes")
data class RespuestaPendiente(
    @PrimaryKey(autoGenerate = true)
    val idLocal: Long = 0,
    val idIntento: Int,
    val idPregunta: Int,
    val idAlternativa: Int,
    val idUsuario: Long,
    val fechaRespuesta: Long = System.currentTimeMillis(),
    val estadoSincronizacion: String = "PENDIENTE" // "PENDIENTE", "SINCRONIZANDO", "ERROR_CONFLICTO"
)
