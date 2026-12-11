package com.example.proyecto_esfocar.data.local

import androidx.room.*
import com.example.proyecto_esfocar.model.PreguntaCacheEntity

@Dao
interface PreguntaCacheDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarPreguntas(preguntas: List<PreguntaCacheEntity>)

    @Query("SELECT * FROM preguntas_cache WHERE idIntento = :idIntento AND idUsuario = :idUser ORDER BY orden ASC")
    suspend fun obtenerPreguntasCache(idIntento: Int, idUser: Long): List<PreguntaCacheEntity>

    @Query("UPDATE preguntas_cache SET respondida = 1, idAlternativaSeleccionada = :idAlt WHERE idIntento = :idIntento AND idPregunta = :idPregunta AND idUsuario = :idUser")
    suspend fun marcarRespondidaLocal(idIntento: Int, idPregunta: Int, idAlt: Int, idUser: Long)

    @Query("DELETE FROM preguntas_cache WHERE idUsuario = :idUser AND idIntento = :idIntento")
    suspend fun limpiarCacheIntento(idIntento: Int, idUser: Long)
}
