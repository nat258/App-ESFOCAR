package com.example.proyecto_esfocar.data.local

import android.content.Context
import android.content.SharedPreferences

// Gestor de sesion y token JWT almacenado de forma persistente en SharedPreferences
class TokenManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("esfocar_session_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_USER_NAME = "user_name"
    }

    // Guardar el token JWT y datos basicos de sesion
    fun guardarSesion(token: String, id: Long, email: String, rol: String, nombre: String) {
        prefs.edit().apply {
            putString(KEY_TOKEN, token)
            putLong(KEY_USER_ID, id)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_USER_ROLE, rol)
            putString(KEY_USER_NAME, nombre)
            apply()
        }
    }

    // Obtener token JWT guardado
    fun obtenerToken(): String? {
        return prefs.getString(KEY_TOKEN, null)
    }

    // Obtener ID del usuario logueado
    fun obtenerUserId(): Long {
        return prefs.getLong(KEY_USER_ID, -1L)
    }

    // Obtener rol del usuario logueado
    fun obtenerUserRole(): String? {
        return prefs.getString(KEY_USER_ROLE, null)
    }

    // Limpiar la sesion activa
    fun cerrarSesion() {
        prefs.edit().clear().apply()
    }

    // Comprobar si hay una sesion activa con token
    fun haySesionActiva(): Boolean {
        return !obtenerToken().isNullOrBlank()
    }
}
