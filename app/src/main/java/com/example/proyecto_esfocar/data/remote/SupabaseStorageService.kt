package com.example.proyecto_esfocar.data.remote

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID

// Servicio para subir archivos PDF a Supabase Storage y obtener la URL publica
class SupabaseStorageService(private val context: Context) {

    private val client = OkHttpClient()
    private val bucketName = "documentos-esfocar"

    // Subir archivo PDF a Supabase Storage y retornar URL publica
    suspend fun subirPdf(uri: Uri): Result<String> {
        return try {
            val urlBase = com.example.proyecto_esfocar.BuildConfig.SUPABASE_URL.trimEnd('/')
            val apiKey = com.example.proyecto_esfocar.BuildConfig.SUPABASE_PUBLISHABLE_KEY

            if (urlBase.isBlank() || apiKey.isBlank()) {
                return Result.failure(Exception("Configuracion de Supabase no disponible"))
            }

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("No se pudo abrir el archivo PDF seleccionado"))

            val bytes = inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) {
                return Result.failure(Exception("El archivo PDF seleccionado esta vacio"))
            }

            // Generar un nombre unico de archivo para Supabase
            val nombreLimpio = uri.lastPathSegment?.substringAfterLast("/")?.replace(" ", "_") ?: "documento.pdf"
            val fileName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}_$nombreLimpio"

            val uploadUrl = "$urlBase/storage/v1/object/$bucketName/$fileName"
            val requestBody = bytes.toRequestBody("application/pdf".toMediaTypeOrNull())

            val request = Request.Builder()
                .url(uploadUrl)
                .addHeader("apikey", apiKey)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("x-upsert", "true")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful || response.code == 200 || response.code == 201) {
                val publicUrl = "$urlBase/storage/v1/object/public/$bucketName/$fileName"
                Result.success(publicUrl)
            } else {
                val errorBody = response.body?.string() ?: ""
                Result.failure(Exception("Error al subir PDF a Supabase (HTTP ${response.code}): $errorBody"))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Error de conexion al subir archivo a Supabase"))
        } catch (e: Exception) {
            Result.failure(Exception("Error al procesar la subida del PDF"))
        }
    }
}
