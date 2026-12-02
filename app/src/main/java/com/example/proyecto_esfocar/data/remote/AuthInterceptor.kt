package com.example.proyecto_esfocar.data.remote

import com.example.proyecto_esfocar.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

// Interceptor de OkHttp para inyectar automaticamente el Bearer Token en peticiones protegidas
class AuthInterceptor(private val tokenManager: TokenManager?) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val requestOriginal = chain.request()
        val url = requestOriginal.url.toString()

        val requestBuilder = requestOriginal.newBuilder()

        // Adjuntar token si existe y la peticion no es publica (login o registro)
        val token = tokenManager?.obtenerToken()
        if (!token.isNullOrBlank() && !url.contains("/api/auth/")) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(requestBuilder.build())
    }
}
