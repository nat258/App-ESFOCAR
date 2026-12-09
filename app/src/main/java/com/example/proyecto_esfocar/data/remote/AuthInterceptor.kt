package com.example.proyecto_esfocar.data.remote

import android.util.Log
import com.example.proyecto_esfocar.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import java.time.Instant

// Interceptor de OkHttp para inyectar automaticamente el Bearer Token en peticiones protegidas
class AuthInterceptor(private val tokenManager: TokenManager?) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val requestOriginal = chain.request()
        val url = requestOriginal.url.toString()
        val isEvaluacionesRequest = requestOriginal.url.port == EVALUACIONES_PORT
        val requestTime = if (isEvaluacionesRequest) Instant.now().toString() else null

        val requestBuilder = requestOriginal.newBuilder()

        // Adjuntar token si existe y la peticion no es publica (login o registro)
        val token = tokenManager?.obtenerToken()
        if (!token.isNullOrBlank() && !url.contains("/api/auth/")) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        val response = chain.proceed(requestBuilder.build())
        if (isEvaluacionesRequest) {
            Log.i(
                DIAGNOSTIC_TAG,
                "method=${requestOriginal.method} " +
                    "path=${diagnosticPath(requestOriginal.url.encodedPath)} " +
                    "time=$requestTime status=${response.code}"
            )
        }
        return response
    }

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
        const val MAX_DIAGNOSTIC_PATH_LENGTH = 200
    }
}
