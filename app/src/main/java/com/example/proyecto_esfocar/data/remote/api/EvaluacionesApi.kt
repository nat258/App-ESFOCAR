package com.example.proyecto_esfocar.data.remote.api

import com.example.proyecto_esfocar.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface EvaluacionesApi {

    @GET("api/ensayos")
    suspend fun obtenerEnsayos(): Response<List<EnsayoDTO>>

    @GET("api/ensayos/{id}")
    suspend fun obtenerEnsayoPorId(@Path("id") id: Int): Response<EnsayoDTO>

    @POST("api/ensayos/{id}/intentos")
    suspend fun crearIntento(@Path("id") idEnsayo: Int): Response<IntentoDTO>

    @GET("api/ensayos/{id}/intento-en-progreso")
    suspend fun obtenerIntentoEnProgreso(@Path("id") idEnsayo: Int): Response<IntentoDTO>

    @GET("api/intentos/{id}")
    suspend fun obtenerIntento(@Path("id") idIntento: Int): Response<IntentoDTO>

    @GET("api/intentos/{id}/preguntas")
    suspend fun obtenerPreguntasIntento(
        @Path("id") idIntento: Int,
        @Header("Authorization") authHeader: String? = null
    ): Response<List<PreguntaIntentoDTO>>

    @POST("api/intentos/{id}/respuestas")
    suspend fun responderPregunta(
        @Path("id") idIntento: Int,
        @Body respuesta: RespuestaRequestDTO,
        @Header("Authorization") authHeader: String? = null
    ): Response<RespuestaResponseDTO>

    @POST("api/intentos/{id}/finalizar")
    suspend fun finalizarIntento(@Path("id") idIntento: Int): Response<IntentoDTO>

    @POST("api/intentos/{id}/abandonar")
    suspend fun abandonarIntento(@Path("id") idIntento: Int): Response<IntentoDTO>

    @GET("api/intentos/{id}/resultado")
    suspend fun obtenerResultado(@Path("id") idIntento: Int): Response<ResultadoDTO>

    @GET("api/intentos/{id}/revision")
    suspend fun obtenerRevision(@Path("id") idIntento: Int): Response<RevisionCompletaDTO>

    @GET("api/trivia/hoy")
    suspend fun obtenerTriviaHoy(): Response<TriviaHoyDTO>

    @POST("api/trivia/hoy/iniciar")
    suspend fun iniciarTriviaHoy(): Response<IntentoDTO>

    @GET("api/resultados/historial")
    suspend fun obtenerHistorial(): Response<List<HistorialItemDTO>>

    @GET("api/resultados/progreso")
    suspend fun obtenerProgreso(): Response<ProgresoDTO>

    @GET("api/resultados/categorias")
    suspend fun obtenerProgresoCategorias(): Response<List<CategoriaProgresoDTO>>

    @GET("api/resultados/evolucion")
    suspend fun obtenerEvolucion(): Response<List<EvolucionItemDTO>>
}
