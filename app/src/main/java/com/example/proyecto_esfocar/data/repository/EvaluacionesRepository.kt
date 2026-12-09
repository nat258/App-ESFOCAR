package com.example.proyecto_esfocar.data.repository

import android.util.Log
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.EvaluacionesApi
import com.example.proyecto_esfocar.data.remote.dto.*
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException

// Repositorio para gestionar solicitudes a ms-evaluaciones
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
