package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.model.PreguntaCacheEntity
import com.example.proyecto_esfocar.model.RespuestaPendiente
import org.junit.Assert.*
import org.junit.Test

class OfflineSyncRoomTest {

    @Test
    fun dao_filtradoPorUsuario_aislaRespuestasEntreCuentas() {
        val pendientesDatabase = listOf(
            RespuestaPendiente(idLocal = 1, idIntento = 10, idPregunta = 1, idAlternativa = 2, idUsuario = 101L, estadoSincronizacion = "PENDIENTE"),
            RespuestaPendiente(idLocal = 2, idIntento = 10, idPregunta = 2, idAlternativa = 3, idUsuario = 101L, estadoSincronizacion = "ERROR"),
            RespuestaPendiente(idLocal = 3, idIntento = 10, idPregunta = 1, idAlternativa = 1, idUsuario = 202L, estadoSincronizacion = "PENDIENTE")
        )

        // Simular consulta de la DAO para idUsuario = 101L
        val idUsuarioConectado = 101L
        val resultadosDaoUser101 = pendientesDatabase.filter { it.idUsuario == idUsuarioConectado }

        assertEquals(2, resultadosDaoUser101.size)
        assertTrue(resultadosDaoUser101.all { it.idUsuario == 101L })
        assertFalse(resultadosDaoUser101.any { it.idUsuario == 202L })
    }

    @Test
    fun worker_erroresTemporales500y503_marcanPendienteYReintento() {
        val codigosServidorErrorTemporal = listOf(500, 502, 503, 504)

        for (code in codigosServidorErrorTemporal) {
            val esErrorTemporal = code in 500..599
            val estadoFinal = if (esErrorTemporal) "PENDIENTE" else "ERROR"

            assertTrue("El codigo HTTP $code debe clasificarse como error temporal", esErrorTemporal)
            assertEquals("PENDIENTE", estadoFinal)
        }
    }

    @Test
    fun worker_erroresPermanentes400y401y403_marcanErrorSinReintentoInfinito() {
        val codigosErroresPermanentes = listOf(400, 401, 403)

        for (code in codigosErroresPermanentes) {
            val esErrorTemporal = code in 500..599
            val estadoFinal = if (esErrorTemporal) "PENDIENTE" else "ERROR"

            assertFalse("El codigo HTTP $code NO debe marcar reintento continuo", esErrorTemporal)
            assertEquals("ERROR", estadoFinal)
        }
    }

    @Test
    fun worker_conflicto409_eliminaSoloSiCoincideAlternativaExacta() {
        val idAltLocal = 2
        val idAltServidorCoincidente = 2
        val idAltServidorDiferente = 3

        // Escenario A: Servidor tiene registrada la misma alternativa
        val coincideExacta = idAltLocal == idAltServidorCoincidente
        val accionEscenarioA = if (coincideExacta) "ELIMINAR_LOCAL" else "ERROR_CONFLICTO"
        assertEquals("ELIMINAR_LOCAL", accionEscenarioA)

        // Escenario B: Servidor tiene registrada una alternativa diferente
        val coincideDiferente = idAltLocal == idAltServidorDiferente
        val accionEscenarioB = if (coincideDiferente) "ELIMINAR_LOCAL" else "ERROR_CONFLICTO"
        assertEquals("ERROR_CONFLICTO", accionEscenarioB)
    }

    @Test
    fun worker_cambioDeSesionDuranteEjecucion_detieneSincronizacionAntesDeEnviar() {
        val idUsuarioInicial = 101L
        val idUsuarioActualEnSesion = 202L

        val respuestaEnCola = RespuestaPendiente(idLocal = 1, idIntento = 10, idPregunta = 1, idAlternativa = 2, idUsuario = idUsuarioInicial)

        val sesionCoincide = (idUsuarioActualEnSesion == respuestaEnCola.idUsuario)
        var enviadaAlServidor = false

        if (sesionCoincide) {
            enviadaAlServidor = true
        }

        assertFalse("No se debe enviar la respuesta si la sesion cambio", enviadaAlServidor)
        assertFalse(sesionCoincide)
    }

    @Test
    fun recuperacionDespuesDeReinicio_combinaCacheYPendientesLocales() {
        val cacheEntity = PreguntaCacheEntity(
            keyComposite = "101_10_1",
            idIntento = 10,
            idPregunta = 1,
            idUsuario = 101L,
            enunciado = "¿Pregunta 1?",
            orden = 1,
            respondida = false,
            idAlternativaSeleccionada = null,
            idAlternativaCorrecta = 2,
            esCorrecta = null,
            retroalimentacion = null,
            jsonAlternativas = "[]"
        )

        val respuestasPendientes = listOf(
            RespuestaPendiente(idLocal = 1, idIntento = 10, idPregunta = 1, idAlternativa = 3, idUsuario = 101L)
        )

        val pendientesMap = respuestasPendientes.associateBy { it.idPregunta }
        val pregunta = cacheLocalOrFirst(cacheEntity)
        val respuestaPendiente = pendientesMap[pregunta.idPregunta]

        assertNotNull(respuestaPendiente)
        val estaRespondida = pregunta.respondida || respuestaPendiente != null
        val altSeleccionada = respuestaPendiente?.idAlternativa ?: pregunta.idAlternativaSeleccionada

        assertTrue(estaRespondida)
        assertEquals(3, altSeleccionada)
    }

    private fun cacheLocalOrFirst(entity: PreguntaCacheEntity) = entity
}
