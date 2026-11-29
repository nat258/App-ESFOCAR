
package com.example.proyecto_esfocar.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // Direccion del microservicio de usuarios
    private const val BASE_URL_USUARIOS =
        "http://10.0.2.2:8080/"

    // Direccion del microservicio de documentos
    private const val BASE_URL_DOCUMENTOS =
        "http://10.0.2.2:8081/"

    // Configuracion comun de Retrofit
    private fun crearRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    // Conexion con ms-usuarios
    val usuarios: Retrofit by lazy {
        crearRetrofit(BASE_URL_USUARIOS)
    }

    // Conexion con ms-documentos
    val documentos: Retrofit by lazy {
        crearRetrofit(BASE_URL_DOCUMENTOS)
    }
}
