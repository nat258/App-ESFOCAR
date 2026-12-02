package com.example.proyecto_esfocar.util

import java.util.Calendar
import java.util.TimeZone

// Utilidades para validacion de datos especificos de Chile y formato
object ValidacionesUtil {

    // Valida RUN chileno con digito verificador modulo 11
    fun validarRunChileno(runCompleto: String): Boolean {
        if (runCompleto.isBlank()) return false
        val runLimpio = runCompleto.replace(".", "").replace("-", "").trim().uppercase()
        if (runLimpio.length < 8 || runLimpio.length > 9) return false

        val cuerpo = runLimpio.substring(0, runLimpio.length - 1)
        val dvIngresado = runLimpio.last()

        if (!cuerpo.all { it.isDigit() }) return false

        var suma = 0
        var multiplicador = 2

        for (i in cuerpo.length - 1 downTo 0) {
            suma += (cuerpo[i].toString().toInt()) * multiplicador
            multiplicador = if (multiplicador == 7) 2 else multiplicador + 1
        }

        val resto = suma % 11
        val digitoEsperado = when (val resultado = 11 - resto) {
            11 -> '0'
            10 -> 'K'
            else -> resultado.toString()[0]
        }

        return dvIngresado == digitoEsperado
    }

    // Valida formato de telefono chileno (+569XXXXXXXX o 9XXXXXXXX)
    fun validarTelefonoChileno(telefono: String): Boolean {
        if (telefono.isBlank()) return true // Si es opcional
        val telLimpio = telefono.replace(" ", "").replace("-", "").trim()
        val regex = Regex("^(\\+?56)?9\\d{8}$")
        return regex.matches(telLimpio)
    }

    // Valida que la fecha en formato DD/MM/AAAA sea anterior a hoy
    fun validarFechaAnteriorActual(fecha: String): Boolean {
        if (fecha.isBlank()) return true
        return try {
            val partes = fecha.split("/")
            if (partes.size == 3) {
                val dia = partes[0].toInt()
                val mes = partes[1].toInt()
                val anio = partes[2].toInt()

                val calIngresado = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    set(anio, mes - 1, dia, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val calActual = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                calIngresado.before(calActual)
            } else {
                true
            }
        } catch (e: Exception) {
            false
        }
    }
}
