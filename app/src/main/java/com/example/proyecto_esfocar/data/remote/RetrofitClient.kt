package com.example.proyecto_esfocar.data.remote

import com.example.proyecto_esfocar.data.local.TokenManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Singleton para crear y gestionar clientes Retrofit conectados a los microservicios
object RetrofitClient {

    private const val BASE_URL_USUARIOS = "http://10.0.2.2:8080/"
    private const val BASE_URL_DOCUMENTOS = "http://10.0.2.2:8081/"
    private const val BASE_URL_EVALUACIONES = "http://10.0.2.2:8082/"

    private var tokenManager: TokenManager? = null

    // Inicializar TokenManager para inyeccion de token JWT en llamadas protegidas
    fun inicializar(tokenMgr: TokenManager) {
        tokenManager = tokenMgr
    }

    // Configurar OkHttpClient con timeouts de 15s y AuthInterceptor
    private fun crearOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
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
