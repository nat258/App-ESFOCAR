package com.example.proyecto_esfocar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.proyecto_esfocar.ui.components.EsfocarBottomBar
import com.example.proyecto_esfocar.ui.components.EsfocarTopBar
import com.example.proyecto_esfocar.viewmodel.TriviaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriviaScreen(
    viewModel: TriviaViewModel,
    onVolver: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrAConfiguraciones: () -> Unit
) {
    val cargando by viewModel.cargando.collectAsState()
    val mensajeError by viewModel.mensajeError.collectAsState()
    val triviaHoy by viewModel.triviaHoy.collectAsState()
    val intentoActual by viewModel.intentoActual.collectAsState()
    val preguntas by viewModel.preguntas.collectAsState()
    val indicePregunta by viewModel.indicePregunta.collectAsState()
    val resultado by viewModel.resultado.collectAsState()
    val respuestasPendientes by viewModel.respuestasPendientes.collectAsState()

    var seleccionAlternativaId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(indicePregunta) {
        seleccionAlternativaId = null
    }

    Scaffold(
        topBar = { EsfocarTopBar("Trivia Diaria", onBackClick = onVolver) },
        bottomBar = {
            EsfocarBottomBar(
                rutaActual = "documentos",
                onIrAHome = onVolver,
                onIrAPerfil = onIrAPerfil,
                onIrADocumentos = { },
                onIrAConfiguraciones = onIrAConfiguraciones
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (respuestasPendientes.isNotEmpty()) {
                val erroresCount = respuestasPendientes.count { it.estadoSincronizacion == "ERROR" || it.estadoSincronizacion == "ERROR_CONFLICTO" }
                val sincronizandoCount = respuestasPendientes.count { it.estadoSincronizacion == "SINCRONIZANDO" }
                val pendientesCount = respuestasPendientes.count { it.estadoSincronizacion == "PENDIENTE" }

                val containerColor = when {
                    erroresCount > 0 -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
                val textColor = when {
                    erroresCount > 0 -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                }

                val mensajeTexto = when {
                    erroresCount > 0 -> "$erroresCount respuesta(s) con error de sincronización. Requiere revisión o iniciar sesión."
                    sincronizandoCount > 0 -> "Sincronizando $sincronizandoCount respuesta(s) con el servidor..."
                    else -> "$pendientesCount respuesta(s) guardada(s) localmente. Esperando conexión..."
                }

                Surface(
                    color = containerColor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = textColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mensajeTexto,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }
            }

            if (mensajeError != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = mensajeError ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            when {
                cargando && triviaHoy == null -> {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                mensajeError != null && triviaHoy == null -> {
                    // El error ya esta desplegado arriba
                }

                triviaHoy == null -> {
                    Text("No hay trivia disponible para hoy.")
                }

                else -> {
                    val ensayo = triviaHoy!!.ensayo
                    val intento = intentoActual

                    when {
                        resultado != null || intento?.estado == "FINALIZADO" -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Text(
                                        text = "¡Trivia Finalizada!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )

                                    resultado?.let { res ->
                                        Text("Puntaje Obtenido: ${res.puntajeObtenido} / ${res.puntajeTotal}")
                                        Text("Respuestas Correctas: ${res.correctas} de ${res.totalPreguntas}")
                                        Text("Porcentaje: ${res.porcentaje}%")
                                    } ?: Text("Tu intento ya fue registrado como finalizado.")

                                    Button(
                                        onClick = onVolver,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Volver al Centro de Práctica", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        intento == null || intento.estado == null -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Text(
                                        text = ensayo.titulo ?: "Trivia Diaria",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = ensayo.descripcion ?: "Pon a prueba tus conocimientos con la trivia de hoy.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Preguntas: ${ensayo.totalPreguntas} | Límite: 1 intento diario",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Button(
                                        onClick = { viewModel.iniciarTrivia() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        enabled = !cargando
                                    ) {
                                        if (cargando) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Text("Iniciar Trivia Diaria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        preguntas.isNotEmpty() -> {
                            val pregunta = preguntas[indicePregunta]
                            val respondidaActual = pregunta.respondida

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Pregunta ${indicePregunta + 1} de ${preguntas.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (respondidaActual) {
                                            Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                                                Text("Respondida", modifier = Modifier.padding(4.dp))
                                            }
                                        }
                                    }

                                    Text(
                                        text = pregunta.enunciado ?: "",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    pregunta.alternativas.forEach { alt ->
                                        val isSelected = seleccionAlternativaId == alt.idAlternativa || pregunta.idAlternativaSeleccionada == alt.idAlternativa
                                        val isCorrect = pregunta.idAlternativaCorrecta == alt.idAlternativa

                                        val containerColor = when {
                                            pregunta.respondida && isCorrect -> MaterialTheme.colorScheme.primaryContainer
                                            pregunta.respondida && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                                            isSelected -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }

                                        OutlinedCard(
                                            onClick = {
                                                if (!pregunta.respondida && !cargando) {
                                                    seleccionAlternativaId = alt.idAlternativa
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp),
                                            colors = CardDefaults.outlinedCardColors(containerColor = containerColor)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = {
                                                        if (!pregunta.respondida && !cargando) {
                                                            seleccionAlternativaId = alt.idAlternativa
                                                        }
                                                    },
                                                    enabled = !pregunta.respondida && !cargando
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = alt.texto ?: "",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }

                                    if (!pregunta.respondida) {
                                        Button(
                                            onClick = {
                                                seleccionAlternativaId?.let { idAlt ->
                                                    viewModel.responderPregunta(idAlt)
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .padding(top = 8.dp),
                                            enabled = seleccionAlternativaId != null && !cargando
                                        ) {
                                            Text("Confirmar Respuesta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        val esPendienteOffline = pregunta.retroalimentacion?.contains("Pendiente", ignoreCase = true) == true
                                        val containerBg = when {
                                            esPendienteOffline -> MaterialTheme.colorScheme.secondaryContainer
                                            pregunta.esCorrecta == true -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.errorContainer
                                        }

                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = containerBg),
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = when {
                                                        esPendienteOffline -> "Respuesta Registrada Localmente"
                                                        pregunta.esCorrecta == true -> "¡Respuesta Correcta!"
                                                        else -> "Respuesta Registrada"
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (!pregunta.retroalimentacion.isNullOrBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(text = pregunta.retroalimentacion ?: "", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Button(
                                            onClick = { viewModel.anteriorPregunta() },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            enabled = indicePregunta > 0 && !cargando
                                        ) {
                                            Text("Anterior")
                                        }

                                        if (indicePregunta < preguntas.size - 1) {
                                            Button(
                                                onClick = { viewModel.siguientePregunta() },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                enabled = !cargando
                                            ) {
                                                Text("Siguiente")
                                            }
                                        } else {
                                            Button(
                                                onClick = { viewModel.finalizarTrivia() },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                                enabled = !cargando
                                            ) {
                                                Text("Finalizar Trivia")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}
