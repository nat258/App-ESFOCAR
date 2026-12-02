package com.example.proyecto_esfocar.data.repository

import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.local.UsuarioDao
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.AuthApi
import com.example.proyecto_esfocar.data.remote.api.UsuarioApi
import com.example.proyecto_esfocar.data.remote.dto.LoginRequestDTO
import com.example.proyecto_esfocar.data.remote.dto.PerfilUpdateDTO
import com.example.proyecto_esfocar.data.remote.dto.RegistroUsuarioDTO
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import com.example.proyecto_esfocar.model.Usuario
import java.io.IOException

// Repositorio para gestionar autenticacion, perfil y usuarios entre ms-usuarios y Room
class UsuarioRepository(
    private val usuarioDao: UsuarioDao,
    private val tokenManager: TokenManager? = null
) {

    private val authApi: AuthApi by lazy {
        RetrofitClient.usuarios.create(AuthApi::class.java)
    }

    private val usuarioApi: UsuarioApi by lazy {
        RetrofitClient.usuarios.create(UsuarioApi::class.java)
    }

    // Convertir UsuarioDTO del backend a la entidad local Usuario sin contrasena
    private fun convertirDTOaUsuario(dto: UsuarioDTO): Usuario {
        val partesNombre = listOfNotNull(
            dto.primerNombre,
            dto.segundoNombre,
            dto.primerApellido,
            dto.segundoApellido
        ).filter { it.isNotBlank() }

        val nombreCompleto = if (partesNombre.isNotEmpty()) {
            partesNombre.joinToString(" ")
        } else {
            "Estudiante"
        }

        return Usuario(
            id = dto.idUsuario?.toInt() ?: 0,
            nombre = nombreCompleto,
            email = dto.correo ?: "",
            password = "", // No guardar contrasena en texto plano en Room
            rol = dto.rol ?: "Estudiante",
            telefono = dto.telefono ?: "",
            rut = dto.run ?: "",
            fechaNacimiento = dto.fechaNacimiento ?: "",
            direccion = dto.direccion ?: "",
            fotoPerfil = dto.fotoPerfilUrl ?: ""
        )
    }

    // Registro remoto en ms-usuarios
    suspend fun registrarUsuarioRemoto(registroDTO: RegistroUsuarioDTO): Result<Usuario> {
        return try {
            val response = authApi.registrarUsuario(registroDTO)

            if (response.isSuccessful) {
                val usuarioDTO = response.body()
                if (usuarioDTO != null) {
                    val usuarioLocal = convertirDTOaUsuario(usuarioDTO)
                    val idInsertado = usuarioDao.insertarUsuario(usuarioLocal)
                    val usuarioFinal = if (usuarioLocal.id == 0) {
                        usuarioLocal.copy(id = idInsertado.toInt())
                    } else {
                        usuarioLocal
                    }
                    Result.success(usuarioFinal)
                } else {
                    Result.failure(Exception("Respuesta vacia del servidor"))
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: ""
                val mensajeError = when (response.code()) {
                    400 -> if (errorBody.isNotBlank()) "Error 400: $errorBody" else "Datos invalidos para el registro"
                    409 -> "El correo o RUT ya se encuentran registrados"
                    500 -> "Error interno del servidor. Intente mas tarde"
                    else -> "Error al registrar usuario (HTTP ${response.code()})"
                }
                Result.failure(Exception(mensajeError))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion: no se pudo conectar con ms-usuarios"))
        } catch (e: Exception) {
            Result.failure(Exception("Ocurrio un error inesperado al registrar"))
        }
    }

    // Inicio de sesion remoto en ms-usuarios con JWT
    suspend fun loginRemoto(correo: String, pass: String): Result<Usuario> {
        return try {
            val response = authApi.login(LoginRequestDTO(correo, pass))

            if (response.isSuccessful) {
                val authDTO = response.body()
                val token = authDTO?.token
                val usuarioDTO = authDTO?.usuario

                if (!token.isNullOrBlank() && usuarioDTO != null) {
                    val usuarioLocal = convertirDTOaUsuario(usuarioDTO)

                    // Guardar token y sesion de forma segura
                    tokenManager?.guardarSesion(
                        token = token,
                        id = usuarioDTO.idUsuario ?: -1L,
                        email = usuarioDTO.correo ?: correo,
                        rol = usuarioDTO.rol ?: "Estudiante",
                        nombre = usuarioLocal.nombre
                    )

                    // Guardar copia local en Room
                    val idInsertado = usuarioDao.insertarUsuario(usuarioLocal)
                    val usuarioFinal = if (usuarioLocal.id == 0) {
                        usuarioLocal.copy(id = idInsertado.toInt())
                    } else {
                        usuarioLocal
                    }

                    Result.success(usuarioFinal)
                } else {
                    Result.failure(Exception("Respuesta invalida del servidor de autenticacion"))
                }
            } else {
                val mensajeError = when (response.code()) {
                    401, 403 -> "Credenciales incorrectas o usuario no registrado"
                    500 -> "Error interno del servidor"
                    else -> "Error al iniciar sesion (HTTP ${response.code()})"
                }
                Result.failure(Exception(mensajeError))
            }
        } catch (e: IOException) {
            // Intentar login local en Room si no hay conexion
            val usuarioLocal = usuarioDao.login(correo, pass)
            if (usuarioLocal != null) {
                Result.success(usuarioLocal)
            } else {
                Result.failure(Exception("Error de conexion: no se pudo contactar al servidor"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Ocurrio un error al iniciar sesion"))
        }
    }

    // Consultar perfil de usuario autenticado desde ms-usuarios
    suspend fun obtenerPerfilRemoto(): Result<Usuario> {
        return try {
            val response = usuarioApi.obtenerPerfil()
            if (response.isSuccessful) {
                val usuarioDTO = response.body()
                if (usuarioDTO != null) {
                    val usuarioLocal = convertirDTOaUsuario(usuarioDTO)
                    usuarioDao.insertarUsuario(usuarioLocal)
                    Result.success(usuarioLocal)
                } else {
                    Result.failure(Exception("Perfil no encontrado"))
                }
            } else {
                Result.failure(Exception("Error al obtener perfil (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Actualizar perfil de usuario en ms-usuarios
    suspend fun actualizarPerfilRemoto(perfilDTO: PerfilUpdateDTO): Result<Usuario> {
        return try {
            val response = usuarioApi.actualizarPerfil(perfilDTO)
            if (response.isSuccessful) {
                val usuarioDTO = response.body()
                if (usuarioDTO != null) {
                    val usuarioLocal = convertirDTOaUsuario(usuarioDTO)
                    usuarioDao.actualizarUsuario(usuarioLocal)
                    Result.success(usuarioLocal)
                } else {
                    Result.failure(Exception("Respuesta vacia al actualizar perfil"))
                }
            } else {
                Result.failure(Exception("Error al actualizar perfil (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtener todos los usuarios registrados (para rol Administrador)
    suspend fun obtenerTodosLosUsuariosRemotos(): Result<List<Usuario>> {
        return try {
            val response = usuarioApi.obtenerTodosLosUsuarios()
            if (response.isSuccessful) {
                val listaDTO = response.body() ?: emptyList()
                val listaUsuarios = listaDTO.map { convertirDTOaUsuario(it) }
                listaUsuarios.forEach { usuarioDao.insertarUsuario(it) }
                Result.success(listaUsuarios)
            } else {
                val listaLocal = usuarioDao.obtenerTodosLosUsuarios()
                Result.success(listaLocal)
            }
        } catch (e: Exception) {
            val listaLocal = usuarioDao.obtenerTodosLosUsuarios()
            Result.success(listaLocal)
        }
    }

    // Eliminar usuario por ID en ms-usuarios
    suspend fun eliminarUsuarioRemoto(id: Long): Result<Boolean> {
        return try {
            val response = usuarioApi.eliminarUsuarioPorId(id)
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                Result.failure(Exception("Error al eliminar usuario (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Metodos locales de compatibilidad con Room
    suspend fun registrarUsuario(usuario: Usuario): Long = usuarioDao.insertarUsuario(usuario)
    suspend fun login(email: String, password: String): Usuario? = usuarioDao.login(email, password)
    suspend fun existeEmail(email: String): Boolean = usuarioDao.obtenerUsuarioPorEmail(email) != null
    suspend fun actualizarUsuario(usuario: Usuario): Int = usuarioDao.actualizarUsuario(usuario)

    suspend fun eliminarUsuario(usuario: Usuario): Int {
        if (usuario.rol == "Administrador") return 0
        return usuarioDao.eliminarUsuario(usuario)
    }

    suspend fun crearAdministradorDemo() {
        val email = "admin@esfocar.cl"
        if (usuarioDao.obtenerUsuarioPorEmail(email) == null) {
            val administrador = Usuario(
                nombre = "Administrador",
                email = email,
                password = "Admin123",
                rol = "Administrador"
            )
            usuarioDao.insertarUsuario(administrador)
        }
    }

    suspend fun obtenerTodosLosUsuarios(): List<Usuario> = usuarioDao.obtenerTodosLosUsuarios()
}
