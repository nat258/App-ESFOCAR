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

// ViewModel para la gestion de pruebas simuladas y ensayos
class SimulacrosViewModel(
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

    private val _ensayos = MutableStateFlow<List<EnsayoDTO>>(emptyList())
    val ensayos: StateFlow<List<EnsayoDTO>> = _ensayos.asStateFlow()

    private val _intentoActual = MutableStateFlow<IntentoDTO?>(null)
    val intentoActual: StateFlow<IntentoDTO?> = _intentoActual.asStateFlow()

    private val _preguntas = MutableStateFlow<List<PreguntaIntentoDTO>>(emptyList())
    val preguntas: StateFlow<List<PreguntaIntentoDTO>> = _preguntas.asStateFlow()

    private val _indicePregunta = MutableStateFlow(0)
    val indicePregunta: StateFlow<Int> = _indicePregunta.asStateFlow()

    private val _resultado = MutableStateFlow<ResultadoDTO?>(null)
    val resultado: StateFlow<ResultadoDTO?> = _resultado.asStateFlow()

    private val _revision = MutableStateFlow<RevisionCompletaDTO?>(null)
    val revision: StateFlow<RevisionCompletaDTO?> = _revision.asStateFlow()

    init {
        cargarEnsayos()
    }

    fun cargarEnsayos() {
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            val res = repository.obtenerEnsayos()
            res.onSuccess { lista ->
                _ensayos.value = lista
            }.onFailure { err ->
                _mensajeError.value = err.message
            }

            _cargando.value = false
        }
    }

    // Iniciar o continuar un ensayo verificando primero si existe un intento en progreso
    fun iniciarOContinuarEnsayo(idEnsayo: Int) {
        viewModelScope.launch {
            _intentoActual.value = null
            _preguntas.value = emptyList()
            _resultado.value = null
            _revision.value = null
            _indicePregunta.value = 0
            _mensajeError.value = null
            _cargando.value = true

            val resProgreso = repository.obtenerIntentoEnProgreso(idEnsayo)
            resProgreso.onSuccess { intento ->
                _intentoActual.value = intento
                when {
                    intento.expirado || intento.estado == "VENCIDO" -> {
                        _mensajeError.value = "El tiempo de esta prueba ha expirado."
                    }
                    intento.estado == "FINALIZADO" -> {
                        cargarResultado(intento.idIntento)
                    }
                    intento.estado == "ABANDONADO" -> {
                        _mensajeError.value = "Este intento fue abandonado y no se pueden enviar mas respuestas."
                    }
                    else -> {
                        cargarPreguntas(intento.idIntento)
                    }
                }
            }.onFailure { err ->
                val msg = err.message ?: ""
                if (msg.contains("404") || msg.contains("no encontrado", ignoreCase = true)) {
                    crearNuevoIntento(idEnsayo)
                } else {
                    _mensajeError.value = msg
                }
            }

            _cargando.value = false
        }
    }

    private suspend fun crearNuevoIntento(idEnsayo: Int) {
        val resNuevo = repository.crearIntento(idEnsayo)
        resNuevo.onSuccess { intento ->
            _intentoActual.value = intento
            cargarPreguntas(intento.idIntento)
        }.onFailure { err ->
            _mensajeError.value = err.message
        }
    }

    fun cargarPreguntas(idIntento: Int) {
        viewModelScope.launch {
            _cargando.value = true
            val res = repository.obtenerPreguntasIntento(idIntento)
            res.onSuccess { lista ->
                if (lista.isEmpty()) {
                    _mensajeError.value = "Esta prueba simulada aun no contiene preguntas cargadas en el servidor."
                    _preguntas.value = emptyList()
                } else {
                    _preguntas.value = lista
                    val primerPendiente = lista.indexOfFirst { !it.respondida }
                    _indicePregunta.value = if (primerPendiente >= 0) primerPendiente else 0
                }
            }.onFailure { err ->
                _mensajeError.value = err.message
            }
            _cargando.value = false
        }
    }

    fun responderPregunta(idAlternativa: Int) {
        val intento = _intentoActual.value ?: return
        val lista = _preguntas.value
        val idx = _indicePregunta.value
        if (idx !in lista.indices) return

        val preg = lista[idx]
        if (preg.respondida) return

        viewModelScope.launch {
            _cargando.value = true
            val res = repository.responderPregunta(intento.idIntento, preg.idPregunta, idAlternativa)
            res.onSuccess {
                cargarPreguntasQuiet(intento.idIntento)
            }.onFailure { err ->
                _mensajeError.value = err.message
            }
            _cargando.value = false
        }
    }

    private suspend fun cargarPreguntasQuiet(idIntento: Int) {
        val res = repository.obtenerPreguntasIntento(idIntento)
        res.onSuccess { lista ->
            _preguntas.value = lista
        }
    }

    fun seleccionarIndice(idx: Int) {
        if (idx in _preguntas.value.indices) {
            _indicePregunta.value = idx
        }
    }

    fun siguientePregunta() {
        if (_indicePregunta.value < _preguntas.value.size - 1) {
            _indicePregunta.value++
        }
    }

    fun anteriorPregunta() {
        if (_indicePregunta.value > 0) {
            _indicePregunta.value--
        }
    }

    fun finalizarEnsayo() {
        val intento = _intentoActual.value ?: return
        viewModelScope.launch {
            _cargando.value = true
            val res = repository.finalizarIntento(intento.idIntento)
            res.onSuccess { intentoFin ->
                _intentoActual.value = intentoFin
                cargarResultado(intentoFin.idIntento)
            }.onFailure { err ->
                _mensajeError.value = err.message
            }
            _cargando.value = false
        }
    }

    fun cargarResultado(idIntento: Int) {
        viewModelScope.launch {
            val res = repository.obtenerResultado(idIntento)
            res.onSuccess { resDto ->
                _resultado.value = resDto
            }
        }
    }

    fun cargarRevision(idIntento: Int) {
        viewModelScope.launch {
            _cargando.value = true
            val res = repository.obtenerRevision(idIntento)
            res.onSuccess { revDto ->
                _revision.value = revDto
            }.onFailure { err ->
                _mensajeError.value = err.message
            }
            _cargando.value = false
        }
    }

    // Limpiar resultado e intento finalizado para regresar a la lista de simulacros
    fun volverAListaEnsayos() {
        _intentoActual.value = null
        _preguntas.value = emptyList()
        _indicePregunta.value = 0
        _resultado.value = null
        _revision.value = null
        _mensajeError.value = null
        cargarEnsayos()
    }

    // Reiniciar completamente el estado del intento al cambiar de cuenta o cerrar sesion
    fun resetearEstado() {
        _intentoActual.value = null
        _preguntas.value = emptyList()
        _indicePregunta.value = 0
        _resultado.value = null
        _revision.value = null
        _mensajeError.value = null
    }

    fun limpiarError() {
        _mensajeError.value = null
    }
}
