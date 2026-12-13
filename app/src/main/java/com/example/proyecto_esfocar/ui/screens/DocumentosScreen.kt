package com.example.proyecto_esfocar.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.proyecto_esfocar.R
import com.example.proyecto_esfocar.ui.components.DocumentoItem
import com.example.proyecto_esfocar.ui.components.EsfocarBottomBar
import com.example.proyecto_esfocar.ui.components.EsfocarTopBar
import com.example.proyecto_esfocar.viewmodel.DocumentosViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentosScreen(
    viewModel: DocumentosViewModel,
    puedeSubirDocumentos: Boolean = false,
    puedeEliminarDocumentos: Boolean = false,
    onVolver: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrAConfiguraciones: () -> Unit
) {
    val context = LocalContext.current

    fun abrirPDF(url: String) {
        if (url.isBlank()) {
            Toast.makeText(context, "Este documento no tiene un PDF adjunto", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val uri = Uri.parse(url)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo abrir el PDF.", Toast.LENGTH_LONG).show()
        }
    }

    val documentos by viewModel.documentos.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val mensajeError by viewModel.mensajeError.collectAsState()
    val categoriasRemotas by viewModel.categorias.collectAsState()
    val subidaExitosa by viewModel.subidaExitosa.collectAsState()

    var mostrarDialogo by remember { mutableStateOf(false) }
    var tituloInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var catInput by remember { mutableStateOf("") }
    var categoriaExpandida by remember { mutableStateOf(false) }
    var archivoSeleccionado by remember { mutableStateOf<Uri?>(null) }
    var nombreArchivo by remember { mutableStateOf("") }

    // Seleccionar por defecto la primera categoria cuando se carguen desde ms-documentos
    LaunchedEffect(categoriasRemotas) {
        if (categoriasRemotas.isNotEmpty() && catInput.isBlank()) {
            catInput = categoriasRemotas.first().nombre ?: ""
        }
    }

    // Cerrar y limpiar formulario únicamente cuando el registro remoto se haya confirmado
    LaunchedEffect(subidaExitosa) {
        if (subidaExitosa) {
            tituloInput = ""
            descInput = ""
            nombreArchivo = ""
            archivoSeleccionado = null
            mostrarDialogo = false
            viewModel.resetSubidaExitosa()
            Toast.makeText(context, "Documento subido y registrado exitosamente", Toast.LENGTH_SHORT).show()
        }
    }

    val selectorPDF = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                archivoSeleccionado = uri
                nombreArchivo = uri.lastPathSegment?.substringAfterLast("/") ?: "PDF seleccionado"
            } catch (e: SecurityException) {
                archivoSeleccionado = uri
                nombreArchivo = uri.lastPathSegment?.substringAfterLast("/") ?: "PDF seleccionado"
            }
        }
    }

    Scaffold(
        topBar = { EsfocarTopBar("Documentos de Estudio", onBackClick = onVolver) },
        bottomBar = {
            EsfocarBottomBar(
                rutaActual = "documentos",
                onIrAHome = onVolver,
                onIrAPerfil = onIrAPerfil,
                onIrADocumentos = { },
                onIrAConfiguraciones = onIrAConfiguraciones
            )
        },
        floatingActionButton = {
            if (puedeSubirDocumentos) {
                FloatingActionButton(
                    onClick = { mostrarDialogo = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = "Añadir documento")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Banner Institucional con el Escudo de ESFOCAR
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.escudo_esfocar_app),
                        contentDescription = "Escudo ESFOCAR",
                        modifier = Modifier.size(52.dp),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "Recursos de Estudio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Consulta manuales, reglamentos y guías oficiales.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            if (mensajeError != null) {
                Text(
                    text = mensajeError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (cargando && documentos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            if (documentos.isEmpty() && !cargando) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay documentos disponibles",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(documentos) { doc ->
                        DocumentoItem(
                            documento = doc,
                            esAdministrador = puedeEliminarDocumentos,
                            onDeleteClick = { viewModel.eliminarDocumento(it) },
                            onAbrirClick = { documento -> abrirPDF(documento.url) }
                        )
                    }
                }
            }
        }

        if (mostrarDialogo) {
            AlertDialog(
                onDismissRequest = { if (!cargando) mostrarDialogo = false },
                title = { Text("Nuevo documento") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectorPDF.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            enabled = !cargando
                        ) {
                            Icon(imageVector = Icons.Filled.AttachFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Seleccionar archivo PDF")
                        }

                        if (nombreArchivo.isNotBlank()) {
                            Text(text = "Archivo: $nombreArchivo", style = MaterialTheme.typography.bodySmall)
                        }

                        OutlinedTextField(
                            value = tituloInput,
                            onValueChange = { tituloInput = it },
                            label = { Text("Título *") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !cargando
                        )

                        OutlinedTextField(
                            value = descInput,
                            onValueChange = { descInput = it },
                            label = { Text("Descripción") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !cargando
                        )

                        // Selector Desplegable de Categorias Reales cargadas desde ms-documentos
                        ExposedDropdownMenuBox(
                            expanded = categoriaExpandida,
                            onExpandedChange = { if (!cargando) categoriaExpandida = !categoriaExpandida },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = catInput,
                                onValueChange = { },
                                readOnly = true,
                                label = { Text("Categoría *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoriaExpandida) },
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                enabled = !cargando
                            )
                            ExposedDropdownMenu(
                                expanded = categoriaExpandida,
                                onDismissRequest = { categoriaExpandida = false }
                            ) {
                                if (categoriasRemotas.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No hay categorías disponibles") },
                                        onClick = { categoriaExpandida = false }
                                    )
                                } else {
                                    categoriasRemotas.forEach { catDto ->
                                        val nombreCat = catDto.nombre ?: "Sin nombre"
                                        DropdownMenuItem(
                                            text = { Text(nombreCat) },
                                            onClick = {
                                                catInput = nombreCat
                                                categoriaExpandida = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (cargando) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Subiendo PDF y registrando documento...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (tituloInput.isNotBlank() && catInput.isNotBlank() && archivoSeleccionado != null) {
                                viewModel.agregarDocumentoConPdf(
                                    titulo = tituloInput.trim(),
                                    descripcion = descInput.trim(),
                                    categoriaNombre = catInput.trim(),
                                    uriPdf = archivoSeleccionado
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        enabled = tituloInput.isNotBlank() && catInput.isNotBlank() && archivoSeleccionado != null && !cargando
                    ) {
                        if (cargando) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("Subir y Guardar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { if (!cargando) mostrarDialogo = false },
                        modifier = Modifier.heightIn(min = 48.dp),
                        enabled = !cargando
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}
