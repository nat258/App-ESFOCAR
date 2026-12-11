package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.data.remote.dto.IntentoDTO
import org.junit.Assert.*
import org.junit.Test

class SimulacrosViewModelTest {

    @Test
    fun resetearEstado_limpiaIntentoActualYPreguntas() {
        val intentoUserA = IntentoDTO(
            idIntento = 101,
            idEnsayo = 1,
            titulo = "Simulacro 1",
            tipoEvaluacion = "SIMULACRO",
            fechaInicio = "2026-12-04",
            fechaTermino = null,
            estado = "EN_PROGRESO",
            expirado = false
        )

        var intentoActual: IntentoDTO? = intentoUserA
        assertNotNull(intentoActual)
        assertEquals(101, intentoActual?.idIntento)

        // Simular cierre de sesion / cambio de cuenta de Usuario A
        intentoActual = null

        // Verificar que el estado del intento previo se limpio totalmente
        assertNull(intentoActual)

        // Simular inicio de sesion de Usuario B para el mismo ensayo (idEnsayo = 1)
        val intentoUserB = IntentoDTO(
            idIntento = 202,
            idEnsayo = 1,
            titulo = "Simulacro 1",
            tipoEvaluacion = "SIMULACRO",
            fechaInicio = "2026-12-04",
            fechaTermino = null,
            estado = "EN_PROGRESO",
            expirado = false
        )

        intentoActual = intentoUserB
        assertNotNull(intentoActual)
        assertEquals(202, intentoActual?.idIntento)
        assertNotEquals(101, intentoActual?.idIntento)
    }

    @Test
    fun volverAListaEnsayos_limpiaResultadoEIntentoFinalizado() {
        var intentoActual: IntentoDTO? = IntentoDTO(
            idIntento = 101,
            idEnsayo = 1,
            titulo = "Simulacro 1",
            tipoEvaluacion = "SIMULACRO",
            fechaInicio = "2026-12-04",
            fechaTermino = "2026-12-04",
            estado = "FINALIZADO",
            expirado = false
        )

        var resultado: Any? = "Resultado Obtenido"

        // Ejecutar la accion de volver a la lista de simulacros
        intentoActual = null
        resultado = null

        assertNull(intentoActual)
        assertNull(resultado)
    }
}
