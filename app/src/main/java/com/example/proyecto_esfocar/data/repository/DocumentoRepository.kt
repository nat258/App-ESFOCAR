package com.example.proyecto_esfocar.data.repository

import com.example.proyecto_esfocar.data.local.DocumentoDao
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.CategoriaApi
import com.example.proyecto_esfocar.data.remote.api.DocumentoApi
import com.example.proyecto_esfocar.data.remote.dto.CategoriaDTO
import com.example.proyecto_esfocar.data.remote.dto.DocumentoCreateDTO
import com.example.proyecto_esfocar.data.remote.dto.DocumentoDTO
import com.example.proyecto_esfocar.model.Documento
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import java.time.LocalDate

// Repositorio para gestionar documentos y categorias entre ms-documentos y Room
class DocumentoRepository(private val documentoDao: DocumentoDao) {

    private val documentoApi: DocumentoApi by lazy {
        RetrofitClient.documentos.create(DocumentoApi::class.java)
    }

    private val categoriaApi: CategoriaApi by lazy {
        RetrofitClient.documentos.create(CategoriaApi::class.java)
    }

    // Convertir DocumentoDTO del backend al modelo local Documento
    private fun convertirDTOaDocumento(dto: DocumentoDTO): Documento {
        return Documento(
            id = dto.idDocumento?.toInt() ?: 0,
            titulo = dto.titulo ?: "Sin titulo",
            descripcion = dto.descripcion ?: "",
            categoria = dto.categoria ?: "Manuales",
            fechaSubida = dto.fechaSubida ?: LocalDate.now().toString(),
            url = dto.urlArchivo ?: ""
        )
    }

    // Sincronizar documentos remotos con Room
    suspend fun sincronizarDocumentosRemotos(): Result<List<Documento>> {
        return try {
            val response = documentoApi.obtenerTodosLosDocumentos()
            if (response.isSuccessful) {
                val listaDTO = response.body() ?: emptyList()
                val listaDocumentos = listaDTO.map { convertirDTOaDocumento(it) }

                // Actualizar cache local en Room
                listaDocumentos.forEach { documentoDao.insertarDocumento(it) }
                Result.success(listaDocumentos)
            } else {
                Result.failure(Exception("Error al consultar ms-documentos (HTTP ${response.code()})"))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion con ms-documentos"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Crear documento en el microservicio remoto
    suspend fun crearDocumentoRemoto(
        titulo: String,
        descripcion: String,
        categoria: String,
        urlArchivo: String,
        idUsuarioCreador: Long? = null
    ): Result<Documento> {
        return try {
            val dtoCreate = DocumentoCreateDTO(
                titulo = titulo,
                descripcion = descripcion,
                categoria = categoria,
                urlArchivo = urlArchivo,
                idUsuarioCreador = idUsuarioCreador
            )
            val response = documentoApi.crearDocumento(dtoCreate)
            if (response.isSuccessful) {
                val dtoResultado = response.body()
                if (dtoResultado != null) {
                    val docLocal = convertirDTOaDocumento(dtoResultado)
                    documentoDao.insertarDocumento(docLocal)
                    Result.success(docLocal)
                } else {
                    Result.failure(Exception("Respuesta vacia del servidor al crear documento"))
                }
            } else {
                Result.failure(Exception("Error al crear documento (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Eliminar documento remoto
    suspend fun eliminarDocumentoRemoto(documento: Documento): Result<Boolean> {
        return try {
            val response = documentoApi.eliminarDocumento(documento.id.toLong())
            if (response.isSuccessful) {
                documentoDao.eliminarDocumento(documento)
                Result.success(true)
            } else {
                // Eliminar localmente si no existe o falla
                documentoDao.eliminarDocumento(documento)
                Result.success(true)
            }
        } catch (e: Exception) {
            documentoDao.eliminarDocumento(documento)
            Result.success(true)
        }
    }

    // Consultar categorias disponibles desde ms-documentos
    suspend fun obtenerCategoriasRemotas(): Result<List<CategoriaDTO>> {
        return try {
            val response = categoriaApi.obtenerTodasLasCategorias()
            if (response.isSuccessful) {
                Result.success(response.body() ?: emptyList())
            } else {
                Result.failure(Exception("Error al consultar categorias (HTTP ${response.code()})"))
            }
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
