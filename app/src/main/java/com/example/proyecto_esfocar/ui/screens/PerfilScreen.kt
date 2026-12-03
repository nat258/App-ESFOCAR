package com.example.proyecto_esfocar.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.proyecto_esfocar.R
import com.example.proyecto_esfocar.model.Usuario
import com.example.proyecto_esfocar.ui.components.EsfocarBottomBar
import com.example.proyecto_esfocar.ui.components.EsfocarTopBar
import com.example.proyecto_esfocar.viewmodel.PerfilViewModel
import java.io.File
import java.io.FileOutputStream

fun guardarBitmapEnCache(context: Context, bitmap: Bitmap): String {
    val archivo = File(context.cacheDir, "foto_perfil_${System.currentTimeMillis()}.jpg")
    FileOutputStream(archivo).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    return Uri.fromFile(archivo).toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    usuario: Usuario,
    viewModel: PerfilViewModel,
    onVolver: () -> Unit,
    onIrADocumentos: () -> Unit,
    onIrAConfiguraciones: () -> Unit
) {
    val context = LocalContext.current

    val primerNombre by viewModel.primerNombre.collectAsState()
    val segundoNombre by viewModel.segundoNombre.collectAsState()
    val primerApellido by viewModel.primerApellido.collectAsState()
    val segundoApellido by viewModel.segundoApellido.collectAsState()
    val email by viewModel.email.collectAsState()
    val telefono by viewModel.telefono.collectAsState()
    val rut by viewModel.rut.collectAsState()
    val fechaNacimiento by viewModel.fechaNacimiento.collectAsState()
    val direccion by viewModel.direccion.collectAsState()
    val fotoPerfil by viewModel.fotoPerfil.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()
    val guardando by viewModel.guardando.collectAsState()

    var mostrarOpcionesFoto by remember { mutableStateOf(false) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    val galeriaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.cambiarFotoPerfil(it.toString()) }
    }

    val camaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        bitmap?.let {
            val uriString = guardarBitmapEnCache(context, it)
            viewModel.cambiarFotoPerfil(uriString)
        }
    }

    LaunchedEffect(usuario.id) {
        viewModel.cargarUsuario(usuario)
        viewModel.cargarPerfilRemoto()
    }

    Scaffold(
        topBar = { EsfocarTopBar("Mi perfil", onBackClick = onVolver) },
        bottomBar = {
            EsfocarBottomBar(
                rutaActual = "perfil",
                onIrAHome = onVolver,
                onIrAPerfil = { },
                onIrADocumentos = onIrADocumentos,
                onIrAConfiguraciones = onIrAConfiguraciones
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = "Mis datos personales",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                AsyncImage(
                    model = if (fotoPerfil.isNotBlank()) fotoPerfil else R.drawable.escudo_esfocar_app,
                    contentDescription = "Foto de Perfil",
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable(enabled = !guardando) { mostrarOpcionesFoto = true },
                    contentScale = ContentScale.Crop
                )

                FloatingActionButton(
                    onClick = { if (!guardando) mostrarOpcionesFoto = true },
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Text("📷")
                }
            }

            TextButton(
                onClick = { if (!guardando) mostrarOpcionesFoto = true },
                enabled = !guardando
            ) {
                Text("Cambiar foto de perfil")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. RUT (Solo Lectura)
            OutlinedTextField(
                value = rut,
                onValueChange = { },
                label = { Text("RUT (No editable)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = false
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Correo (Solo Lectura)
            OutlinedTextField(
                value = email,
                onValueChange = { },
                label = { Text("Correo electronico (No editable)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = false
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Primer Nombre
            OutlinedTextField(
                value = primerNombre,
                onValueChange = viewModel::cambiarPrimerNombre,
                label = { Text("Primer Nombre *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !guardando
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Segundo Nombre
            OutlinedTextField(
                value = segundoNombre,
                onValueChange = viewModel::cambiarSegundoNombre,
                label = { Text("Segundo Nombre (Opcional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !guardando
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Primer Apellido
            OutlinedTextField(
                value = primerApellido,
                onValueChange = viewModel::cambiarPrimerApellido,
                label = { Text("Primer Apellido *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !guardando
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 6. Segundo Apellido
            OutlinedTextField(
                value = segundoApellido,
                onValueChange = viewModel::cambiarSegundoApellido,
                label = { Text("Segundo Apellido (Opcional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !guardando
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 7. Telefono
            OutlinedTextField(
                value = telefono,
                onValueChange = viewModel::cambiarTelefono,
                label = { Text("Telefono") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !guardando
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 8. Fecha de Nacimiento con Selector
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = fechaNacimiento,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Fecha de nacimiento") },
                    placeholder = { Text("DD/MM/AAAA") },
                    trailingIcon = {
                        IconButton(
                            onClick = { if (!guardando) mostrarDatePicker = true },
                            enabled = !guardando
                        ) {
                            Text("📅")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !guardando
                )
                if (!guardando) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { mostrarDatePicker = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 9. Direccion
            OutlinedTextField(
                value = direccion,
                onValueChange = viewModel::cambiarDireccion,
                label = { Text("Direccion") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !guardando
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (mensaje.isNotBlank()) {
                Text(
                    text = mensaje,
                    color = if (mensaje.contains("exito", ignoreCase = true) || mensaje.contains("correctamente", ignoreCase = true)) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            Button(
                onClick = viewModel::guardarCambios,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = !guardando
            ) {
                if (guardando) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text("Guardar cambios")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier.fillMaxWidth(),
                enabled = !guardando
            ) {
                Text("Volver al inicio")
            }
        }

        if (mostrarOpcionesFoto) {
            AlertDialog(
                onDismissRequest = { mostrarOpcionesFoto = false },
                title = { Text("Foto de Perfil") },
                text = { Text("¿Desde donde deseas obtener tu foto?") },
                confirmButton = {
                    TextButton(onClick = {
                        mostrarOpcionesFoto = false
                        camaraLauncher.launch(null)
                    }) {
                        Text("📸 Tomar Foto")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        mostrarOpcionesFoto = false
                        galeriaLauncher.launch("image/*")
                    }) {
                        Text("🖼️ Galeria")
                    }
                }
            )
        }

        if (mostrarDatePicker) {
            DatePickerDialog(
                onDismissRequest = { mostrarDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { milis ->
                            viewModel.cambiarFechaNacimiento(formatearFechaMilisegundos(milis))
                        }
                        mostrarDatePicker = false
                    }) {
                        Text("Aceptar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { mostrarDatePicker = false }) {
                        Text("Cancelar")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }
    }
}
