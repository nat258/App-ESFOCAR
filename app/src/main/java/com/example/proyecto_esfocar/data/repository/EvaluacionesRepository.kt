package com.example.proyecto_esfocar.data.repository

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.proyecto_esfocar.data.local.PreguntaCacheDao
import com.example.proyecto_esfocar.data.local.RespuestaPendienteDao
import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.EvaluacionesApi
import com.example.proyecto_esfocar.data.remote.dto.*
import com.example.proyecto_esfocar.data.worker.SincronizacionEvaluacionesWorker
import com.example.proyecto_esfocar.model.PreguntaCacheEntity
import com.example.proyecto_esfocar.model.RespuestaPendiente
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException

// Repositorio para gestionar solicitudes a ms-evaluaciones con soporte hibrido offline
class EvaluacionesRepository(
    private val respuestaPendienteDao: RespuestaPendienteDao? = null,
    private val preguntaCacheDao: PreguntaCacheDao? = null,
    private val tokenManager: TokenManager? = null,
    private val context: Context? = null
) {

    private val api: EvaluacionesApi by lazy {
        RetrofitClient.evaluaciones.create(EvaluacionesApi::class.java)
    }

    // Flujo para observar respuestas pendientes de sincronizacion para el usuario activo
    fun obtenerPendientesFlow(): Flow<List<RespuestaPendiente>> {
        val idUser = tokenManager?.obtenerUserId() ?: -1L
        if (idUser <= 0) return flowOf(emptyList())
        return respuestaPendienteDao?.obtenerPendientesFlow(idUser) ?: flowOf(emptyList())
    }

    private inline fun <T> safeApiCall(call: () -> Response<T>): Result<T> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Result.success(body)
                } else {
                    @Suppress("UNCHECKED_CAST")
                    Result.success(Unit as T)
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""
                logDiagnosticError(response, errorBody)
                val msg = when (code) {
                    400 -> if (errorBody.isNotBlank()) "Solicitud incorrecta: $errorBody" else "Solicitud incorrecta (HTTP 400)"
                    401 -> "Sesion invalida o vencida. Inicie sesion nuevamente (HTTP 401)"
                    403 -> "Acceso denegado: No posee permisos para realizar esta accion (HTTP 403)"
                    404 -> if (errorBody.isNotBlank()) "Recurso no encontrado: $errorBody" else "Recurso no encontrado (HTTP 404)"
                    409 -> if (errorBody.isNotBlank()) "Conflicto: $errorBody" else "Conflicto o intento ya finalizado (HTTP 409)"
                    500 -> "Error interno del servidor de evaluaciones (HTTP 500)"
                    503 -> "Servicio de evaluaciones no disponible (HTTP 503)"
                    else -> "Error en servidor (HTTP $code): $errorBody"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion con ms-evaluaciones: ${e.message}", e))
        } catch (e: Exception) {
            Result.failure(Exception("Error inesperado: ${e.message}", e))
        }
    }

    private fun logDiagnosticError(response: Response<*>, errorBody: String) {
        val request = response.raw().request
        if (request.url.port != EVALUACIONES_PORT) return

        val errorJson = try {
            JsonParser.parseString(errorBody)
                .takeIf { it.isJsonObject }
                ?.asJsonObject
        } catch (_: RuntimeException) {
            null
        }
        val error = errorJson?.get("error")
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString
            .orEmpty()
        val message = errorJson?.get("message")
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString
            .orEmpty()

        Log.w(
            DIAGNOSTIC_TAG,
            "status=${response.code()} " +
                "error=${sanitizeDiagnosticValue(error)} " +
                "message=${sanitizeDiagnosticValue(message)} " +
                "path=${diagnosticPath(request.url.encodedPath)}"
        )
    }

    private fun sanitizeDiagnosticValue(value: String): String =
        value
            .replace(Regex("[\\r\\n\\t]"), " ")
            .replace(
                Regex("""(?i)\bBearer\s+[^\s,;]+"""),
                "Bearer [REDACTED]"
            )
            .replace(
                Regex("""\beyJ[A-Za-z0-9_-]*\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\b"""),
                "[REDACTED]"
            )
            .replace(
                Regex("""(?i)[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}"""),
                "[EMAIL]"
            )
            .replace(
                Regex("""(?i)\b(password|secret|token|authorization|cookie)\s*[:=]\s*[^,\s;]+"""),
                "$1=[REDACTED]"
            )
            .replace(Regex("""\b\d{7,}\b"""), "[NUMBER]")
            .take(MAX_DIAGNOSTIC_FIELD_LENGTH)

    private fun diagnosticPath(path: String): String =
        path.split('/').joinToString("/") { segment ->
            when {
                segment.isEmpty() -> ""
                segment.all(Char::isDigit) -> "{id}"
                else -> segment.filterNot(Character::isISOControl)
            }
        }.take(MAX_DIAGNOSTIC_PATH_LENGTH)

    private companion object {
        const val DIAGNOSTIC_TAG = "ESFOCAR_HTTP_DIAGNOSTICO"
        const val EVALUACIONES_PORT = 8082
        const val MAX_DIAGNOSTIC_FIELD_LENGTH = 160
        const val MAX_DIAGNOSTIC_PATH_LENGTH = 200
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
        val idUser = tokenManager?.obtenerUserId() ?: -1L
        val resRemoto = safeApiCall { api.obtenerPreguntasIntento(idIntento) }

        if (resRemoto.isSuccess) {
            val listaRemota = resRemoto.getOrDefault(emptyList())
            if (listaRemota.isNotEmpty() && idUser > 0 && preguntaCacheDao != null) {
                try {
                    val gson = Gson()
                    val entities = listaRemota.map { preg ->
                        PreguntaCacheEntity(
                            keyComposite = "${idUser}_${idIntento}_${preg.idPregunta}",
                            idIntento = idIntento,
                            idPregunta = preg.idPregunta,
                            idUsuario = idUser,
                            enunciado = preg.enunciado ?: "",
                            orden = preg.orden,
                            respondida = preg.respondida,
                            idAlternativaSeleccionada = preg.idAlternativaSeleccionada,
                            idAlternativaCorrecta = preg.idAlternativaCorrecta,
                            esCorrecta = preg.esCorrecta,
                            retroalimentacion = preg.retroalimentacion,
                            jsonAlternativas = gson.toJson(preg.alternativas)
                        )
                    }
                    preguntaCacheDao.guardarPreguntas(entities)
                } catch (_: Exception) { }
            }
            resRemoto
        } else {
            if (idUser > 0 && preguntaCacheDao != null) {
                try {
                    val cachedEntities = preguntaCacheDao.obtenerPreguntasCache(idIntento, idUser)
                    if (cachedEntities.isNotEmpty()) {
                        val gson = Gson()
                        val pendientesLocales = respuestaPendienteDao?.obtenerPorIntento(idUser, idIntento) ?: emptyList()
                        val pendientesMap = pendientesLocales.associateBy { it.idPregunta }

                        val listaCache = cachedEntities.map { entity ->
                            val typeToken = object : TypeToken<List<AlternativaPublicaDTO>>() {}.type
                            val alternativasList: List<AlternativaPublicaDTO> = try {
                                gson.fromJson(entity.jsonAlternativas, typeToken) ?: emptyList()
                            } catch (_: Exception) {
                                emptyList()
                            }

                            val respuestaLocal = pendientesMap[entity.idPregunta]
                            val estaRespondida = entity.respondida || respuestaLocal != null
                            val altSeleccionada = respuestaLocal?.idAlternativa ?: entity.idAlternativaSeleccionada

                            PreguntaIntentoDTO(
                                idPregunta = entity.idPregunta,
                                enunciado = entity.enunciado,
                                orden = entity.orden,
                                alternativas = alternativasList,
                                idAlternativaSeleccionada = altSeleccionada,
                                respondida = estaRespondida,
                                esCorrecta = entity.esCorrecta,
                                idAlternativaCorrecta = entity.idAlternativaCorrecta,
                                textoAlternativaCorrecta = null,
                                retroalimentacion = entity.retroalimentacion
                            )
                        }
                        return@withContext Result.success(listaCache)
                    }
                } catch (_: Exception) { }
            }
            resRemoto
        }
    }

    suspend fun responderPregunta(idIntento: Int, idPregunta: Int, idAlternativa: Int): Result<RespuestaResponseDTO> = withContext(Dispatchers.IO) {
        val idUser = tokenManager?.obtenerUserId() ?: -1L
        val resRemoto = safeApiCall { api.responderPregunta(idIntento, RespuestaRequestDTO(idPregunta, idAlternativa)) }

        if (resRemoto.isSuccess) {
            if (idUser > 0 && preguntaCacheDao != null) {
                try {
                    preguntaCacheDao.marcarRespondidaLocal(idIntento, idPregunta, idAlternativa, idUser)
                } catch (_: Exception) { }
            }
            resRemoto
        } else {
            val errMessage = resRemoto.exceptionOrNull()?.message ?: ""
            if ((errMessage.contains("conexion", ignoreCase = true) || errMessage.contains("host", ignoreCase = true)) &&
                idUser > 0 && respuestaPendienteDao != null
            ) {
                try {
                    // 1. Eliminar seleccion previa local para la misma pregunta
                    respuestaPendienteDao.eliminarPorPregunta(idUser, idIntento, idPregunta)

                    // 2. Insertar nueva respuesta pendiente vinculada al idUsuario e idIntento
                    respuestaPendienteDao.insertarRespuesta(
                        RespuestaPendiente(
                            idIntento = idIntento,
                            idPregunta = idPregunta,
                            idAlternativa = idAlternativa,
                            idUsuario = idUser
                        )
                    )

                    // 3. Actualizar la cache de la pregunta
                    preguntaCacheDao?.marcarRespondidaLocal(idIntento, idPregunta, idAlternativa, idUser)

                    // 4. Programar WorkManager para sincronizacion automatica al recuperar red
                    if (context != null) {
                        try {
                            val constraints = Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build()

                            val workRequest = OneTimeWorkRequestBuilder<SincronizacionEvaluacionesWorker>()
                                .setConstraints(constraints)
                                .build()

                            WorkManager.getInstance(context).enqueueUniqueWork(
                                "sincronizar_evaluaciones",
                                ExistingWorkPolicy.APPEND_OR_REPLACE,
                                workRequest
                            )
                        } catch (_: Exception) { }
                    }

                    return@withContext Result.success(
                        RespuestaResponseDTO(
                            idPregunta = idPregunta,
                            idAlternativaSeleccionada = idAlternativa,
                            esCorrecta = false,
                            idAlternativaCorrecta = 0,
                            textoAlternativaCorrecta = null,
                            retroalimentacion = "Respuesta guardada sin conexión. Se sincronizará automáticamente al conectar.",
                            respondidas = 0,
                            totalPreguntas = 0
                        )
                    )
                } catch (_: Exception) { }
            }
            resRemoto
        }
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
