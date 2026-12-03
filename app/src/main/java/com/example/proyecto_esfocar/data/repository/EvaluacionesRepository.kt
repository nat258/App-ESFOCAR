package com.example.proyecto_esfocar.data.repository

import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.EvaluacionesApi
import com.example.proyecto_esfocar.data.remote.dto.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException

class EvaluacionesRepository {

    private val api: EvaluacionesApi by lazy {
        RetrofitClient.evaluaciones.create(EvaluacionesApi::class.java)
    }

    private inline fun <T> safeApiCall(call: () -> Response<T>): Result<T> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Result.success(body)
                } else {
                    // Para endpoints que pueden retornar Void o null en cuerpos válidos
                    @Suppress("UNCHECKED_CAST")
                    Result.success(Unit as T)
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""
                val msg = when (code) {
                    400 -> "Solicitud incorrecta (HTTP 400): $errorBody"
                    401 -> "Sesión inválida o vencida (HTTP 401)"
                    403 -> "Acceso denegado (HTTP 403)"
                    404 -> "Recurso no encontrado (HTTP 404)"
                    409 -> "Conflicto o intento ya respondido/finalizado (HTTP 409)"
                    503 -> "Servicio de evaluaciones no disponible (HTTP 503)"
                    else -> "Error en servidor (HTTP $code): $errorBody"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexión con ms-evaluaciones: ${e.message}", e))
        } catch (e: Exception) {
            Result.failure(Exception("Error inesperado: ${e.message}", e))
        }
    }

    suspend fun obtenerEnsayos(): Result<List<EnsayoDTO>> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerEnsayos() }
    }

    suspend fun obtenerEnsayoPorId(id: Int): Result<EnsayoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerEnsayoPorId(id) }
    }

    suspend fun crearIntento(idEnsayo: Int): Result<IntentoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.crearIntento(idEnsayo) }
    }

    suspend fun obtenerIntentoEnProgreso(idEnsayo: Int): Result<IntentoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerIntentoEnProgreso(idEnsayo) }
    }

    suspend fun obtenerIntento(idIntento: Int): Result<IntentoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerIntento(idIntento) }
    }

    suspend fun obtenerPreguntasIntento(idIntento: Int): Result<List<PreguntaIntentoDTO>> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerPreguntasIntento(idIntento) }
    }

    suspend fun responderPregunta(idIntento: Int, idPregunta: Int, idAlternativa: Int): Result<RespuestaResponseDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.responderPregunta(idIntento, RespuestaRequestDTO(idPregunta, idAlternativa)) }
    }

    suspend fun finalizarIntento(idIntento: Int): Result<IntentoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.finalizarIntento(idIntento) }
    }

    suspend fun abandonarIntento(idIntento: Int): Result<IntentoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.abandonarIntento(idIntento) }
    }

    suspend fun obtenerResultado(idIntento: Int): Result<ResultadoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerResultado(idIntento) }
    }

    suspend fun obtenerRevision(idIntento: Int): Result<RevisionCompletaDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerRevision(idIntento) }
    }

    suspend fun obtenerTriviaHoy(): Result<TriviaHoyDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerTriviaHoy() }
    }

    suspend fun iniciarTriviaHoy(): Result<IntentoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.iniciarTriviaHoy() }
    }

    suspend fun obtenerHistorial(): Result<List<HistorialItemDTO>> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerHistorial() }
    }

    suspend fun obtenerProgreso(): Result<ProgresoDTO> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerProgreso() }
    }

    suspend fun obtenerProgresoCategorias(): Result<List<CategoriaProgresoDTO>> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerProgresoCategorias() }
    }

    suspend fun obtenerEvolucion(): Result<List<EvolucionItemDTO>> = withContext(Dispatchers.IO) {
        safeApiCall { api.obtenerEvolucion() }
    }
}
