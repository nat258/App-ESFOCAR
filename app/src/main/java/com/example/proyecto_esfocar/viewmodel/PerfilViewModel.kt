package com.example.proyecto_esfocar.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.remote.dto.PerfilUpdateDTO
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

    private val _nombre = MutableStateFlow("")
    val nombre: StateFlow<String> = _nombre.asStateFlow()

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

    // Carga los datos del usuario logueado
    fun cargarUsuario(usuario: Usuario) {
        usuarioActual = usuario
        _nombre.value = usuario.nombre
        _email.value = usuario.email
        _telefono.value = usuario.telefono
        _rut.value = usuario.rut
        _fechaNacimiento.value = usuario.fechaNacimiento
        _direccion.value = usuario.direccion
        _fotoPerfil.value = usuario.fotoPerfil
        _mensaje.value = ""
    }

    // Metodos para modificar campos del estado
    fun cambiarNombre(nuevoNombre: String) { _nombre.value = nuevoNombre }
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

    // Guardar cambios en ms-usuarios y Room
    fun guardarCambios() {
        val usuario = usuarioActual
        val nombreNuevo = capitalizarNombre(_nombre.value)
        val emailNuevo = _email.value.trim().lowercase()
        val telefonoNuevo = _telefono.value.trim()
        val fechaNacimientoNueva = _fechaNacimiento.value.trim()
        val direccionNueva = _direccion.value.trim()
        val fotoNueva = _fotoPerfil.value.trim()

        if (usuario == null) {
            _mensaje.value = "No se ha cargado ningun usuario."
            return
        }

        if (nombreNuevo.isBlank() || emailNuevo.isBlank()) {
            _mensaje.value = "Nombre y correo son obligatorios."
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(emailNuevo).matches()) {
            _mensaje.value = "Introduce un correo electronico valido."
            return
        }

        viewModelScope.launch {
            _guardando.value = true

            // Separar primer nombre y primer apellido si es posible
            val partes = nombreNuevo.split(" ")
            val pNombre = partes.getOrNull(0) ?: nombreNuevo
            val pApellido = partes.getOrNull(1) ?: ""

            val perfilDTO = PerfilUpdateDTO(
                primerNombre = pNombre,
                primerApellido = pApellido,
                telefono = telefonoNuevo.ifBlank { null },
                fechaNacimiento = fechaNacimientoNueva.ifBlank { null },
                direccion = direccionNueva.ifBlank { null },
                fotoPerfilUrl = fotoNueva.ifBlank { null }
            )

            // Intentar actualizar en ms-usuarios
            val resultadoRemoto = repository.actualizarPerfilRemoto(perfilDTO)

            resultadoRemoto.onSuccess { usuarioActualizado ->
                usuarioActual = usuarioActualizado
                cargarUsuario(usuarioActualizado)
                _mensaje.value = "Datos actualizados correctamente."
                _modoEdicion.value = false
            }.onFailure {
                // Fallback a Room local
                val usuarioActualizadoLocal = usuario.copy(
                    nombre = nombreNuevo,
                    email = emailNuevo,
                    telefono = telefonoNuevo,
                    fechaNacimiento = fechaNacimientoNueva,
                    direccion = direccionNueva,
                    fotoPerfil = fotoNueva
                )
                repository.actualizarUsuario(usuarioActualizadoLocal)
                usuarioActual = usuarioActualizadoLocal
                cargarUsuario(usuarioActualizadoLocal)
                _mensaje.value = "Datos actualizados localmente."
                _modoEdicion.value = false
            }

            _guardando.value = false
        }
    }
}
