package com.example.proyecto_esfocar.data.remote.api

import com.example.proyecto_esfocar.data.remote.dto.AuthResponseDTO
import com.example.proyecto_esfocar.data.remote.dto.LoginRequestDTO
import com.example.proyecto_esfocar.data.remote.dto.RegistroUsuarioDTO
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

// Interfaz de Retrofit para endpoints publicos de autenticacion y registro
interface AuthApi {

    @POST("api/auth/registro")
    suspend fun registrarUsuario(@Body registroDTO: RegistroUsuarioDTO): Response<UsuarioDTO>

    @POST("api/auth/login")
    suspend fun login(@Body loginDTO: LoginRequestDTO): Response<AuthResponseDTO>
}
