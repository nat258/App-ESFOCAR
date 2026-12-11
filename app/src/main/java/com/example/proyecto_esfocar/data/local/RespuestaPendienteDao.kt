package com.example.proyecto_esfocar.data.local

import androidx.room.*
import com.example.proyecto_esfocar.model.RespuestaPendiente
import kotlinx.coroutines.flow.Flow

@Dao
interface RespuestaPendienteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRespuesta(respuesta: RespuestaPendiente): Long

    @Query("SELECT * FROM respuestas_pendientes WHERE idUsuario = :idUser ORDER BY fechaRespuesta ASC")
    fun obtenerPendientesFlow(idUser: Long): Flow<List<RespuestaPendiente>>

    @Query("SELECT * FROM respuestas_pendientes WHERE idUsuario = :idUser ORDER BY fechaRespuesta ASC")
    suspend fun obtenerPendientesPorUsuario(idUser: Long): List<RespuestaPendiente>

    @Query("SELECT * FROM respuestas_pendientes WHERE idUsuario = :idUser AND idIntento = :idIntento")
    suspend fun obtenerPorIntento(idUser: Long, idIntento: Int): List<RespuestaPendiente>

    @Query("DELETE FROM respuestas_pendientes WHERE idUsuario = :idUser AND idIntento = :idIntento AND idPregunta = :idPregunta")
    suspend fun eliminarPorPregunta(idUser: Long, idIntento: Int, idPregunta: Int)

    @Query("DELETE FROM respuestas_pendientes WHERE idLocal = :idLocal")
    suspend fun eliminarPorIdLocal(idLocal: Long)

    @Query("UPDATE respuestas_pendientes SET estadoSincronizacion = :nuevoEstado WHERE idLocal = :idLocal")
    suspend fun actualizarEstadoSincronizacion(idLocal: Long, nuevoEstado: String)

    @Query("UPDATE respuestas_pendientes SET estadoSincronizacion = 'PENDIENTE' WHERE idUsuario = :idUser AND estadoSincronizacion = 'SINCRONIZANDO'")
    suspend fun resetearEstadosEnVuelo(idUser: Long)

    @Query("DELETE FROM respuestas_pendientes WHERE idUsuario = :idUser")
    suspend fun limpiarPendientesUsuario(idUser: Long)
}
