package com.example.proyecto_esfocar.data.remote.api

import com.example.proyecto_esfocar.data.remote.dto.CategoriaDTO
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Interfaz Retrofit para operaciones CRUD de categorias en ms-documentos
interface CategoriaApi {

    @GET("api/categorias")
    suspend fun obtenerTodasLasCategorias(): Response<List<CategoriaDTO>>

    @GET("api/categorias/{id}")
    suspend fun obtenerCategoriaPorId(@Path("id") id: Long): Response<CategoriaDTO>

    @POST("api/categorias")
    suspend fun crearCategoria(@Body categoriaDTO: CategoriaDTO): Response<CategoriaDTO>

    @PUT("api/categorias/{id}")
    suspend fun actualizarCategoria(
        @Path("id") id: Long,
        @Body categoriaDTO: CategoriaDTO
    ): Response<CategoriaDTO>

    @DELETE("api/categorias/{id}")
    suspend fun eliminarCategoria(@Path("id") id: Long): Response<Void>
}
