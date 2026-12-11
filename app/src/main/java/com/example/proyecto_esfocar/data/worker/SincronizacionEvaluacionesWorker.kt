package com.example.proyecto_esfocar.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.proyecto_esfocar.data.local.EsfocarDatabase
import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.EvaluacionesApi
import com.example.proyecto_esfocar.data.remote.dto.RespuestaRequestDTO
import java.io.IOException

// Worker en segundo plano para sincronizar respuestas pendientes cuando se recupera la conexion
class SincronizacionEvaluacionesWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = EsfocarDatabase.getDatabase(applicationContext)
        val tokenManager = TokenManager(applicationContext)

        val initialUserId = tokenManager.obtenerUserId()
        val initialToken = tokenManager.obtenerToken()

        // 1. Validar que exista una sesion activa de usuario
        if (initialUserId <= 0 || initialToken.isNullOrBlank()) {
            return Result.success()
        }

        val respuestaDao = database.respuestaPendienteDao()
        // Resetear cualquier respuesta que haya quedado atascada en "SINCRONIZANDO"
        respuestaDao.resetearEstadosEnVuelo(initialUserId)

        val pendientes = respuestaDao.obtenerPendientesPorUsuario(initialUserId)

        if (pendientes.isEmpty()) {
            return Result.success()
        }

        val api = RetrofitClient.evaluaciones.create(EvaluacionesApi::class.java)
        var huboErrorRed = false

        for (respuesta in pendientes) {
            // Verificacion estricta de seguridad en cada iteracion del bucle:
            // Si la sesion cambio o se cerro a mitad de ejecucion, abortar de inmediato sin enviar datos
            val activeUser = tokenManager.obtenerUserId()
            val activeToken = tokenManager.obtenerToken()

            if (activeUser != respuesta.idUsuario || activeToken.isNullOrBlank()) {
                respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "PENDIENTE")
                break
            }

            val bearerHeader = "Bearer $activeToken"

            try {
                respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "SINCRONIZANDO")

                val response = api.responderPregunta(
                    idIntento = respuesta.idIntento,
                    respuesta = RespuestaRequestDTO(respuesta.idPregunta, respuesta.idAlternativa),
                    authHeader = bearerHeader
                )

                if (response.isSuccessful) {
                    // Confirmado por el servidor: eliminar de la cola local
                    respuestaDao.eliminarPorIdLocal(respuesta.idLocal)
                } else if (response.code() == 409) {
                    // Conflicto 409: verificar si el servidor ya tenia registrada EXACTAMENTE la misma alternativa
                    val resPreguntas = api.obtenerPreguntasIntento(
                        idIntento = respuesta.idIntento,
                        authHeader = bearerHeader
                    )
                    if (resPreguntas.isSuccessful) {
                        val listaPreguntas = resPreguntas.body() ?: emptyList()
                        val pregRegistrada = listaPreguntas.find { it.idPregunta == respuesta.idPregunta }

                        if (pregRegistrada != null && pregRegistrada.respondida && pregRegistrada.idAlternativaSeleccionada == respuesta.idAlternativa) {
                            // El servidor ya tiene registrada la misma respuesta: limpiar de la cola local
                            respuestaDao.eliminarPorIdLocal(respuesta.idLocal)
                        } else {
                            // Si la alternativa difiere o no se pudo verificar con certeza, conservar y marcar conflicto
                            respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "ERROR_CONFLICTO")
                        }
                    } else {
                        respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "ERROR_CONFLICTO")
                    }
                } else if (response.code() in 500..599) {
                    // Error temporal de servidor (500, 502, 503, 504): marcar reintento
                    huboErrorRed = true
                    respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "PENDIENTE")
                } else {
                    // Error permanente (400, 401, 403)
                    respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "ERROR")
                }
            } catch (e: IOException) {
                huboErrorRed = true
                respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "PENDIENTE")
            } catch (e: Exception) {
                respuestaDao.actualizarEstadoSincronizacion(respuesta.idLocal, "ERROR")
            }
        }

        return if (huboErrorRed) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}
