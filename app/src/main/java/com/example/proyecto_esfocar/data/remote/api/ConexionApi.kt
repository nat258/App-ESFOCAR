package com.example.proyecto_esfocar.data.remote.api

import com.example.proyecto_esfocar.data.remote.dto.ConexionDTO
import retrofit2.http.GET

interface ConexionApi {

    @GET("api/conexion")
    suspend fun verificarConexion(): ConexionDTO
}