package com.example.proyecto_esfocar.data.remote.api

import com.example.proyecto_esfocar.data.remote.dto.PerfilUpdateDTO
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

// Interfaz de Retrofit para gestion de usuarios y perfiles en ms-usuarios
interface UsuarioApi {

    @GET("api/usuarios/perfil")
    suspend fun obtenerPerfil(): Response<UsuarioDTO>

    @PUT("api/usuarios/perfil")
    suspend fun actualizarPerfil(@Body perfilDTO: PerfilUpdateDTO): Response<UsuarioDTO>

    @GET("api/usuarios")
    suspend fun obtenerTodosLosUsuarios(): Response<List<UsuarioDTO>>

    @GET("api/usuarios/{id}")
    suspend fun obtenerUsuarioPorId(@Path("id") id: Long): Response<UsuarioDTO>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuarioPorId(
        @Path("id") id: Long,
        @Body usuarioDTO: UsuarioDTO
    ): Response<UsuarioDTO>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuarioPorId(@Path("id") id: Long): Response<Void>
}
