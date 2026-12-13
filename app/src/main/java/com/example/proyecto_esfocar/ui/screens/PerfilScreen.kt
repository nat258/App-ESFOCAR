package com.example.proyecto_esfocar.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.proyecto_esfocar.model.Usuario
import com.example.proyecto_esfocar.ui.components.EsfocarBottomBar
import com.example.proyecto_esfocar.ui.components.EsfocarTopBar
import com.example.proyecto_esfocar.ui.components.PerfilHeaderCard
import com.example.proyecto_esfocar.ui.components.PerfilOpcionCard
import com.example.proyecto_esfocar.ui.components.PerfilSeccionTitle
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
    onIrAConfiguraciones: () -> Unit,
    onIrACentroPractica: (() -> Unit)? = null,
    onIrAHistorial: (() -> Unit)? = null,
    onIrAGestionarUsuarios: (() -> Unit)? = null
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
    var mostrarFormularioDatos by remember { mutableStateOf(false) }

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
                onIrADocumentos = { onIrACentroPractica?.invoke() ?: onIrADocumentos() },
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
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Header Institucional de Perfil (Avatar, Rol y Subtítulo)
            PerfilHeaderCard(
                usuario = usuario,
                fotoPerfilUrl = fotoPerfil,
                onCambiarFotoClick = { if (!guardando) mostrarOpcionesFoto = true },
                enabled = !guardando
            )

            val rolNorm = usuario.rol.uppercase().trim()
            val esAdmin = rolNorm.contains("ADMIN")
            val esProfesor = rolNorm.contains("PROFESOR")
            val esEstudiante = rolNorm.contains("ESTUDIANTE") || rolNorm.contains("ALUMNO")

            when {
                esAdmin -> {
                    PerfilSeccionTitle("Panel de Administración", Icons.Default.Group)

                    PerfilOpcionCard(
                        titulo = "Gestión de Usuarios",
                        subtitulo = "Consultar, editar o administrar cuentas de usuario",
                        icono = Icons.Default.Group,
                        onClick = { onIrAGestionarUsuarios?.invoke() },
                        destacado = true
                    )

                    PerfilOpcionCard(
                        titulo = "Gestión de Documentos",
                        subtitulo = "Control del material docente y recursos oficiales",
                        icono = Icons.Default.Description,
                        onClick = onIrADocumentos
                    )

                    PerfilOpcionCard(
                        titulo = "Configuración del Sistema",
                        subtitulo = "Ajustes generales y preferencias de la plataforma",
                        icono = Icons.Default.Settings,
                        onClick = onIrAConfiguraciones
                    )

                    PerfilOpcionCard(
                        titulo = "Mis Datos Personales",
                        subtitulo = if (mostrarFormularioDatos) "Ocultar formulario de edición" else "Consulta y actualiza tu información",
                        icono = Icons.Default.Person,
                        onClick = { mostrarFormularioDatos = !mostrarFormularioDatos }
                    )
                }

                esProfesor -> {
                    PerfilSeccionTitle("Gestión Docente", Icons.Default.Description)

                    PerfilOpcionCard(
                        titulo = "Subir Documento",
                        subtitulo = "Publica nuevo material de estudio en PDF",
                        icono = Icons.Default.UploadFile,
                        onClick = onIrADocumentos,
                        destacado = true
                    )

                    PerfilOpcionCard(
                        titulo = "Gestionar Material Docente",
                        subtitulo = "Ver, consultar o administrar documentos",
                        icono = Icons.Default.Description,
                        onClick = onIrADocumentos
                    )

                    PerfilOpcionCard(
                        titulo = "Mis Datos Personales",
                        subtitulo = if (mostrarFormularioDatos) "Ocultar formulario de edición" else "Consulta y actualiza tu información",
                        icono = Icons.Default.Person,
                        onClick = { mostrarFormularioDatos = !mostrarFormularioDatos }
                    )

                    PerfilOpcionCard(
                        titulo = "Configuración",
                        subtitulo = "Preferencias de la cuenta",
                        icono = Icons.Default.Settings,
                        onClick = onIrAConfiguraciones
                    )
                }

                esEstudiante -> {
                    PerfilSeccionTitle("Acceso Estudiantil", Icons.AutoMirrored.Filled.Assignment)

                    // 1. Mis Documentos y Recursos -> Abre DocumentosScreen (Lista de PDFs)
                    PerfilOpcionCard(
                        titulo = "Mis Documentos y Recursos",
                        subtitulo = "Consulta manuales, reglamentos y guías oficiales",
                        icono = Icons.Default.Description,
                        onClick = onIrADocumentos,
                        destacado = true
                    )

                    // 2. Trivia y Simulacros -> Abre CentroPracticaScreen (únicamente si existe callback)
                    PerfilOpcionCard(
                        titulo = "Trivia y Simulacros",
                        subtitulo = "Accede al centro de práctica y ejercitación",
                        icono = Icons.Default.Quiz,
                        onClick = { onIrACentroPractica?.invoke() }
                    )

                    // 3. Mis Evaluaciones e Historial -> Abre HistorialProgresoScreen (únicamente si existe callback)
                    PerfilOpcionCard(
                        titulo = "Mis Evaluaciones e Historial",
                        subtitulo = "Revisa tus resultados académicos y progreso",
                        icono = Icons.AutoMirrored.Filled.Assignment,
                        onClick = { onIrAHistorial?.invoke() }
                    )

                    // 4. Mis Datos Personales -> Despliega formulario
                    PerfilOpcionCard(
                        titulo = "Mis Datos Personales",
                        subtitulo = if (mostrarFormularioDatos) "Ocultar formulario de edición" else "Consulta y actualiza tu información",
                        icono = Icons.Default.Person,
                        onClick = { mostrarFormularioDatos = !mostrarFormularioDatos }
                    )

                    // 5. Configuración -> Abre ConfiguracionesScreen
                    PerfilOpcionCard(
                        titulo = "Configuración",
                        subtitulo = "Preferencias de la cuenta y cierre de sesión",
                        icono = Icons.Default.Settings,
                        onClick = onIrAConfiguraciones
                    )
                }

                else -> {
                    // Rol no reconocido o vacio: NO otorgar permisos de estudiante por defecto
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Perfil sin menú asignado",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No existe un menú de opciones habilitado para el rol \"${usuario.rol}\". Puedes consultar tus datos personales o contactar al administrador.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                            )
                        }
                    }

                    PerfilOpcionCard(
                        titulo = "Mis Datos Personales",
                        subtitulo = if (mostrarFormularioDatos) "Ocultar formulario de edición" else "Consulta y actualiza tu información",
                        icono = Icons.Default.Person,
                        onClick = { mostrarFormularioDatos = !mostrarFormularioDatos }
                    )

                    PerfilOpcionCard(
                        titulo = "Configuración",
                        subtitulo = "Preferencias de la cuenta y cierre de sesión",
                        icono = Icons.Default.Settings,
                        onClick = onIrAConfiguraciones
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Formulario Desplegable/Editable de Datos Personales
            AnimatedVisibility(visible = mostrarFormularioDatos) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // SECCION 1: DATOS DE CUENTA (SOLO LECTURA)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.fillMaxWidth(),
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
                            modifier = Modifier.fillMaxWidth(),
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
