package com.example.proyecto_esfocar.data.remote.dto

import com.google.gson.annotations.SerializedName

data class EnsayoDTO(
    @SerializedName("idEnsayo") val idEnsayo: Int,
    @SerializedName("titulo") val titulo: String?,
    @SerializedName("descripcion") val descripcion: String?,
    @SerializedName("duracionMinutos") val duracionMinutos: Int?,
    @SerializedName("totalPreguntas") val totalPreguntas: Int,
    @SerializedName("tipoEvaluacion") val tipoEvaluacion: String?
)

data class IntentoDTO(
    @SerializedName("idIntento") val idIntento: Int,
    @SerializedName("idEnsayo") val idEnsayo: Int,
    @SerializedName("titulo") val titulo: String?,
    @SerializedName("tipoEvaluacion") val tipoEvaluacion: String?,
    @SerializedName("fechaInicio") val fechaInicio: String?,
    @SerializedName("fechaTermino") val fechaTermino: String?,
    @SerializedName("estado") val estado: String?,
    @SerializedName("expirado") val expirado: Boolean
)

data class AlternativaPublicaDTO(
    @SerializedName("idAlternativa") val idAlternativa: Int,
    @SerializedName("texto") val texto: String?,
    @SerializedName("orden") val orden: Int
)

data class PreguntaIntentoDTO(
    @SerializedName("idPregunta") val idPregunta: Int,
    @SerializedName("enunciado") val enunciado: String?,
    @SerializedName("orden") val orden: Int,
    @SerializedName("alternativas") val alternativas: List<AlternativaPublicaDTO>,
    @SerializedName("idAlternativaSeleccionada") val idAlternativaSeleccionada: Int?,
    @SerializedName("respondida") val respondida: Boolean,
    @SerializedName("esCorrecta") val esCorrecta: Boolean?,
    @SerializedName("idAlternativaCorrecta") val idAlternativaCorrecta: Int?,
    @SerializedName("textoAlternativaCorrecta") val textoAlternativaCorrecta: String?,
    @SerializedName("retroalimentacion") val retroalimentacion: String?
)

data class RespuestaRequestDTO(
    @SerializedName("idPregunta") val idPregunta: Int,
    @SerializedName("idAlternativa") val idAlternativa: Int
)

data class RespuestaResponseDTO(
    @SerializedName("idPregunta") val idPregunta: Int,
    @SerializedName("idAlternativaSeleccionada") val idAlternativaSeleccionada: Int,
    @SerializedName("esCorrecta") val esCorrecta: Boolean,
    @SerializedName("idAlternativaCorrecta") val idAlternativaCorrecta: Int,
    @SerializedName("textoAlternativaCorrecta") val textoAlternativaCorrecta: String?,
    @SerializedName("retroalimentacion") val retroalimentacion: String?,
    @SerializedName("respondidas") val respondidas: Int,
    @SerializedName("totalPreguntas") val totalPreguntas: Int
)

data class ResultadoDTO(
    @SerializedName("idIntento") val idIntento: Int,
    @SerializedName("idEnsayo") val idEnsayo: Int,
    @SerializedName("ensayo") val ensayo: String?,
    @SerializedName("tipoEvaluacion") val tipoEvaluacion: String?,
    @SerializedName("estado") val estado: String?,
    @SerializedName("fechaInicio") val fechaInicio: String?,
    @SerializedName("fechaTermino") val fechaTermino: String?,
    @SerializedName("totalPreguntas") val totalPreguntas: Long,
    @SerializedName("respondidas") val respondidas: Long,
    @SerializedName("correctas") val correctas: Long,
    @SerializedName("incorrectas") val incorrectas: Long,
    @SerializedName("sinResponder") val sinResponder: Long,
    @SerializedName("puntajeTotal") val puntajeTotal: Double,
    @SerializedName("puntajeObtenido") val puntajeObtenido: Double,
    @SerializedName("porcentaje") val porcentaje: Double,
    @SerializedName("tiempoSegundos") val tiempoSegundos: Long
)

data class RevisionPreguntaDTO(
    @SerializedName("idPregunta") val idPregunta: Int,
    @SerializedName("enunciado") val enunciado: String?,
    @SerializedName("idAlternativaSeleccionada") val idAlternativaSeleccionada: Int?,
    @SerializedName("textoAlternativaSeleccionada") val textoAlternativaSeleccionada: String?,
    @SerializedName("idAlternativaCorrecta") val idAlternativaCorrecta: Int,
    @SerializedName("textoAlternativaCorrecta") val textoAlternativaCorrecta: String?,
    @SerializedName("esCorrecta") val esCorrecta: Boolean,
    @SerializedName("retroalimentacion") val retroalimentacion: String?
)

data class RevisionCompletaDTO(
    @SerializedName("resultado") val resultado: ResultadoDTO,
    @SerializedName("respuestas") val respuestas: List<RevisionPreguntaDTO>
)

data class TriviaHoyDTO(
    @SerializedName("fecha") val fecha: String?,
    @SerializedName("ensayo") val ensayo: EnsayoDTO,
    @SerializedName("intento") val intento: IntentoDTO?
)

data class HistorialItemDTO(
    @SerializedName("idIntento") val idIntento: Int,
    @SerializedName("tipoEvaluacion") val tipoEvaluacion: String?,
    @SerializedName("titulo") val titulo: String?,
    @SerializedName("fechaRealizacion") val fechaRealizacion: String?,
    @SerializedName("estado") val estado: String?,
    @SerializedName("puntajeObtenido") val puntajeObtenido: Double,
    @SerializedName("puntajeTotal") val puntajeTotal: Double,
    @SerializedName("porcentaje") val porcentaje: Double,
    @SerializedName("correctas") val correctas: Long,
    @SerializedName("incorrectas") val incorrectas: Long,
    @SerializedName("sinResponder") val sinResponder: Long,
    @SerializedName("tiempoSegundos") val tiempoSegundos: Long
)

data class ProgresoDTO(
    @SerializedName("promedioGeneral") val promedioGeneral: Double,
    @SerializedName("mejorResultado") val mejorResultado: Double,
    @SerializedName("ultimoResultado") val ultimoResultado: Double,
    @SerializedName("evaluacionesFinalizadas") val evaluacionesFinalizadas: Long,
    @SerializedName("evaluacionesAbandonadas") val evaluacionesAbandonadas: Long
)

data class CategoriaProgresoDTO(
    @SerializedName("idCategoria") val idCategoria: Int,
    @SerializedName("categoria") val categoria: String?,
    @SerializedName("preguntasRespondidas") val preguntasRespondidas: Long,
    @SerializedName("correctas") val correctas: Long,
    @SerializedName("incorrectas") val incorrectas: Long,
    @SerializedName("porcentajeCorrectas") val porcentajeCorrectas: Double
)

data class EvolucionItemDTO(
    @SerializedName("fecha") val fecha: String?,
    @SerializedName("evaluaciones") val evaluaciones: Long,
    @SerializedName("porcentajePromedio") val porcentajePromedio: Double
)
