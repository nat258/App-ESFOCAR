package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.data.remote.AuthInterceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthInterceptorTest {

    @Test
    fun loginNoAdjuntaJwtExistente() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(401))
            val client = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor { "jwt-antiguo" })
                .build()

            client.newCall(
                Request.Builder()
                    .url(server.url("/api/auth/login"))
                    .post(ByteArray(0).toRequestBody())
                    .build()
            ).execute().use { }

            val request = server.takeRequest()
            assertNull(request.getHeader("Authorization"))
        }
    }

    @Test
    fun endpointProtegidoAdjuntaJwtExistente() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200))
            val client = OkHttpClient.Builder()
                .addInterceptor(AuthInterceptor { "jwt-antiguo" })
                .build()

            client.newCall(
                Request.Builder()
                    .url(server.url("/api/usuarios/perfil"))
                    .get()
                    .build()
            ).execute().use { }

            val request = server.takeRequest()
            assertEquals("Bearer jwt-antiguo", request.getHeader("Authorization"))
        }
    }
}
