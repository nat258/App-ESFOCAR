package com.example.proyecto_esfocar.data.repository

import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.local.UsuarioDao
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.AuthApi
import com.example.proyecto_esfocar.data.remote.api.UsuarioApi
import com.example.proyecto_esfocar.data.remote.dto.CambiarRolDTO
import com.example.proyecto_esfocar.data.remote.dto.LoginRequestDTO
import com.example.proyecto_esfocar.data.remote.dto.PerfilUpdateDTO
import com.example.proyecto_esfocar.data.remote.dto.RegistroUsuarioDTO
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import com.example.proyecto_esfocar.model.Usuario
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

internal enum class LoginErrorReason {
    INVALID_REQUEST,
    UNAUTHORIZED,
    FORBIDDEN,
    SERVER,
    HTTP,
    TIMEOUT,
    UNKNOWN_HOST,
    CONNECTION,
    NETWORK,
    UNEXPECTED
}

internal class LoginRemoteException(
    val reason: LoginErrorReason,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

// Repositorio para gestionar autenticacion, perfil y usuarios entre ms-usuarios y Room
class UsuarioRepository(
    private val usuarioDao: UsuarioDao,
    private val tokenManager: TokenManager? = null,
    private val authApi: AuthApi =
        RetrofitClient.usuarios.create(AuthApi::class.java),
    private val usuarioApi: UsuarioApi =
        RetrofitClient.usuarios.create(UsuarioApi::class.java)
) {

    private fun obtenerBearerHeader(): String? {
        val token = tokenManager?.obtenerToken()
        return if (!token.isNullOrBlank()) "Bearer $token" else null
    }

    // Convertir fecha de ISO YYYY-MM-DD a formato UI DD/MM/AAAA
    private fun convertirFechaISOaLocal(fechaISO: String?): String {
        if (fechaISO.isNullOrBlank()) return ""
        val partes = fechaISO.split("-")
        return if (partes.size == 3) {
            "${partes[2].padStart(2, '0')}/${partes[1].padStart(2, '0')}/${partes[0]}"
        } else {
            fechaISO
        }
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
            fechaNacimiento = convertirFechaISOaLocal(dto.fechaNacimiento),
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
                val detalle = extraerMensajeApi(response.errorBody()?.string())
                val motivo = when (response.code()) {
                    400 -> LoginErrorReason.INVALID_REQUEST
                    401 -> LoginErrorReason.UNAUTHORIZED
                    403 -> LoginErrorReason.FORBIDDEN
                    500 -> LoginErrorReason.SERVER
                    else -> LoginErrorReason.HTTP
                }
                val mensaje = when (response.code()) {
                    400 -> detalle ?: "Los datos de inicio de sesion no son validos"
                    401 -> detalle ?: "Credenciales incorrectas o usuario no registrado"
                    403 -> detalle ?: "El usuario no tiene permiso para iniciar sesion"
                    500 -> detalle ?: "El servidor de usuarios no pudo procesar el inicio de sesion"
                    else -> detalle
                        ?: "El servidor de usuarios respondio HTTP ${response.code()}"
                }
                Result.failure(LoginRemoteException(motivo, mensaje))
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(
                LoginRemoteException(
                    LoginErrorReason.TIMEOUT,
                    "El servidor de usuarios tardo demasiado en responder",
                    e
                )
            )
        } catch (e: UnknownHostException) {
            Result.failure(
                LoginRemoteException(
                    LoginErrorReason.UNKNOWN_HOST,
                    "No se pudo resolver la direccion del servidor de usuarios",
                    e
                )
            )
        } catch (e: ConnectException) {
            Result.failure(
                LoginRemoteException(
                    LoginErrorReason.CONNECTION,
                    "No se pudo establecer conexion con el servidor de usuarios",
                    e
                )
            )
        } catch (e: IOException) {
            Result.failure(
                LoginRemoteException(
                    LoginErrorReason.NETWORK,
                    "Ocurrio un error de red durante el inicio de sesion",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                LoginRemoteException(
                    LoginErrorReason.UNEXPECTED,
                    "Ocurrio un error inesperado durante el inicio de sesion",
                    e
                )
            )
        }
    }

    private fun extraerMensajeApi(cuerpo: String?): String? {
        if (cuerpo.isNullOrBlank()) return null
        return try {
            Gson().fromJson(cuerpo, ErrorApiResponse::class.java)
                ?.mensaje
                ?.takeIf { it.isNotBlank() }
        } catch (_: JsonSyntaxException) {
            null
        }
    }

    private data class ErrorApiResponse(val mensaje: String? = null)

    // Consultar perfil de usuario autenticado desde ms-usuarios (GET /api/usuarios/perfil)
    suspend fun obtenerPerfilRemoto(): Result<Usuario> {
        val bearerToken = obtenerBearerHeader()
        if (bearerToken.isNullOrBlank()) {
            return Result.failure(Exception("No existe una sesion activa valida con token. Inicie sesion nuevamente (HTTP 401)."))
        }

        return try {
            val response = usuarioApi.obtenerPerfil(authHeader = bearerToken)
            if (response.isSuccessful) {
                val usuarioDTO = response.body()
                if (usuarioDTO != null) {
                    val usuarioLocal = convertirDTOaUsuario(usuarioDTO)
                    usuarioDao.insertarUsuario(usuarioLocal)
                    Result.success(usuarioLocal)
                } else {
                    Result.failure(Exception("Perfil no encontrado en la respuesta"))
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: ""
                val mensaje = when (response.code()) {
                    401 -> "Sesion invalida o vencida (HTTP 401)"
                    403 -> "Acceso denegado (HTTP 403)"
                    else -> "Error al consultar perfil (HTTP ${response.code()}): $errorBody"
                }
                Result.failure(Exception(mensaje))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion: no se pudo contactar con ms-usuarios"))
        } catch (e: Exception) {
            Result.failure(Exception("Error al consultar perfil remoto"))
        }
    }

    // Consultar DTO directo del perfil autenticado desde ms-usuarios (preserva campos separados)
    suspend fun obtenerPerfilDTO(): Result<UsuarioDTO> {
        val bearerToken = obtenerBearerHeader()
        if (bearerToken.isNullOrBlank()) {
            return Result.failure(Exception("No existe una sesion activa valida con token. Inicie sesion nuevamente (HTTP 401)."))
        }

        return try {
            val response = usuarioApi.obtenerPerfil(authHeader = bearerToken)
            if (response.isSuccessful) {
                val dto = response.body()
                if (dto != null) {
                    val usuarioLocal = convertirDTOaUsuario(dto)
                    usuarioDao.insertarUsuario(usuarioLocal)
                    Result.success(dto)
                } else {
                    Result.failure(Exception("Perfil vacio en la respuesta"))
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: ""
                val mensaje = when (response.code()) {
                    401 -> "Sesion invalida o vencida (HTTP 401)"
                    403 -> "Acceso denegado (HTTP 403)"
                    else -> "Error al consultar perfil (HTTP ${response.code()}): $errorBody"
                }
                Result.failure(Exception(mensaje))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion: no se pudo contactar con ms-usuarios"))
        } catch (e: Exception) {
            Result.failure(Exception("Error al consultar perfil remoto"))
        }
    }

    // Actualizar perfil de usuario en ms-usuarios (PUT /api/usuarios/perfil)
    suspend fun actualizarPerfilRemoto(perfilDTO: PerfilUpdateDTO): Result<Usuario> {
        val bearerToken = obtenerBearerHeader()
        if (bearerToken.isNullOrBlank()) {
            return Result.failure(Exception("No existe una sesion activa valida con token. Inicie sesion nuevamente (HTTP 401)."))
        }

        return try {
            val response = usuarioApi.actualizarPerfil(perfilDTO, authHeader = bearerToken)
            if (response.isSuccessful) {
                val usuarioDTO = response.body()
                if (usuarioDTO != null) {
                    val usuarioLocal = convertirDTOaUsuario(usuarioDTO)
                    usuarioDao.actualizarUsuario(usuarioLocal)
                    Result.success(usuarioLocal)
                } else {
                    // Si el backend responde 200 OK sin cuerpo, consultar perfil con GET
                    obtenerPerfilRemoto()
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: ""
                val mensajeError = when (response.code()) {
                    400 -> if (errorBody.isNotBlank()) "Datos invalidos: $errorBody" else "Datos invalidos para la actualizacion (HTTP 400)"
                    401 -> "Sesion invalida o vencida (HTTP 401)"
                    403 -> "Acceso denegado (HTTP 403)"
                    500 -> "Error interno del servidor backend (HTTP 500)"
                    else -> "Error al actualizar perfil en el servidor (HTTP ${response.code()})"
                }
                Result.failure(Exception(mensajeError))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion: no se pudo conectar con ms-usuarios"))
        } catch (e: Exception) {
            Result.failure(Exception("Error inesperado al actualizar perfil"))
        }
    }

    // Cambiar rol de usuario especifico en ms-usuarios (PUT /api/usuarios/{id}/rol)
    // Envia siempre el rol en MAYUSCULAS al backend (ESTUDIANTE, PROFESOR, ADMINISTRADOR)
    suspend fun cambiarRolUsuarioRemoto(id: Long, nuevoRol: String): Result<Usuario> {
        val bearerToken = obtenerBearerHeader()
        if (bearerToken.isNullOrBlank()) {
            return Result.failure(Exception("No existe una sesion activa valida con token. Inicie sesion nuevamente (HTTP 401)."))
        }

        val rolUppercase = when (nuevoRol.uppercase().trim()) {
            "ESTUDIANTE" -> "ESTUDIANTE"
            "PROFESOR" -> "PROFESOR"
            "ADMINISTRADOR", "ADMIN" -> "ADMINISTRADOR"
            else -> return Result.failure(Exception("Rol no valido. Permitidos: ESTUDIANTE, PROFESOR, ADMINISTRADOR"))
        }

        return try {
            val response = usuarioApi.cambiarRolUsuario(
                id = id,
                cambiarRolDTO = CambiarRolDTO(rolUppercase),
                authHeader = bearerToken
            )
            if (response.isSuccessful) {
                val dtoResp = response.body()
                if (dtoResp != null) {
                    val usuarioLocal = convertirDTOaUsuario(dtoResp)
                    usuarioDao.insertarUsuario(usuarioLocal)
                    Result.success(usuarioLocal)
                } else {
                    val resConsulta = usuarioApi.obtenerUsuarioPorId(id, authHeader = bearerToken)
                    if (resConsulta.isSuccessful && resConsulta.body() != null) {
                        val usuarioLocal = convertirDTOaUsuario(resConsulta.body()!!)
                        usuarioDao.insertarUsuario(usuarioLocal)
                        Result.success(usuarioLocal)
                    } else {
                        Result.failure(Exception("El servidor confirmo el cambio de rol pero no se pudo verificar la actualizacion."))
                    }
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""
                val msg = when (code) {
                    400 -> "Solicitud invalida (HTTP 400)"
                    401 -> "Sesion expirada o invalida (HTTP 401)"
                    403 -> "Acceso denegado: se requieren permisos de Administrador (HTTP 403)"
                    404 -> "Usuario no encontrado en el servidor (HTTP 404)"
                    else -> "Error al actualizar rol en el servidor (HTTP $code): $errorBody"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Reactivar usuario desactivado en ms-usuarios (PUT /api/usuarios/{id}/reactivacion)
    suspend fun reactivarUsuarioRemoto(id: Long): Result<Usuario> {
        val bearerToken = obtenerBearerHeader()
        if (bearerToken.isNullOrBlank()) {
            return Result.failure(Exception("No existe una sesion activa valida con token. Inicie sesion nuevamente (HTTP 401)."))
        }

        return try {
            val response = usuarioApi.reactivarUsuarioPorId(id, authHeader = bearerToken)
            if (response.isSuccessful) {
                val dtoResp = response.body()
                if (dtoResp != null) {
                    val usuarioLocal = convertirDTOaUsuario(dtoResp)
                    usuarioDao.insertarUsuario(usuarioLocal)
                    Result.success(usuarioLocal)
                } else {
                    val resConsulta = usuarioApi.obtenerUsuarioPorId(id, authHeader = bearerToken)
                    if (resConsulta.isSuccessful && resConsulta.body() != null) {
                        val usuarioLocal = convertirDTOaUsuario(resConsulta.body()!!)
                        usuarioDao.insertarUsuario(usuarioLocal)
                        Result.success(usuarioLocal)
                    } else {
                        Result.failure(Exception("El servidor confirmo la reactivacion pero no se pudo verificar el usuario."))
                    }
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""
                val msg = when (code) {
                    400 -> "Solicitud invalida (HTTP 400)"
                    401 -> "Sesion expirada o invalida (HTTP 401)"
                    403 -> "Acceso denegado: se requieren permisos de Administrador (HTTP 403)"
                    404 -> "Usuario no encontrado en el servidor (HTTP 404)"
                    else -> "Error al reactivar usuario en el servidor (HTTP $code): $errorBody"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtener todos los usuarios registrados (para rol Administrador)
    suspend fun obtenerTodosLosUsuariosRemotos(): Result<List<UsuarioDTO>> {
        val bearerToken = obtenerBearerHeader()
        if (bearerToken.isNullOrBlank()) {
            return Result.failure(Exception("No existe una sesion activa valida con token. Inicie sesion nuevamente (HTTP 401)."))
        }

        return try {
            val response = usuarioApi.obtenerTodosLosUsuarios(authHeader = bearerToken)
            if (response.isSuccessful) {
                val listaDTO = response.body() ?: emptyList()
                val listaUsuarios = listaDTO.map { convertirDTOaUsuario(it) }
                listaUsuarios.forEach { usuarioDao.insertarUsuario(it) }
                Result.success(listaDTO)
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""
                val msg = when (code) {
                    401 -> "Sesion expirada o invalida (HTTP 401)"
                    403 -> "Acceso denegado: se requieren permisos de Administrador (HTTP 403)"
                    404 -> "Recurso de usuarios no encontrado (HTTP 404)"
                    else -> "Error al consultar usuarios en el servidor (HTTP $code): $errorBody"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Eliminar usuario por ID en ms-usuarios
    suspend fun eliminarUsuarioRemoto(id: Long): Result<Boolean> {
        val bearerToken = obtenerBearerHeader()
        if (bearerToken.isNullOrBlank()) {
            return Result.failure(Exception("No existe una sesion activa valida con token. Inicie sesion nuevamente (HTTP 401)."))
        }

        return try {
            val response = usuarioApi.eliminarUsuarioPorId(id, authHeader = bearerToken)
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                val code = response.code()
                val msg = when (code) {
                    401 -> "Sesion expirada o invalida (HTTP 401)"
                    403 -> "Acceso denegado: se requieren permisos de Administrador (HTTP 403)"
                    404 -> "Usuario no encontrado en el servidor (HTTP 404)"
                    else -> "Error al eliminar usuario (HTTP $code)"
                }
                Result.failure(Exception(msg))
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
