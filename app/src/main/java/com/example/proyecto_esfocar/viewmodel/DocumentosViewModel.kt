package com.example.proyecto_esfocar.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.remote.SupabaseStorageService
import com.example.proyecto_esfocar.data.remote.dto.CategoriaDTO
import com.example.proyecto_esfocar.data.repository.DocumentoRepository
import com.example.proyecto_esfocar.model.Documento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

// ViewModel para la consulta, creacion, subida a Supabase y eliminacion de documentos
class DocumentosViewModel(
    private val repository: DocumentoRepository,
    private val supabaseStorageService: SupabaseStorageService? = null,
    private val tokenManager: TokenManager? = null
) : ViewModel() {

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

    private val _categorias = MutableStateFlow<List<CategoriaDTO>>(emptyList())
    val categorias: StateFlow<List<CategoriaDTO>> = _categorias.asStateFlow()

    init {
        sincronizarDocumentos()
        cargarCategorias()
    }

    // Consultar categorias disponibles desde ms-documentos
    fun cargarCategorias() {
        viewModelScope.launch {
            val resultado = repository.obtenerCategoriasRemotas()
            resultado.onSuccess { lista ->
                if (lista.isNotEmpty()) {
                    _categorias.value = lista
                }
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

    // Subir PDF a Supabase Storage y despues registrar documento en ms-documentos
    fun agregarDocumentoConPdf(
        titulo: String,
        descripcion: String,
        categoriaNombre: String,
        uriPdf: Uri?
    ) {
        viewModelScope.launch {
            _cargando.value = true
            _mensajeError.value = null

            // 1. Validar que la categoria sea valida
            val listaCat = _categorias.value
            val catEncontrada = listaCat.find { it.nombre.equals(categoriaNombre, ignoreCase = true) }
            val idCat = catEncontrada?.idCategoria

            if (idCat == null || idCat <= 0) {
                _mensajeError.value = "Debe seleccionar una categoria valida cargada desde el servidor"
                _cargando.value = false
                return@launch
            }

            // 2. Validar que exista una sesion de usuario activa autenticada
            val idUserLogueado = tokenManager?.obtenerUserId()?.toInt() ?: -1
            if (idUserLogueado <= 0) {
                _mensajeError.value = "Sesion no valida: Inicie sesion nuevamente para registrar un documento"
                _cargando.value = false
                return@launch
            }

            var urlPublicaFinal = ""

            // 3. Subir archivo PDF a Supabase Storage
            if (uriPdf != null && supabaseStorageService != null) {
                val resultadoSubida = supabaseStorageService.subirPdf(uriPdf)
                if (resultadoSubida.isSuccess) {
                    urlPublicaFinal = resultadoSubida.getOrDefault("")
                } else {
                    _mensajeError.value = resultadoSubida.exceptionOrNull()?.message ?: "Error al subir PDF a Supabase"
                    _cargando.value = false
                    return@launch
                }
            }

            if (urlPublicaFinal.isBlank()) {
                _mensajeError.value = "Debe seleccionar un archivo PDF para subir"
                _cargando.value = false
                return@launch
            }

            // 4. Crear el registro en ms-documentos con IDs reales
            val resultadoRemoto = repository.crearDocumentoRemoto(
                titulo = titulo,
                descripcion = descripcion,
                idCategoria = idCat,
                categoriaNombre = categoriaNombre,
                urlArchivo = urlPublicaFinal,
                idUsuarioCreador = idUserLogueado
            )

            resultadoRemoto.onSuccess {
                _mensajeError.value = null
                sincronizarDocumentos()
            }.onFailure { error ->
                // Si falla la API remota, guardar respaldo en Room local
                val nuevoDoc = Documento(
                    titulo = titulo,
                    descripcion = descripcion,
                    categoria = categoriaNombre,
                    fechaSubida = LocalDate.now().toString(),
                    url = urlPublicaFinal
                )
                repository.agregarDocumento(nuevoDoc)
                _mensajeError.value = "Documento guardado localmente: ${error.message}"
            }

            _cargando.value = false
        }
    }

    // Sobrecarga de compatibilidad sin valores predeterminados silenciosos
    fun agregarDocumento(
        titulo: String,
        descripcion: String,
        categoria: String,
        urlArchivo: String
    ) {
        val uri = if (urlArchivo.startsWith("content://") || urlArchivo.startsWith("file://")) Uri.parse(urlArchivo) else null
        if (uri != null) {
            agregarDocumentoConPdf(titulo, descripcion, categoria, uri)
        } else {
            viewModelScope.launch {
                _cargando.value = true

                val catEncontrada = _categorias.value.find { it.nombre.equals(categoria, ignoreCase = true) }
                val idCat = catEncontrada?.idCategoria

                if (idCat == null || idCat <= 0) {
                    _mensajeError.value = "Debe seleccionar una categoria valida"
                    _cargando.value = false
                    return@launch
                }

                val idUser = tokenManager?.obtenerUserId()?.toInt() ?: -1
                if (idUser <= 0) {
                    _mensajeError.value = "Sesion no valida: Inicie sesion nuevamente"
                    _cargando.value = false
                    return@launch
                }

                repository.crearDocumentoRemoto(
                    titulo = titulo,
                    descripcion = descripcion,
                    idCategoria = idCat,
                    categoriaNombre = categoria,
                    urlArchivo = urlArchivo,
                    idUsuarioCreador = idUser
                )
                _cargando.value = false
            }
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
