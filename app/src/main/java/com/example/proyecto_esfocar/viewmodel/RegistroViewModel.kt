package com.example.proyecto_esfocar.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.remote.dto.RegistroUsuarioDTO
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.model.Usuario
import com.example.proyecto_esfocar.util.ValidacionesUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale

// ViewModel para gestionar el estado y validaciones del registro de estudiante
class RegistroViewModel(private val repository: UsuarioRepository) : ViewModel() {

    // Campos del formulario
    var rut = MutableStateFlow("")
    var primerNombre = MutableStateFlow("")
    var segundoNombre = MutableStateFlow("")
    var primerApellido = MutableStateFlow("")
    var segundoApellido = MutableStateFlow("")
    var email = MutableStateFlow("")
    var telefono = MutableStateFlow("")
    var fechaNacimiento = MutableStateFlow("")
    var direccion = MutableStateFlow("")
    var password = MutableStateFlow("")
    var confirmarPassword = MutableStateFlow("")

    private val _registroState = MutableStateFlow<RegistroState>(RegistroState.Idle)
    val registroState: StateFlow<RegistroState> = _registroState

    fun registrarUsuario() {
        val rutVal = rut.value.trim()
        val pNombreVal = capitalizarTexto(primerNombre.value)
        val sNombreVal = capitalizarTexto(segundoNombre.value)
        val pApellidoVal = capitalizarTexto(primerApellido.value)
        val sApellidoVal = capitalizarTexto(segundoApellido.value)
        val emailVal = email.value.trim().lowercase(Locale.getDefault())
        val telVal = telefono.value.trim()
        val fechaVal = fechaNacimiento.value.trim()
        val dirVal = direccion.value.trim()
        val passVal = password.value.trim()
        val confPassVal = confirmarPassword.value.trim()

        // 1. Validar RUN chileno con digito verificador modulo 11
        if (!ValidacionesUtil.validarRunChileno(rutVal)) {
            _registroState.value = RegistroState.Error("Ingrese un RUN chileno valido con digito verificador (ej. 12345678-9)")
            return
        }

        // 2. Validar campos obligatorios
        if (pNombreVal.isEmpty() || pApellidoVal.isEmpty() || emailVal.isEmpty() ||
            passVal.isEmpty() || confPassVal.isEmpty()) {
            _registroState.value = RegistroState.Error("Por favor complete los campos obligatorios (*)")
            return
        }

        // 3. Validar correo electronico
        if (!Patterns.EMAIL_ADDRESS.matcher(emailVal).matches()) {
            _registroState.value = RegistroState.Error("Ingrese un correo electronico valido")
            return
        }

        // 4. Validar telefono chileno si se ingreso
        if (telVal.isNotEmpty() && !ValidacionesUtil.validarTelefonoChileno(telVal)) {
            _registroState.value = RegistroState.Error("Ingrese un telefono valido (ej. +56912345678)")
            return
        }

        // 5. Validar coincidencia de contrasenas
        if (passVal != confPassVal) {
            _registroState.value = RegistroState.Error("Las contrasenas no coinciden")
            return
        }

        // 6. Validar longitud de contrasena (entre 8 y 72 caracteres)
        if (passVal.length < 8 || passVal.length > 72) {
            _registroState.value = RegistroState.Error("La contrasena debe tener entre 8 y 72 caracteres")
            return
        }

        // 7. Validar fortaleza de contrasena (mayuscula, minuscula y numero)
        val regexPassword = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")
        if (!regexPassword.containsMatchIn(passVal)) {
            _registroState.value = RegistroState.Error("La contrasena debe incluir al menos una mayuscula, una minuscula y un numero")
            return
        }

        // 8. Validar fecha de nacimiento si fue ingresada
        var fechaBackend: String? = null
        if (fechaVal.isNotEmpty()) {
            if (!ValidacionesUtil.validarFechaAnteriorActual(fechaVal)) {
                _registroState.value = RegistroState.Error("La fecha de nacimiento debe ser anterior a la fecha actual")
                return
            }
            fechaBackend = formatearFechaAISO(fechaVal)
        }

        viewModelScope.launch {
            _registroState.value = RegistroState.Loading

            // Construir DTO para ms-usuarios
            val registroDTO = RegistroUsuarioDTO(
                run = rutVal,
                primerNombre = pNombreVal,
                segundoNombre = sNombreVal.ifBlank { null },
                primerApellido = pApellidoVal,
                segundoApellido = sApellidoVal.ifBlank { null },
                correo = emailVal,
                password = passVal,
                telefono = telVal.ifBlank { null },
                fechaNacimiento = fechaBackend,
                direccion = dirVal.ifBlank { null }
            )

            // Consumir el repositorio remoto
            val resultado = repository.registrarUsuarioRemoto(registroDTO)

            resultado.onSuccess { usuarioCreado ->
                _registroState.value = RegistroState.Success(usuarioCreado)
            }.onFailure { error ->
                _registroState.value = RegistroState.Error(error.message ?: "Error al registrar usuario")
            }
        }
    }

    fun resetState() {
        rut.value = ""
        primerNombre.value = ""
        segundoNombre.value = ""
        primerApellido.value = ""
        segundoApellido.value = ""
        email.value = ""
        telefono.value = ""
        fechaNacimiento.value = ""
        direccion.value = ""
        password.value = ""
        confirmarPassword.value = ""
        _registroState.value = RegistroState.Idle
    }

    // Convertir DD/MM/YYYY a YYYY-MM-DD para el backend
    private fun formatearFechaAISO(fecha: String): String {
        val partes = fecha.split("/")
        return if (partes.size == 3) {
            "${partes[2]}-${partes[1].padStart(2, '0')}-${partes[0].padStart(2, '0')}"
        } else {
            fecha
        }
    }
}

sealed class RegistroState {
    object Idle : RegistroState()
    object Loading : RegistroState()
    data class Success(val usuario: Usuario) : RegistroState()
    data class Error(val mensaje: String) : RegistroState()
}

// Capitalizar palabras de nombres y apellidos
fun capitalizarTexto(texto: String): String {
    if (texto.isBlank()) return ""
    return texto.trim().split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { palabra ->
            palabra.lowercase(Locale.getDefault()).replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
            }
        }
}

fun capitalizarNombre(nombre: String): String {
    return capitalizarTexto(nombre)
}
