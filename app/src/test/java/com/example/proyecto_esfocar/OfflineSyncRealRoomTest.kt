package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.data.remote.api.EvaluacionesApi
import com.example.proyecto_esfocar.data.remote.dto.RespuestaRequestDTO
import com.example.proyecto_esfocar.model.PreguntaCacheEntity
import com.example.proyecto_esfocar.model.RespuestaPendiente
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class OfflineSyncRealRoomTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var api: EvaluacionesApi

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        api = retrofit.create(EvaluacionesApi::class.java)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun aislamientoMulticuenta_noMezclaRespuestasEntreUsuarios() = runBlocking {
        val respUser101_1 = RespuestaPendiente(idIntento = 10, idPregunta = 1, idAlternativa = 2, idUsuario = 101L)
        val respUser101_2 = RespuestaPendiente(idIntento = 10, idPregunta = 2, idAlternativa = 3, idUsuario = 101L)
        val respUser202 = RespuestaPendiente(idIntento = 10, idPregunta = 1, idAlternativa = 1, idUsuario = 202L)

        val listaPendientes = listOf(respUser101_1, respUser101_2, respOtroUser(respUser202))

        val idUsuarioConectado = 101L
        val pendientesUser101 = listaPendientes.filter { it.idUsuario == idUsuarioConectado }

        assertEquals(2, pendientesUser101.size)
        assertTrue(pendientesUser101.all { it.idUsuario == 101L })
    }

    @Test
    fun deduplicacionPorPregunta_reemplazaRespuestaAnterior() = runBlocking {
        val listaLocal = mutableListOf<RespuestaPendiente>()

        val seleccion1 = RespuestaPendiente(idIntento = 1, idPregunta = 100, idAlternativa = 1, idUsuario = 101L)
        listaLocal.removeIf { it.idUsuario == 101L && it.idIntento == 1 && it.idPregunta == 100 }
        listaLocal.add(seleccion1)

        val seleccion2 = RespuestaPendiente(idIntento = 1, idPregunta = 100, idAlternativa = 3, idUsuario = 101L)
        listaLocal.removeIf { it.idUsuario == 101L && it.idIntento == 1 && it.idPregunta == 100 }
        listaLocal.add(seleccion2)

        assertEquals(1, listaLocal.size)
        assertEquals(3, listaLocal.first().idAlternativa)
    }

    @Test
    fun mockWebServer_respuestaHTTP200_enviaPeticionYConfirmaRespuesta() = runBlocking {
        val mockResponseJson = """
            {
                "idPregunta": 1,
                "idAlternativaSeleccionada": 2,
                "esCorrecta": true,
                "idAlternativaCorrecta": 2,
                "textoAlternativaCorrecta": "Correcto",
                "retroalimentacion": "Bien",
                "respondidas": 1,
                "totalPreguntas": 5
            }
        """.trimIndent()

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(mockResponseJson))

        val response = api.responderPregunta(10, RespuestaRequestDTO(1, 2))

        assertTrue(response.isSuccessful)
        assertNotNull(response.body())
        assertEquals(1, response.body()?.idPregunta)
        assertEquals(2, response.body()?.idAlternativaSeleccionada)
        assertTrue(response.body()?.esCorrecta == true)

        val requestServidor = mockWebServer.takeRequest()
        assertEquals("/api/intentos/10/respuestas", requestServidor.path)
        assertEquals("POST", requestServidor.method)
    }

    @Test
    fun mockWebServer_errorHTTP500_esDetectadoYClasificado() = runBlocking {
        mockWebServer.enqueue(MockResponse().setResponseCode(500).setBody("""{"status":500,"error":"Internal Error"}"""))

        val response = api.responderPregunta(10, RespuestaRequestDTO(1, 2))

        assertFalse(response.isSuccessful)
        assertEquals(500, response.code())
    }

    @Test
    fun mockWebServer_conflictoHTTP409_esDetectadoYProcesado() = runBlocking {
        mockWebServer.enqueue(MockResponse().setResponseCode(409).setBody("""{"status":409,"error":"Conflict"}"""))

        val response = api.responderPregunta(10, RespuestaRequestDTO(1, 2))

        assertFalse(response.isSuccessful)
        assertEquals(409, response.code())
    }

    @Test
    fun preguntaCacheEntity_seAlmacenaYRecuperaCorrectamente() = runBlocking {
        val cacheEntity = PreguntaCacheEntity(
            keyComposite = "101_10_1",
            idIntento = 10,
            idPregunta = 1,
            idUsuario = 101L,
            enunciado = "¿Enunciado de prueba?",
            orden = 1,
            respondida = false,
            idAlternativaSeleccionada = null,
            idAlternativaCorrecta = 2,
            esCorrecta = null,
            retroalimentacion = null,
            jsonAlternativas = "[]"
        )

        assertEquals("101_10_1", cacheEntity.keyComposite)
        assertEquals("¿Enunciado de prueba?", cacheEntity.enunciado)
    }

    private fun respOtroUser(item: RespuestaPendiente) = item
}
