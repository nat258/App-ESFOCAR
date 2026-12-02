package com.example.proyecto_esfocar.data.remote.api

import com.example.proyecto_esfocar.data.remote.dto.DocumentoCreateDTO
import com.example.proyecto_esfocar.data.remote.dto.DocumentoDTO
import com.example.proyecto_esfocar.data.remote.dto.DocumentoUpdateDTO
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Interfaz Retrofit para operaciones CRUD de documentos en ms-documentos
interface DocumentoApi {

    @GET("api/documentos")
    suspend fun obtenerTodosLosDocumentos(): Response<List<DocumentoDTO>>

    @GET("api/documentos/{id}")
    suspend fun obtenerDocumentoPorId(@Path("id") id: Long): Response<DocumentoDTO>

    @POST("api/documentos")
    suspend fun crearDocumento(@Body documentoDTO: DocumentoCreateDTO): Response<DocumentoDTO>

    @PUT("api/documentos/{id}")
    suspend fun actualizarDocumento(
        @Path("id") id: Long,
        @Body documentoDTO: DocumentoUpdateDTO
    ): Response<DocumentoDTO>

    @DELETE("api/documentos/{id}")
    suspend fun eliminarDocumento(@Path("id") id: Long): Response<Void>
}
