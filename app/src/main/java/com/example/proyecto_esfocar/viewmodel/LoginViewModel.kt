package com.example.proyecto_esfocar.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ViewModel para gestionar el estado y logica de inicio de sesion con ms-usuarios
class LoginViewModel(private val repository: UsuarioRepository) : ViewModel() {

    var email = MutableStateFlow("")
    var password = MutableStateFlow("")

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    fun realizarLogin() {
        val emailVal = email.value.trim()
        val passVal = password.value.trim()

        if (emailVal.isEmpty() || passVal.isEmpty()) {
            _loginState.value = LoginState.Error("Por favor complete todos los campos")
            return
        }

        viewModelScope.launch {
            _loginState.value = LoginState.Loading

            // Intentar login remoto en ms-usuarios
            val resultado = repository.loginRemoto(emailVal, passVal)

            resultado.onSuccess { usuario ->
                _loginState.value = LoginState.Success(usuario)
            }.onFailure { error ->
                _loginState.value = LoginState.Error(error.message ?: "Error al iniciar sesion")
            }
        }
    }

    // Limpiar completamente las credenciales y restablecer el estado a Idle
    fun resetState() {
        email.value = ""
        password.value = ""
        _loginState.value = LoginState.Idle
    }
}

sealed class LoginState {
    object Idle : LoginState()
    object Loading : LoginState()
    data class Success(val usuario: Usuario) : LoginState()
    data class Error(val mensaje: String) : LoginState()
}
