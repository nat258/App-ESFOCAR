package com.example.proyecto_esfocar.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.proyecto_esfocar.model.Documento
import com.example.proyecto_esfocar.ui.theme.DoradoSuaveAcentos
import com.example.proyecto_esfocar.ui.theme.VerdeBosquePrincipal
import com.example.proyecto_esfocar.ui.theme.VerdeMedioSecundario

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsfocarTopBar(
    titulo: String,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = DoradoSuaveAcentos
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = DoradoSuaveAcentos,
            navigationIconContentColor = DoradoSuaveAcentos,
            actionIconContentColor = DoradoSuaveAcentos
        )
    )
}

@Composable
fun DocumentoItem(
    documento: Documento,
    esAdministrador: Boolean,
    onDeleteClick: (Documento) -> Unit,
    onAbrirClick: (Documento) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, VerdeBosquePrincipal.copy(alpha = 0.12f)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        onClick = { onAbrirClick(documento) }
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Círculo Verde Bosque con Ícono Dorado Suave de PDF
            Surface(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Documento PDF",
                        tint = DoradoSuaveAcentos,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Información del Documento
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = documento.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = documento.descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                SuggestionChip(
                    onClick = { onAbrirClick(documento) },
                    modifier = Modifier.heightIn(min = 36.dp),
                    label = {
                        Text(
                            text = documento.categoria,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }

            // Acciones (Descargar/Leer PDF y Eliminar admin)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                FilledTonalIconButton(
                    onClick = { onAbrirClick(documento) },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Descargar y leer PDF"
                    )
                }

                if (esAdministrador) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { onDeleteClick(documento) },
                        modifier = Modifier.heightIn(min = 36.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Eliminar",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EsfocarBottomBar(
    rutaActual: String,
    onIrAHome: () -> Unit,
    onIrAPerfil: () -> Unit,
    onIrADocumentos: () -> Unit,
    onIrAConfiguraciones: () -> Unit
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = DoradoSuaveAcentos,
        selectedTextColor = DoradoSuaveAcentos,
        unselectedIconColor = Color.White.copy(alpha = 0.75f),
        unselectedTextColor = Color.White.copy(alpha = 0.75f),
        indicatorColor = VerdeMedioSecundario
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = DoradoSuaveAcentos
    ) {
        // 1. Inicio
        NavigationBarItem(
            selected = rutaActual == "home",
            onClick = onIrAHome,
            icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Inicio") },
            label = { Text("Inicio", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )

        // 2. Perfil / Cuenta
        NavigationBarItem(
            selected = rutaActual == "perfil",
            onClick = onIrAPerfil,
            icon = { Icon(imageVector = Icons.Default.Person, contentDescription = "Perfil") },
            label = { Text("Perfil", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )

        // 3. Material de Estudio
        NavigationBarItem(
            selected = rutaActual == "documentos",
            onClick = onIrADocumentos,
            icon = { Icon(imageVector = Icons.Default.Description, contentDescription = "Estudio") },
            label = { Text("Estudio", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )

        // 4. Configuraciones
        NavigationBarItem(
            selected = rutaActual == "configuraciones",
            onClick = onIrAConfiguraciones,
            icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = "Ajustes") },
            label = { Text("Ajustes", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = itemColors
        )
    }
}
