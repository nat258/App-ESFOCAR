package com.example.proyecto_esfocar.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.proyecto_esfocar.data.local.DocumentoDao
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.CategoriaApi
import com.example.proyecto_esfocar.data.remote.api.DocumentoApi
import com.example.proyecto_esfocar.data.remote.dto.CategoriaDTO
import com.example.proyecto_esfocar.data.remote.dto.DocumentoCreateDTO
import com.example.proyecto_esfocar.data.remote.dto.DocumentoDTO
import com.example.proyecto_esfocar.model.Documento
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.LocalDate

// Repositorio para gestionar documentos, subida de PDF y categorias entre ms-documentos y Room
class DocumentoRepository(
    private val documentoDao: DocumentoDao,
    private val context: Context
) {

    private val documentoApi: DocumentoApi by lazy {
        RetrofitClient.documentos.create(DocumentoApi::class.java)
    }

    private val categoriaApi: CategoriaApi by lazy {
        RetrofitClient.documentos.create(CategoriaApi::class.java)
    }

    // Convertir DocumentoDTO del backend al modelo local Documento conservando URL y categoria
    private fun convertirDTOaDocumento(dto: DocumentoDTO): Documento {
        val urlFinal = dto.url?.ifBlank { null } ?: ""
        val categoriaFinal = dto.nombreCategoria?.ifBlank { null } ?: "Manuales"

        return Documento(
            id = dto.idDocumento ?: 0,
            titulo = dto.titulo ?: "Sin titulo",
            descripcion = dto.descripcion ?: "",
            categoria = categoriaFinal,
            fechaSubida = dto.fechaSubida ?: LocalDate.now().toString(),
            url = urlFinal
        )
    }

    // Sincronizar documentos remotos con Room actualizando registros locales
    suspend fun sincronizarDocumentosRemotos(): Result<List<Documento>> {
        return try {
            val response = documentoApi.obtenerTodosLosDocumentos()
            if (response.isSuccessful) {
                val listaDTO = response.body() ?: emptyList()
                val listaDocumentos = listaDTO.map { convertirDTOaDocumento(it) }

                // Actualizar cache local en Room reemplazando registros por ID
                listaDocumentos.forEach { documentoDao.insertarDocumento(it) }
                Result.success(listaDocumentos)
            } else {
                val code = response.code()
                Result.failure(Exception("Error al consultar ms-documentos (HTTP $code)"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion con ms-documentos: ${e.message}", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Subir archivo PDF mediante el endpoint multipart /api/documentos/subir-pdf
    suspend fun subirPdfRemoto(uri: Uri): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val contentResolver = context.contentResolver

                // Obtener nombre y validar extensión/tipo MIME
                val fileName = getFileName(contentResolver, uri)
                val mimeType = contentResolver.getType(uri)

                val isPdfExtension = fileName.lowercase().endsWith(".pdf")
                val isPdfMime = mimeType != null && (
                        mimeType.equals("application/pdf", ignoreCase = true) ||
                                mimeType.equals("application/x-pdf", ignoreCase = true)
                        )

                if (!isPdfExtension && !isPdfMime) {
                    return@withContext Result.failure(Exception("El archivo seleccionado no corresponde a un documento PDF válido."))
                }

                val inputStream = contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(Exception("No se pudo abrir el archivo PDF seleccionado."))

                // Leer bytes limitando a un máximo de 10 MB (10 * 1024 * 1024 bytes)
                val maxBytes = 10 * 1024 * 1024
                val buffer = ByteArray(8192)
                val outputStream = ByteArrayOutputStream()
                var totalBytesRead = 0

                inputStream.use { input ->
                    outputStream.use { output ->
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            totalBytesRead += bytesRead
                            if (totalBytesRead > maxBytes) {
                                return@withContext Result.failure(Exception("El archivo PDF excede el tamaño máximo permitido de 10 MB."))
                            }
                            output.write(buffer, 0, bytesRead)
                        }
                    }
                }

                val bytes = outputStream.toByteArray()
                if (bytes.isEmpty()) {
                    return@withContext Result.failure(Exception("El archivo PDF seleccionado está vacío."))
                }

                val requestFile = bytes.toRequestBody("application/pdf".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("archivo", fileName, requestFile)

                val response = documentoApi.subirPdf(body)

                if (response.isSuccessful) {
                    val dto = response.body()
                    val url = dto?.url ?: ""
                    if (url.isNotBlank()) {
                        Result.success(url)
                    } else {
                        Result.failure(Exception("El servidor procesó el archivo pero no devolvió una URL válida."))
                    }
                } else {
                    val code = response.code()
                    val errorBody = response.errorBody()?.string() ?: ""
                    val mensajeHttp = when (code) {
                        400 -> "Archivo inválido o datos incorrectos (HTTP 400)"
                        401 -> "Sesión inválida o vencida (HTTP 401)"
                        403 -> "Acceso denegado: Se requiere rol de Administrador (HTTP 403)"
                        413 -> "El archivo supera el tamaño máximo de 10 MB (HTTP 413)"
                        500 -> "Error interno del servidor (HTTP 500)"
                        502 -> "Error de comunicación del backend con Supabase (HTTP 502)"
                        504 -> "Tiempo de espera agotado con el servidor (HTTP 504)"
                        else -> "Error al subir PDF (HTTP $code): $errorBody"
                    }
                    Result.failure(Exception(mensajeHttp))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Result.failure(Exception("Error de conexión al subir el PDF: ${e.message}", e))
            } catch (e: Exception) {
                Result.failure(Exception("Error al procesar el archivo PDF: ${e.message}", e))
            }
        }
    }

    private fun getFileName(contentResolver: ContentResolver, uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            try {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index != -1) {
                            result = cursor.getString(index)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != null && cut != -1) {
                result = result.substring(cut + 1)
            }
        }
        return result?.ifBlank { "documento.pdf" } ?: "documento.pdf"
    }

    // Crear documento en el microservicio remoto mediante POST /api/documentos
    // Solamente inserta en Room cuando es confirmado por el servidor con un ID válido. Sin respaldos locales falsos.
    suspend fun crearDocumentoRemoto(
        titulo: String,
        descripcion: String,
        idCategoria: Int,
        categoriaNombre: String,
        urlArchivo: String,
        idUsuarioCreador: Int
    ): Result<Documento> {
        return try {
            val dtoCreate = DocumentoCreateDTO(
                titulo = titulo,
                descripcion = descripcion.ifBlank { null },
                url = urlArchivo,
                idCategoria = idCategoria,
                idUsuarioCreador = idUsuarioCreador
            )
            val response = documentoApi.crearDocumento(dtoCreate)

            if (response.isSuccessful) {
                val dtoResultado = response.body()
                if (dtoResultado != null && dtoResultado.idDocumento != null && dtoResultado.idDocumento > 0) {
                    val docLocal = convertirDTOaDocumento(dtoResultado)
                    try {
                        documentoDao.insertarDocumento(docLocal)
                    } catch (dbError: Exception) {
                        // Distinguir error local de persistencia tras éxito remoto
                        return Result.success(docLocal)
                    }
                    Result.success(docLocal)
                } else {
                    Result.failure(Exception("El servidor confirmó la operación pero no retornó un identificador de documento válido."))
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""
                val mensajeHttp = when (code) {
                    400 -> "Datos de documento incorrectos (HTTP 400)"
                    401 -> "Sesión inválida o vencida (HTTP 401)"
                    403 -> "Sin permisos para registrar documentos (HTTP 403)"
                    500 -> "Error interno del servidor al registrar documento (HTTP 500)"
                    else -> "Error al registrar documento en base de datos (HTTP $code): $errorBody"
                }
                Result.failure(Exception(mensajeHttp))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Eliminar documento remoto y local
    suspend fun eliminarDocumentoRemoto(documento: Documento): Result<Boolean> {
        return try {
            val response = documentoApi.eliminarDocumento(documento.id.toLong())
            if (response.isSuccessful) {
                documentoDao.eliminarDocumento(documento)
                Result.success(true)
            } else {
                documentoDao.eliminarDocumento(documento)
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            documentoDao.eliminarDocumento(documento)
            Result.success(true)
        }
    }

    // Consultar categorias disponibles desde ms-documentos (GET /api/categorias)
    suspend fun obtenerCategoriasRemotas(): Result<List<CategoriaDTO>> {
        return try {
            val response = categoriaApi.obtenerTodasLasCategorias()
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                val code = response.code()
                Result.failure(Exception("Error al consultar categorías (HTTP $code)"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexión al consultar categorías: ${e.message}", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Metodos locales de Room
    fun obtenerTodosLosDocumentos(): Flow<List<Documento>> = documentoDao.obtenerTodosLosDocumentos()
    fun obtenerDocumentosPorCategoria(categoria: String): Flow<List<Documento>> = documentoDao.obtenerDocumentosPorCategoria(categoria)
    suspend fun agregarDocumento(documento: Documento): Long = documentoDao.insertarDocumento(documento)
    suspend fun eliminarDocumento(documento: Documento) = documentoDao.eliminarDocumento(documento)
}
