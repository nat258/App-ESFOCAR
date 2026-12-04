package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.util.ValidacionesUtil
import org.junit.Assert.*
import org.junit.Test

class ValidacionesUtilTest {

    @Test
    fun validarRunChileno_conRutValido_devuelveTrue() {
        assertTrue(ValidacionesUtil.validarRunChileno("12345678-5"))
        assertTrue(ValidacionesUtil.validarRunChileno("11.111.111-1"))
    }

    @Test
    fun validarRunChileno_conRutInvalido_devuelveFalse() {
        assertFalse(ValidacionesUtil.validarRunChileno("12345678-0"))
        assertFalse(ValidacionesUtil.validarRunChileno("abc"))
        assertFalse(ValidacionesUtil.validarRunChileno(""))
    }

    @Test
    fun validarTelefonoChileno_conTelefonoValido_devuelveTrue() {
        assertTrue(ValidacionesUtil.validarTelefonoChileno("+56912345678"))
        assertTrue(ValidacionesUtil.validarTelefonoChileno("912345678"))
    }

    @Test
    fun validarTelefonoChileno_conTelefonoInvalido_devuelveFalse() {
        assertFalse(ValidacionesUtil.validarTelefonoChileno("12345"))
        assertFalse(ValidacionesUtil.validarTelefonoChileno("1234567890123"))
    }

    @Test
    fun validarFechaAnteriorActual_conFechaPasada_devuelveTrue() {
        assertTrue(ValidacionesUtil.validarFechaAnteriorActual("15/05/2000"))
        assertTrue(ValidacionesUtil.validarFechaAnteriorActual("01/01/1990"))
    }

    @Test
    fun validarFechaAnteriorActual_conFechaFutura_devuelveFalse() {
        assertFalse(ValidacionesUtil.validarFechaAnteriorActual("01/01/2099"))
    }
}
