package com.example.proyecto_esfocar.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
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
import com.example.proyecto_esfocar.ui.theme.AmarilloInstitucional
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
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = "Mi Perfil de Usuario",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Contenedor de Avatar con Boton Flotante
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                AsyncImage(
                    model = if (fotoPerfil.isNotBlank()) fotoPerfil else R.drawable.escudo_esfocar_app,
                    contentDescription = "Foto de Perfil",
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .border(3.dp, AmarilloInstitucional, CircleShape)
                        .clickable(enabled = !guardando) { mostrarOpcionesFoto = true },
                    contentScale = ContentScale.Crop
                )

                SmallFloatingActionButton(
                    onClick = { if (!guardando) mostrarOpcionesFoto = true },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = AmarilloInstitucional
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Cambiar foto",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            TextButton(
                onClick = { if (!guardando) mostrarOpcionesFoto = true },
                modifier = Modifier.heightIn(min = 48.dp),
                enabled = !guardando
            ) {
                Text(
                    text = "Cambiar foto de perfil",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // SECCION 1: DATOS DE CUENTA (SOLO LECTURA)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1. Cuenta e Identificación",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // 1. RUT (Solo Lectura)
                    OutlinedTextField(
                        value = rut,
                        onValueChange = { },
                        label = { Text("RUT (No editable)") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = false
                    )

                    // 2. Correo (Solo Lectura)
                    OutlinedTextField(
                        value = email,
                        onValueChange = { },
                        label = { Text("Correo Electrónico (No editable)") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = false
                    )
                }
            }

            // SECCION 2: DATOS PERSONALES EDITABLES
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "2. Nombres y Apellidos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // 3. Primer Nombre
                    OutlinedTextField(
                        value = primerNombre,
                        onValueChange = viewModel::cambiarPrimerNombre,
                        label = { Text("Primer Nombre *") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = !guardando
                    )

                    // 4. Segundo Nombre
                    OutlinedTextField(
                        value = segundoNombre,
                        onValueChange = viewModel::cambiarSegundoNombre,
                        label = { Text("Segundo Nombre (Opcional)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = !guardando
                    )

                    // 5. Primer Apellido
                    OutlinedTextField(
                        value = primerApellido,
                        onValueChange = viewModel::cambiarPrimerApellido,
                        label = { Text("Primer Apellido *") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = !guardando
                    )

                    // 6. Segundo Apellido
                    OutlinedTextField(
                        value = segundoApellido,
                        onValueChange = viewModel::cambiarSegundoApellido,
                        label = { Text("Segundo Apellido (Opcional)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = !guardando
                    )
                }
            }

            // SECCION 3: CONTACTO Y UBICACION
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "3. Contacto y Nacimiento",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // 7. Telefono
                    OutlinedTextField(
                        value = telefono,
                        onValueChange = viewModel::cambiarTelefono,
                        label = { Text("Teléfono (+569...)") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = !guardando
                    )

                    // 8. Fecha de Nacimiento con Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = fechaNacimiento,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Fecha de nacimiento") },
                            placeholder = { Text("DD/MM/AAAA") },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { if (!guardando) mostrarDatePicker = true },
                                    enabled = !guardando
                                ) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = "Seleccionar fecha")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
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

                    // 9. Direccion
                    OutlinedTextField(
                        value = direccion,
                        onValueChange = viewModel::cambiarDireccion,
                        label = { Text("Dirección") },
                        leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        enabled = !guardando
                    )
                }
            }

            if (mensaje.isNotBlank()) {
                val esExito = mensaje.contains("exito", ignoreCase = true) || mensaje.contains("correctamente", ignoreCase = true)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (esExito) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = mensaje,
                        color = if (esExito) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Button(
                onClick = viewModel::guardarCambios,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !guardando
            ) {
                if (guardando) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = "Guardar cambios",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onVolver,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                enabled = !guardando
            ) {
                Text(
                    text = "Volver al inicio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (mostrarOpcionesFoto) {
            AlertDialog(
                onDismissRequest = { mostrarOpcionesFoto = false },
                title = { Text("Foto de Perfil") },
                text = { Text("¿Desde dónde deseas obtener tu foto de perfil?") },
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
                        Text("🖼️ Galería")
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
