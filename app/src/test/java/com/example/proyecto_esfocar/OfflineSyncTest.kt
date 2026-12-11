package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.model.PreguntaCacheEntity
import com.example.proyecto_esfocar.model.RespuestaPendiente
import org.junit.Assert.*
import org.junit.Test

class OfflineSyncTest {

    @Test
    fun respuestaPendiente_vinculaCorrectamenteUsuarioIntentoYPregunta() {
        val respuestaUserA = RespuestaPendiente(
            idIntento = 10,
            idPregunta = 5,
            idAlternativa = 2,
            idUsuario = 101L
        )

        assertEquals(101L, respuestaUserA.idUsuario)
        assertEquals(10, respuestaUserA.idIntento)
        assertEquals(5, respuestaUserA.idPregunta)
        assertEquals(2, respuestaUserA.idAlternativa)
        assertEquals("PENDIENTE", respuestaUserA.estadoSincronizacion)
    }

    @Test
    fun aislacionDeRespuestasEntreUsuarios_retornaUnicamentePorUsuarioActivo() {
        val pendientes = listOf(
            RespuestaPendiente(idLocal = 1, idIntento = 10, idPregunta = 1, idAlternativa = 2, idUsuario = 101L),
            RespuestaPendiente(idLocal = 2, idIntento = 10, idPregunta = 2, idAlternativa = 3, idUsuario = 101L),
            RespuestaPendiente(idLocal = 3, idIntento = 10, idPregunta = 1, idAlternativa = 1, idUsuario = 202L)
        )

        val currentUserId = 101L
        val pendientesUserA = pendientes.filter { it.idUsuario == currentUserId }

        assertEquals(2, pendientesUserA.size)
        assertTrue(pendientesUserA.all { it.idUsuario == 101L })
    }

    @Test
    fun deduplicacionPorPregunta_reemplazaRespuestaAnterior() {
        val respuestasList = mutableListOf<RespuestaPendiente>()

        val primeraSeleccion = RespuestaPendiente(idIntento = 1, idPregunta = 100, idAlternativa = 1, idUsuario = 101L)
        respuestasList.removeIf { it.idUsuario == 101L && it.idIntento == 1 && it.idPregunta == 100 }
        respuestasList.add(primeraSeleccion)

        assertEquals(1, respuestasList.size)
        assertEquals(1, respuestasList.first().idAlternativa)

        val segundaSeleccion = RespuestaPendiente(idIntento = 1, idPregunta = 100, idAlternativa = 3, idUsuario = 101L)
        respuestasList.removeIf { it.idUsuario == 101L && it.idIntento == 1 && it.idPregunta == 100 }
        respuestasList.add(segundaSeleccion)

        assertEquals(1, respuestasList.size)
        assertEquals(3, respuestasList.first().idAlternativa)
    }

    @Test
    fun preguntaCacheEntity_seAlmacenaConClaveCompuesta() {
        val entity = PreguntaCacheEntity(
            keyComposite = "101_10_5",
            idIntento = 10,
            idPregunta = 5,
            idUsuario = 101L,
            enunciado = "¿Cuál es la norma de tránsito?",
            orden = 1,
            respondida = false,
            idAlternativaSeleccionada = null,
            idAlternativaCorrecta = 2,
            esCorrecta = null,
            retroalimentacion = null,
            jsonAlternativas = "[]"
        )

        assertEquals("101_10_5", entity.keyComposite)
        assertEquals(101L, entity.idUsuario)
        assertFalse(entity.respondida)
    }
}
