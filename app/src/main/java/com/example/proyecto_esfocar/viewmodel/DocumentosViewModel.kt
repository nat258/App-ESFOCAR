package com.example.proyecto_esfocar.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.remote.dto.CategoriaDTO
import com.example.proyecto_esfocar.data.repository.DocumentoRepository
import com.example.proyecto_esfocar.model.Documento
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ViewModel para la gestion de documentos de estudio
class DocumentosViewModel(
    private val repository: DocumentoRepository,
    private val tokenManager: TokenManager? = null
) : ViewModel() {

    val documentos: StateFlow<List<Documento>> =
        repository.obtenerTodosLosDocumentos()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensajeError = MutableStateFlow<String?>(null)
    val mensajeError: StateFlow<String?> = _mensajeError.asStateFlow()

    private val _subidaExitosa = MutableStateFlow(false)
    val subidaExitosa: StateFlow<Boolean> = _subidaExitosa.asStateFlow()

    private val _categorias =
        MutableStateFlow<List<CategoriaDTO>>(emptyList())

    val categorias: StateFlow<List<CategoriaDTO>> =
        _categorias.asStateFlow()

    init {
        sincronizarDocumentos()
        cargarCategorias()
    }

    fun resetSubidaExitosa() {
        _subidaExitosa.value = false
    }

    // Consultar categorias disponibles desde ms-documentos (GET /api/categorias)
    fun cargarCategorias() {
        viewModelScope.launch {
            val resultado = repository.obtenerCategoriasRemotas()

            resultado.onSuccess { lista ->
                _categorias.value = lista
                _mensajeError.value = null
            }.onFailure { error ->
                _mensajeError.value = "Error al cargar categorías: ${error.message}"
            }
        }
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

    // Subir archivo PDF a ms-documentos y registrar documento en Neon
    fun agregarDocumentoConPdf(
        titulo: String,
        descripcion: String,
        categoriaNombre: String,
        uriPdf: Uri?
    ) {
        if (_cargando.value) return

        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null
            _subidaExitosa.value = false

            try {
                // 1. Validar que el título no esté vacío
                if (titulo.isBlank()) {
                    _mensajeError.value = "El título del documento es obligatorio"
                    return@launch
                }

                // 2 & 3. Validar y obtener el ID real de la categoría desde el backend
                val listaCat = _categorias.value
                val catEncontrada = listaCat.find {
                    it.nombre.equals(categoriaNombre, ignoreCase = true)
                }
                val idCat = catEncontrada?.idCategoria

                if (idCat == null || idCat <= 0) {
                    _mensajeError.value = "Debe seleccionar una categoría válida cargada desde el servidor"
                    return@launch
                }

                // 4. Validar que exista un PDF seleccionado
                if (uriPdf == null) {
                    _mensajeError.value = "Debe seleccionar un archivo PDF para subir"
                    return@launch
                }

                // 5. Validar que exista una sesión JWT activa
                if (tokenManager == null || !tokenManager.haySesionActiva()) {
                    _mensajeError.value = "Sesión no válida o vencida: Inicie sesión nuevamente"
                    return@launch
                }

                // 6. Obtener el ID real del usuario mediante TokenManager
                val idUserLogueado = tokenManager.obtenerUserId().toInt()
                if (idUserLogueado <= 0) {
                    _mensajeError.value = "Identificador de usuario no válido en la sesión actual"
                    return@launch
                }

                // 7. Validar que el rol sea ADMINISTRADOR o PROFESOR
                val rolUsuario = tokenManager.obtenerUserRole() ?: ""
                val esAdmin = rolUsuario.equals("ADMINISTRADOR", ignoreCase = true)
                val esProfesor = rolUsuario.equals("PROFESOR", ignoreCase = true)

                if (!esAdmin && !esProfesor) {
                    _mensajeError.value = "Acceso denegado: Se requiere rol de Profesor o Administrador para subir material"
                    return@launch
                }

                // 8 & 9. Subir el PDF mediante DocumentoRepository
                val resultadoSubida = repository.subirPdfRemoto(uriPdf)
                if (resultadoSubida.isFailure) {
                    _mensajeError.value = resultadoSubida.exceptionOrNull()?.message ?: "Error al subir el archivo PDF al servidor"
                    return@launch
                }

                val urlPublicaFinal = resultadoSubida.getOrDefault("")
                if (urlPublicaFinal.isBlank()) {
                    _mensajeError.value = "El servidor no retornó una URL válida para el archivo PDF"
                    return@launch
                }

                // 10 & 11. Registrar el documento en el backend ms-documentos
                val resultadoRemoto = repository.crearDocumentoRemoto(
                    titulo = titulo.trim(),
                    descripcion = descripcion.trim(),
                    idCategoria = idCat,
                    categoriaNombre = categoriaNombre,
                    urlArchivo = urlPublicaFinal,
                    idUsuarioCreador = idUserLogueado
                )

                resultadoRemoto.onSuccess {
                    _mensajeError.value = null
                    _subidaExitosa.value = true
                    sincronizarDocumentos()
                }.onFailure { error ->
                    _mensajeError.value = "El PDF se subió correctamente, pero falló el registro del documento: ${error.message}"
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mensajeError.value = "Error inesperado al procesar el documento: ${e.message}"
            } finally {
                _cargando.value = false
            }
        }
    }

    // Sobrecarga de compatibilidad
    fun agregarDocumento(
        titulo: String,
        descripcion: String,
        categoria: String,
        urlArchivo: String
    ) {
        val uri = if (
            urlArchivo.startsWith("content://") ||
            urlArchivo.startsWith("file://")
        ) {
            Uri.parse(urlArchivo)
        } else {
            null
        }

        if (uri != null) {
            agregarDocumentoConPdf(titulo, descripcion, categoria, uri)
        } else {
            _mensajeError.value = "Debe seleccionar un archivo PDF válido para adjuntar"
        }
    }

    // Eliminar documento remoto y local
    fun eliminarDocumento(documento: Documento) {
        val rolUsuario = tokenManager?.obtenerUserRole() ?: ""
        if (!rolUsuario.equals("ADMINISTRADOR", ignoreCase = true)) {
            _mensajeError.value = "Acceso denegado: Solo el Administrador puede eliminar documentos"
            return
        }

        viewModelScope.launch {
            repository.eliminarDocumentoRemoto(documento)
            sincronizarDocumentos()
        }
    }

    fun limpiarMensajeError() {
        _mensajeError.value = null
    }
}
