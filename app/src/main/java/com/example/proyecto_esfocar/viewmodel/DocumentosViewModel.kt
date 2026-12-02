package com.example.proyecto_esfocar.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.repository.DocumentoRepository
import com.example.proyecto_esfocar.model.Documento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

// ViewModel para la consulta, creacion y eliminacion de documentos con ms-documentos
class DocumentosViewModel(private val repository: DocumentoRepository) : ViewModel() {

    val documentos: StateFlow<List<Documento>> = repository.obtenerTodosLosDocumentos()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeError = MutableStateFlow<String?>(null)
    val mensajeError: StateFlow<String?> = _mensajeError.asStateFlow()

    init {
        sincronizarDocumentos()
    }

    // Sincronizar lista de documentos con ms-documentos
    fun sincronizarDocumentos() {
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            val resultado = repository.sincronizarDocumentosRemotos()
            resultado.onFailure { error ->
                _mensajeError.value = error.message
            }

            _cargando.value = false
        }
    }

    // Agregar documento remoto y sincronizar en Room
    fun agregarDocumento(
        titulo: String,
        descripcion: String,
        categoria: String,
        urlArchivo: String,
        idUsuarioCreador: Long? = null
    ) {
        viewModelScope.launch {
            _cargando.value = true

            val resultadoRemoto = repository.crearDocumentoRemoto(
                titulo = titulo,
                descripcion = descripcion,
                categoria = categoria,
                urlArchivo = urlArchivo,
                idUsuarioCreador = idUsuarioCreador
            )

            resultadoRemoto.onSuccess {
                _mensajeError.value = null
            }.onFailure {
                // Si falla ms-documentos, guardar localmente en Room
                val nuevoDoc = Documento(
                    titulo = titulo,
                    descripcion = descripcion,
                    categoria = categoria,
                    fechaSubida = LocalDate.now().toString(),
                    url = urlArchivo
                )
                repository.agregarDocumento(nuevoDoc)
                _mensajeError.value = "Documento guardado localmente"
            }

            _cargando.value = false
        }
    }

    // Eliminar documento remoto y local
    fun eliminarDocumento(documento: Documento) {
        viewModelScope.launch {
            repository.eliminarDocumentoRemoto(documento)
        }
    }

    fun limpiarMensajeError() {
        _mensajeError.value = null
    }
}
