package com.example.proyecto_esfocar.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.remote.dto.*
import com.example.proyecto_esfocar.data.repository.EvaluacionesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HistorialProgresoViewModel(
    private val repository: EvaluacionesRepository
) : ViewModel() {

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeError = MutableStateFlow<String?>(null)
    val mensajeError: StateFlow<String?> = _mensajeError.asStateFlow()

    private val _historial = MutableStateFlow<List<HistorialItemDTO>>(emptyList())
    val historial: StateFlow<List<HistorialItemDTO>> = _historial.asStateFlow()

    private val _progreso = MutableStateFlow<ProgresoDTO?>(null)
    val progreso: StateFlow<ProgresoDTO?> = _progreso.asStateFlow()

    private val _categorias = MutableStateFlow<List<CategoriaProgresoDTO>>(emptyList())
    val categorias: StateFlow<List<CategoriaProgresoDTO>> = _categorias.asStateFlow()

    private val _evolucion = MutableStateFlow<List<EvolucionItemDTO>>(emptyList())
    val evolucion: StateFlow<List<EvolucionItemDTO>> = _evolucion.asStateFlow()

    init {
        cargarTodo()
    }

    fun cargarTodo() {
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            val resHistorial = repository.obtenerHistorial()
            resHistorial.onSuccess { _historial.value = it }
                .onFailure { _mensajeError.value = it.message }

            val resProgreso = repository.obtenerProgreso()
            resProgreso.onSuccess { _progreso.value = it }

            val resCat = repository.obtenerProgresoCategorias()
            resCat.onSuccess { _categorias.value = it }

            val resEvo = repository.obtenerEvolucion()
            resEvo.onSuccess { _evolucion.value = it }

            _cargando.value = false
        }
    }
}
