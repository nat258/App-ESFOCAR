package com.example.proyecto_esfocar.data.remote

import com.example.proyecto_esfocar.data.local.TokenManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Singleton para crear y gestionar clientes Retrofit conectados a los microservicios en Render (HTTPS)
object RetrofitClient {

    private const val BASE_URL_USUARIOS = "https://ms-usuarios-50y7.onrender.com/"
    private const val BASE_URL_DOCUMENTOS = "https://api-esfocar-uwrh.onrender.com/"
    private const val BASE_URL_EVALUACIONES = "https://ms-evaluaciones.onrender.com/"

    private var tokenManager: TokenManager? = null

    // Inicializar TokenManager para inyeccion de token JWT en llamadas protegidas
    fun inicializar(tokenMgr: TokenManager) {
        tokenManager = tokenMgr
    }

    // Configurar OkHttpClient con timeouts de 45s para soportar el inicio en frio (Cold Start) de Render
    private fun crearOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .connectTimeout(45, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    // Configuracion comun de Retrofit
    private fun crearRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(crearOkHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    // Instancia Retrofit para ms-usuarios
    val usuarios: Retrofit by lazy {
        crearRetrofit(BASE_URL_USUARIOS)
    }

    // Instancia Retrofit para ms-documentos
    val documentos: Retrofit by lazy {
        crearRetrofit(BASE_URL_DOCUMENTOS)
    }

    // Instancia Retrofit para ms-evaluaciones
    val evaluaciones: Retrofit by lazy {
        crearRetrofit(BASE_URL_EVALUACIONES)
    }
}
