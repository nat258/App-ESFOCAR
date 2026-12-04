package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.model.Usuario
import org.junit.Assert.*
import org.junit.Test

class RoleAndAuthTest {

    @Test
    fun verificarRolAdministrador_insensibleAMayusculas_devuelveTrue() {
        val usuario1 = Usuario(id = 1, nombre = "Admin", email = "admin@esfocar.cl", password = "", rol = "ADMINISTRADOR")
        val usuario2 = Usuario(id = 2, nombre = "Admin", email = "admin2@esfocar.cl", password = "", rol = "Administrador")

        assertTrue(usuario1.rol.equals("ADMINISTRADOR", ignoreCase = true))
        assertTrue(usuario2.rol.equals("ADMINISTRADOR", ignoreCase = true))
    }

    @Test
    fun verificarRolEstudiante_insensibleAMayusculas_devuelveTrue() {
        val usuario = Usuario(id = 3, nombre = "Estudiante", email = "est@esfocar.cl", password = "", rol = "ESTUDIANTE")

        assertTrue(usuario.rol.equals("ESTUDIANTE", ignoreCase = true))
        assertFalse(usuario.rol.equals("ADMINISTRADOR", ignoreCase = true))
    }
}
