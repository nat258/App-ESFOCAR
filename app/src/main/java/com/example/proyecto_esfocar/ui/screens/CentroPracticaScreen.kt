package com.example.proyecto_esfocar.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.proyecto_esfocar.ui.components.EsfocarBottomBar
import com.example.proyecto_esfocar.ui.components.EsfocarTopBar
import com.example.proyecto_esfocar.ui.theme.AmarilloInstitucional

@Composable
fun CentroPracticaScreen(
    onIrATrivia: () -> Unit,
    onIrASimulacros: () -> Unit,
    onIrAHistorial: () -> Unit,
    onIrALecciones: () -> Unit,
    onIrAHome: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrAConfiguraciones: () -> Unit
) {
    Scaffold(
        topBar = { EsfocarTopBar("CENTRO DE PRÁCTICA") },
        bottomBar = {
            EsfocarBottomBar(
                rutaActual = "documentos",
                onIrAHome = onIrAHome,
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Encabezado Visual Institucional
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "Espacio Formativo Digital",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Selecciona un módulo de ejercitación o consulta de recursos oficiales de ESFOCAR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            // Fila 1: Trivia Diaria y Pruebas Simuladas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OpcionPracticaCard(
                        titulo = "TRIVIA DIARIA",
                        icono = Icons.Default.Lightbulb,
                        onClick = onIrATrivia
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    OpcionPracticaCard(
                        titulo = "PRUEBAS SIMULADAS",
                        icono = Icons.Default.Quiz,
                        onClick = onIrASimulacros
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fila 2: Historial de Resultados y Lecciones Recomendadas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OpcionPracticaCard(
                        titulo = "HISTORIAL DE RESULTADOS",
                        icono = Icons.AutoMirrored.Filled.TrendingUp,
                        onClick = onIrAHistorial
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    OpcionPracticaCard(
                        titulo = "LECCIONES RECOMENDADAS",
                        icono = Icons.AutoMirrored.Filled.MenuBook,
                        onClick = onIrALecciones
                    )
                }
            }
        }
    }
}

// Componente de Tarjeta Institucional Profesional
@Composable
fun OpcionPracticaCard(
    titulo: String,
    icono: ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, AmarilloInstitucional.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary // Fondo Verde Institucional
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Contenedor Circular para el Ícono
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, AmarilloInstitucional.copy(alpha = 0.4f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = titulo,
                        tint = AmarilloInstitucional,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = AmarilloInstitucional,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
