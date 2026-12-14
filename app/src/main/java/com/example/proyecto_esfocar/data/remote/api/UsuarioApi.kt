package com.example.proyecto_esfocar.data.remote.api

import com.example.proyecto_esfocar.data.remote.dto.CambiarRolDTO
import com.example.proyecto_esfocar.data.remote.dto.PerfilUpdateDTO
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT
import retrofit2.http.Path

// Interfaz de Retrofit para gestion de usuarios y perfiles en ms-usuarios
interface UsuarioApi {

    @GET("api/usuarios/perfil")
    suspend fun obtenerPerfil(
        @Header("Authorization") authHeader: String? = null
    ): Response<UsuarioDTO>

    @PUT("api/usuarios/perfil")
    suspend fun actualizarPerfil(
        @Body perfilDTO: PerfilUpdateDTO,
        @Header("Authorization") authHeader: String? = null
    ): Response<UsuarioDTO>

    @GET("api/usuarios")
    suspend fun obtenerTodosLosUsuarios(
        @Header("Authorization") authHeader: String? = null
    ): Response<List<UsuarioDTO>>

    @GET("api/usuarios/{id}")
    suspend fun obtenerUsuarioPorId(
        @Path("id") id: Long,
        @Header("Authorization") authHeader: String? = null
    ): Response<UsuarioDTO>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuarioPorId(
        @Path("id") id: Long,
        @Body usuarioDTO: UsuarioDTO,
        @Header("Authorization") authHeader: String? = null
    ): Response<UsuarioDTO>

    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRolUsuario(
        @Path("id") id: Long,
        @Body cambiarRolDTO: CambiarRolDTO,
        @Header("Authorization") authHeader: String? = null
    ): Response<UsuarioDTO>

    @PUT("api/usuarios/{id}/reactivacion")
    suspend fun reactivarUsuarioPorId(
        @Path("id") id: Long,
        @Header("Authorization") authHeader: String? = null
    ): Response<UsuarioDTO>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuarioPorId(
        @Path("id") id: Long,
        @Header("Authorization") authHeader: String? = null
    ): Response<Void>
}
