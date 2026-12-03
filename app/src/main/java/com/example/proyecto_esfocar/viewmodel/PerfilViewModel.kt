package com.example.proyecto_esfocar.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.remote.dto.PerfilUpdateDTO
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ViewModel para la consulta y actualizacion de perfil con ms-usuarios
class PerfilViewModel(
    private val repository: UsuarioRepository
) : ViewModel() {

    private val _primerNombre = MutableStateFlow("")
    val primerNombre: StateFlow<String> = _primerNombre.asStateFlow()

    private val _segundoNombre = MutableStateFlow("")
    val segundoNombre: StateFlow<String> = _segundoNombre.asStateFlow()

    private val _primerApellido = MutableStateFlow("")
    val primerApellido: StateFlow<String> = _primerApellido.asStateFlow()

    private val _segundoApellido = MutableStateFlow("")
    val segundoApellido: StateFlow<String> = _segundoApellido.asStateFlow()

    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _telefono = MutableStateFlow("")
    val telefono: StateFlow<String> = _telefono.asStateFlow()

    private val _rut = MutableStateFlow("")
    val rut: StateFlow<String> = _rut.asStateFlow()

    private val _fechaNacimiento = MutableStateFlow("")
    val fechaNacimiento: StateFlow<String> = _fechaNacimiento.asStateFlow()

    private val _direccion = MutableStateFlow("")
    val direccion: StateFlow<String> = _direccion.asStateFlow()

    private val _fotoPerfil = MutableStateFlow("")
    val fotoPerfil: StateFlow<String> = _fotoPerfil.asStateFlow()

    private val _mensaje = MutableStateFlow("")
    val mensaje: StateFlow<String> = _mensaje.asStateFlow()

    private val _modoEdicion = MutableStateFlow(false)
    val modoEdicion: StateFlow<Boolean> = _modoEdicion.asStateFlow()

    private val _guardando = MutableStateFlow(false)
    val guardando: StateFlow<Boolean> = _guardando.asStateFlow()

    private var usuarioActual: Usuario? = null

    // Carga los datos recibidos desde un DTO directo sin reconstruir ni dividir cadenas de texto
    fun cargarUsuarioDTO(dto: UsuarioDTO) {
        _primerNombre.value = dto.primerNombre ?: ""
        _segundoNombre.value = dto.segundoNombre ?: ""
        _primerApellido.value = dto.primerApellido ?: ""
        _segundoApellido.value = dto.segundoApellido ?: ""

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

        val fechaUI = convertirFechaISOaLocal(dto.fechaNacimiento)

        usuarioActual = Usuario(
            id = dto.idUsuario?.toInt() ?: usuarioActual?.id ?: 0,
            nombre = nombreCompleto,
            email = dto.correo ?: _email.value,
            password = "",
            rol = dto.rol ?: "Estudiante",
            telefono = dto.telefono ?: "",
            rut = dto.run ?: _rut.value,
            fechaNacimiento = fechaUI,
            direccion = dto.direccion ?: "",
            fotoPerfil = dto.fotoPerfilUrl ?: ""
        )

        _email.value = dto.correo ?: ""
        _telefono.value = dto.telefono ?: ""
        _rut.value = dto.run ?: ""
        _fechaNacimiento.value = fechaUI
        _direccion.value = dto.direccion ?: ""
        _fotoPerfil.value = dto.fotoPerfilUrl ?: ""
        _mensaje.value = ""
    }

    // Carga inicial desde entidad local Usuario
    fun cargarUsuario(usuario: Usuario) {
        usuarioActual = usuario

        val partes = usuario.nombre.split(" ").filter { it.isNotBlank() }
        _primerNombre.value = partes.getOrNull(0) ?: usuario.nombre
        _segundoNombre.value = if (partes.size >= 4) partes[1] else ""
        _primerApellido.value = if (partes.size >= 4) partes[2] else if (partes.size == 3) partes[1] else if (partes.size == 2) partes[1] else ""
        _segundoApellido.value = if (partes.size >= 4) partes[3] else if (partes.size == 3) partes[2] else ""

        _email.value = usuario.email
        _telefono.value = usuario.telefono
        _rut.value = usuario.rut
        _fechaNacimiento.value = usuario.fechaNacimiento
        _direccion.value = usuario.direccion
        _fotoPerfil.value = usuario.fotoPerfil
        _mensaje.value = ""
    }

    // Consultar el perfil actualizado desde el backend mediante GET /api/usuarios/perfil
    fun cargarPerfilRemoto() {
        viewModelScope.launch {
            _guardando.value = true
            val resultado = repository.obtenerPerfilDTO()
            resultado.onSuccess { dto ->
                cargarUsuarioDTO(dto)
            }
            _guardando.value = false
        }
    }

    // Metodos para modificar los campos desde la UI
    fun cambiarPrimerNombre(valor: String) { _primerNombre.value = valor }
    fun cambiarSegundoNombre(valor: String) { _segundoNombre.value = valor }
    fun cambiarPrimerApellido(valor: String) { _primerApellido.value = valor }
    fun cambiarSegundoApellido(valor: String) { _segundoApellido.value = valor }
    fun cambiarEmail(nuevoEmail: String) { _email.value = nuevoEmail }
    fun cambiarTelefono(nuevoTelefono: String) { _telefono.value = nuevoTelefono }
    fun cambiarRut(nuevoRut: String) { _rut.value = nuevoRut }
    fun cambiarFechaNacimiento(nuevaFecha: String) { _fechaNacimiento.value = nuevaFecha }
    fun cambiarDireccion(nuevaDireccion: String) { _direccion.value = nuevaDireccion }
    fun cambiarFotoPerfil(nuevaUri: String) { _fotoPerfil.value = nuevaUri }

    fun cambiarMensaje(nuevoMensaje: String) {
        _mensaje.value = nuevoMensaje
    }

    fun alternarModoEdicion() {
        if (_modoEdicion.value) {
            usuarioActual?.let { cargarUsuario(it) }
        }
        _modoEdicion.value = !_modoEdicion.value
        _mensaje.value = ""
    }

    // Guardar cambios consumiendo PUT /api/usuarios/perfil
    fun guardarCambios() {
        val usuario = usuarioActual
        val pNombre = capitalizarTexto(_primerNombre.value)
        val sNombre = capitalizarTexto(_segundoNombre.value)
        val pApellido = capitalizarTexto(_primerApellido.value)
        val sApellido = capitalizarTexto(_segundoApellido.value)
        val emailNuevo = _email.value.trim().lowercase()
        val telefonoNuevo = _telefono.value.trim()
        val fechaNacimientoNueva = _fechaNacimiento.value.trim()
        val direccionNueva = _direccion.value.trim()
        val fotoNueva = _fotoPerfil.value.trim()

        if (usuario == null) {
            _mensaje.value = "No se ha cargado ningun usuario."
            return
        }

        if (pNombre.isBlank() || pApellido.isBlank()) {
            _mensaje.value = "El primer nombre y primer apellido son obligatorios."
            return
        }

        if (emailNuevo.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(emailNuevo).matches()) {
            _mensaje.value = "Introduce un correo electronico valido."
            return
        }

        // Convertir fecha de nacimiento DD/MM/AAAA a formato ISO YYYY-MM-DD para Spring Boot
        val fechaISO = formatearFechaAISO(fechaNacimientoNueva)

        viewModelScope.launch {
            _guardando.value = true
            _mensaje.value = ""

            // DTO de actualizacion incluyendo el correo obligatorio exigido por el backend
            val perfilDTO = PerfilUpdateDTO(
                primerNombre = pNombre,
                segundoNombre = sNombre.ifBlank { null },
                primerApellido = pApellido,
                segundoApellido = sApellido.ifBlank { null },
                correo = emailNuevo,
                telefono = telefonoNuevo.ifBlank { null },
                fechaNacimiento = fechaISO,
                direccion = direccionNueva.ifBlank { null },
                fotoPerfilUrl = fotoNueva.ifBlank { null }
            )

            // 1. Enviar peticion PUT /api/usuarios/perfil
            val resultadoRemoto = repository.actualizarPerfilRemoto(perfilDTO)

            resultadoRemoto.onSuccess {
                // 2. Re-consultar el perfil actualizado con GET /api/usuarios/perfil
                val resultadoPerfilRefrescado = repository.obtenerPerfilDTO()

                resultadoPerfilRefrescado.onSuccess { dtoRefrescado ->
                    cargarUsuarioDTO(dtoRefrescado)
                    _mensaje.value = "¡Perfil actualizado en el servidor con exito!"
                    _modoEdicion.value = false
                }.onFailure { errorRefresco ->
                    _mensaje.value = "Perfil guardado en el servidor, pero fallo la re-consulta: ${errorRefresco.message}"
                    _modoEdicion.value = false
                }
            }.onFailure { error ->
                // Mostrar mensaje de error claro al usuario sin ocultarlo con actualizacion local
                _mensaje.value = error.message ?: "Error al actualizar perfil en el servidor"
            }

            _guardando.value = false
        }
    }

    // Convertir DD/MM/AAAA a YYYY-MM-DD
    private fun formatearFechaAISO(fecha: String): String? {
        if (fecha.isBlank()) return null
        val partes = fecha.split("/")
        return if (partes.size == 3) {
            "${partes[2]}-${partes[1].padStart(2, '0')}-${partes[0].padStart(2, '0')}"
        } else {
            fecha
        }
    }

    // Convertir YYYY-MM-DD a DD/MM/AAAA
    private fun convertirFechaISOaLocal(fechaISO: String?): String {
        if (fechaISO.isNullOrBlank()) return ""
        val partes = fechaISO.split("-")
        return if (partes.size == 3) {
            "${partes[2].padStart(2, '0')}/${partes[1].padStart(2, '0')}/${partes[0]}"
        } else {
            fechaISO
        }
    }
}
