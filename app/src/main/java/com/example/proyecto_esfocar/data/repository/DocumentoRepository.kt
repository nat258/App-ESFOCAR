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
                if (dtoResultado != null) {
                    val docLocal = convertirDTOaDocumento(dtoResultado)
                    documentoDao.insertarDocumento(docLocal)
                    Result.success(docLocal)
                } else {
                    val docLocal = Documento(
                        titulo = titulo,
                        descripcion = descripcion,
                        categoria = categoriaNombre,
                        fechaSubida = LocalDate.now().toString(),
                        url = urlArchivo
                    )
                    documentoDao.insertarDocumento(docLocal)
                    Result.success(docLocal)
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: ""
                Result.failure(Exception("Error al crear documento en ms-documentos (HTTP ${response.code()}): $errorBody"))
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
