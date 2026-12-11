package com.example.proyecto_esfocar.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.remote.dto.*
import com.example.proyecto_esfocar.data.repository.EvaluacionesRepository
import com.example.proyecto_esfocar.model.RespuestaPendiente
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TriviaViewModel(
    private val repository: EvaluacionesRepository
) : ViewModel() {

    val respuestasPendientes: StateFlow<List<RespuestaPendiente>> =
        repository.obtenerPendientesFlow()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeError = MutableStateFlow<String?>(null)
    val mensajeError: StateFlow<String?> = _mensajeError.asStateFlow()

    private val _triviaHoy = MutableStateFlow<TriviaHoyDTO?>(null)
    val triviaHoy: StateFlow<TriviaHoyDTO?> = _triviaHoy.asStateFlow()

    private val _intentoActual = MutableStateFlow<IntentoDTO?>(null)
    val intentoActual: StateFlow<IntentoDTO?> = _intentoActual.asStateFlow()

    private val _preguntas = MutableStateFlow<List<PreguntaIntentoDTO>>(emptyList())
    val preguntas: StateFlow<List<PreguntaIntentoDTO>> = _preguntas.asStateFlow()

    private val _indicePregunta = MutableStateFlow(0)
    val indicePregunta: StateFlow<Int> = _indicePregunta.asStateFlow()

    private val _ultimaRespuesta = MutableStateFlow<RespuestaResponseDTO?>(null)
    val ultimaRespuesta: StateFlow<RespuestaResponseDTO?> = _ultimaRespuesta.asStateFlow()

    private val _resultado = MutableStateFlow<ResultadoDTO?>(null)
    val resultado: StateFlow<ResultadoDTO?> = _resultado.asStateFlow()

    private val _revision = MutableStateFlow<RevisionCompletaDTO?>(null)
    val revision: StateFlow<RevisionCompletaDTO?> = _revision.asStateFlow()

    init {
        cargarTriviaHoy()
    }

    fun cargarTriviaHoy() {
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            val resultadoTrivia = repository.obtenerTriviaHoy()
            resultadoTrivia.onSuccess { trivia ->
                _triviaHoy.value = trivia
                if (trivia.intento != null) {
                    _intentoActual.value = trivia.intento
                    if (trivia.intento.estado == "EN_PROGRESO") {
                        cargarPreguntas(trivia.intento.idIntento)
                    } else if (trivia.intento.estado == "FINALIZADO") {
                        cargarResultado(trivia.intento.idIntento)
                    }
                }
            }.onFailure { error ->
                _mensajeError.value = error.message
            }

            _cargando.value = false
        }
    }

    fun iniciarTrivia() {
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            val resultadoIntento = repository.iniciarTriviaHoy()
            resultadoIntento.onSuccess { intento ->
                _intentoActual.value = intento
                cargarPreguntas(intento.idIntento)
            }.onFailure { error ->
                _mensajeError.value = error.message
            }

            _cargando.value = false
        }
    }

    fun cargarPreguntas(idIntento: Int) {
        viewModelScope.launch {
            _cargando.value = true
            val resultadoPreguntas = repository.obtenerPreguntasIntento(idIntento)
            resultadoPreguntas.onSuccess { lista ->
                _preguntas.value = lista
                val primerPendiente = lista.indexOfFirst { !it.respondida }
                if (primerPendiente >= 0) {
                    _indicePregunta.value = primerPendiente
                } else {
                    _indicePregunta.value = 0
                }
            }.onFailure { error ->
                _mensajeError.value = error.message
            }
            _cargando.value = false
        }
    }

    fun responderPregunta(idAlternativa: Int) {
        val intento = _intentoActual.value ?: return
        val listaPreguntas = _preguntas.value
        val indice = _indicePregunta.value
        if (indice !in listaPreguntas.indices) return

        val preguntaActual = listaPreguntas[indice]
        if (preguntaActual.respondida) return

        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            val resultadoRespuesta = repository.responderPregunta(intento.idIntento, preguntaActual.idPregunta, idAlternativa)
            resultadoRespuesta.onSuccess { respuesta ->
                _ultimaRespuesta.value = respuesta
                cargarPreguntasQuiet(intento.idIntento)
            }.onFailure { error ->
                _mensajeError.value = error.message
            }

            _cargando.value = false
        }
    }

    private suspend fun cargarPreguntasQuiet(idIntento: Int) {
        val resultadoPreguntas = repository.obtenerPreguntasIntento(idIntento)
        resultadoPreguntas.onSuccess { lista ->
            _preguntas.value = lista
        }
    }

    fun seleccionarIndice(indice: Int) {
        if (indice in _preguntas.value.indices) {
            _indicePregunta.value = indice
            _ultimaRespuesta.value = null
        }
    }

    fun siguientePregunta() {
        if (_indicePregunta.value < _preguntas.value.size - 1) {
            _indicePregunta.value++
            _ultimaRespuesta.value = null
        }
    }

    fun anteriorPregunta() {
        if (_indicePregunta.value > 0) {
            _indicePregunta.value--
            _ultimaRespuesta.value = null
        }
    }

    fun finalizarTrivia() {
        val intento = _intentoActual.value ?: return
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            val resultadoFinal = repository.finalizarIntento(intento.idIntento)
            resultadoFinal.onSuccess { intentoFin ->
                _intentoActual.value = intentoFin
                cargarResultado(intentoFin.idIntento)
            }.onFailure { error ->
                _mensajeError.value = error.message
            }

            _cargando.value = false
        }
    }

    fun cargarResultado(idIntento: Int) {
        viewModelScope.launch {
            val res = repository.obtenerResultado(idIntento)
            res.onSuccess { resultadoDTO ->
                _resultado.value = resultadoDTO
            }
        }
    }

    fun cargarRevision(idIntento: Int) {
        viewModelScope.launch {
            _cargando.value = true
            val rev = repository.obtenerRevision(idIntento)
            rev.onSuccess { revisionDTO ->
                _revision.value = revisionDTO
            }.onFailure { error ->
                _mensajeError.value = error.message
            }
            _cargando.value = false
        }
    }

    fun resetearEstado() {
        _triviaHoy.value = null
        _intentoActual.value = null
        _preguntas.value = emptyList()
        _indicePregunta.value = 0
        _ultimaRespuesta.value = null
        _resultado.value = null
        _revision.value = null
        _mensajeError.value = null
    }

    fun limpiarError() {
        _mensajeError.value = null
    }
}
