package com.example.proyecto_esfocar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.ui.components.EsfocarTopBar
import kotlinx.coroutines.launch

@Composable
fun GestionarUsuariosScreen(
    usuarioRepository: UsuarioRepository,
    onVolver: () -> Unit
) {
    var usuariosDTO by remember { mutableStateOf<List<UsuarioDTO>>(emptyList()) }
    var usuarioAEditar by remember { mutableStateOf<UsuarioDTO?>(null) }
    var usuarioAEliminar by remember { mutableStateOf<UsuarioDTO?>(null) }
    var procesandoEliminacion by remember { mutableStateOf(false) }
    var procesandoEdicion by remember { mutableStateOf(false) }
    var procesandoReactivacion by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var errorCargaServidor by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun cargarUsuarios() {
        val resultadoRemoto = usuarioRepository.obtenerTodosLosUsuariosRemotos()
        resultadoRemoto.onSuccess { lista ->
            usuariosDTO = lista
            errorCargaServidor = null
        }.onFailure { err ->
            usuariosDTO = emptyList()
            errorCargaServidor = "No se pudo cargar la lista de usuarios del servidor: ${err.message ?: "Sin conexión"}"
        }
    }

    LaunchedEffect(Unit) {
        cargarUsuarios()
    }

    Scaffold(
        topBar = { EsfocarTopBar("Gestionar usuarios") }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Usuarios registrados en servidor: ${usuariosDTO.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            errorCargaServidor?.let {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            mensaje?.let {
                Text(text = it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(usuariosDTO, key = { it.idUsuario ?: 0L }) { dto ->
                    val idUser = dto.idUsuario ?: 0L
                    val rolRaw = dto.rol ?: "Estudiante"
                    val rolNorm = rolRaw.uppercase().trim()
                    val esAdmin = rolNorm.contains("ADMIN")
                    val esActivo = dto.activo != false // activo is true if not explicitly false

                    val partesNombre = listOfNotNull(dto.primerNombre, dto.segundoNombre, dto.primerApellido, dto.segundoApellido).filter { it.isNotBlank() }
                    val nombreCompleto = if (partesNombre.isNotEmpty()) partesNombre.joinToString(" ") else dto.correo ?: "Usuario #${idUser}"

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = nombreCompleto,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                SuggestionChip(
                                    onClick = { },
                                    label = {
                                        Text(
                                            text = if (esActivo) "Activo" else "Inactivo",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = if (esActivo) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                        labelColor = if (esActivo) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                )
                            }

                            Text(text = dto.correo ?: "", style = MaterialTheme.typography.bodyMedium)
                            Text(text = "Rol: $rolRaw", style = MaterialTheme.typography.bodySmall)

                            if (!esAdmin) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { usuarioAEditar = dto },
                                        enabled = !procesandoEdicion && !procesandoReactivacion && !procesandoEliminacion,
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                    ) {
                                        Text("Cambiar Rol")
                                    }

                                    // Botón Reactivar disponible EXCLUSIVAMENTE cuando activo == false
                                    if (!esActivo) {
                                        OutlinedButton(
                                            onClick = {
                                                if (procesandoReactivacion || procesandoEliminacion || procesandoEdicion) return@OutlinedButton
                                                scope.launch {
                                                    procesandoReactivacion = true
                                                    mensaje = "Reactivando usuario en el servidor..."

                                                    val resReactivar = usuarioRepository.reactivarUsuarioRemoto(idUser)
                                                    resReactivar.onSuccess {
                                                        cargarUsuarios()
                                                        mensaje = "Usuario reactivado exitosamente en el servidor."
                                                    }.onFailure { err ->
                                                        mensaje = err.message ?: "No se pudo reactivar el usuario."
                                                    }

                                                    procesandoReactivacion = false
                                                }
                                            },
                                            enabled = !procesandoReactivacion && !procesandoEdicion && !procesandoEliminacion,
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                        ) {
                                            if (procesandoReactivacion) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                            } else {
                                                Text("Reactivar")
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = { usuarioAEliminar = dto },
                                        enabled = !procesandoEliminacion && !procesandoReactivacion && !procesandoEdicion,
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                    ) {
                                        Text("Eliminar")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onVolver,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Volver", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    usuarioAEditar?.let { dto ->
        val idUser = dto.idUsuario ?: 0L
        var rolSeleccionado by remember(idUser) { mutableStateOf(dto.rol ?: "ESTUDIANTE") }

        val partesNombre = listOfNotNull(dto.primerNombre, dto.segundoNombre, dto.primerApellido, dto.segundoApellido).filter { it.isNotBlank() }
        val nombreCompleto = if (partesNombre.isNotEmpty()) partesNombre.joinToString(" ") else dto.correo ?: "Usuario #${idUser}"

        AlertDialog(
            onDismissRequest = { if (!procesandoEdicion) usuarioAEditar = null },
            title = { Text("Cambiar rol de usuario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Usuario: $nombreCompleto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Correo: ${dto.correo ?: ""}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Selecciona el nuevo rol:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { rolSeleccionado = "ESTUDIANTE" },
                            enabled = !procesandoEdicion && !rolSeleccionado.equals("ESTUDIANTE", ignoreCase = true),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Estudiante")
                        }
                        OutlinedButton(
                            onClick = { rolSeleccionado = "PROFESOR" },
                            enabled = !procesandoEdicion && !rolSeleccionado.equals("PROFESOR", ignoreCase = true),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Profesor")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            procesandoEdicion = true
                            mensaje = "Actualizando rol en el servidor..."

                            // Se envia siempre el rol en MAYUSCULAS al backend (ESTUDIANTE / PROFESOR)
                            val resultadoRemoto = usuarioRepository.cambiarRolUsuarioRemoto(
                                id = idUser,
                                nuevoRol = rolSeleccionado
                            )

                            resultadoRemoto.onSuccess {
                                cargarUsuarios()
                                mensaje = "Rol actualizado correctamente en el servidor."
                                usuarioAEditar = null
                            }.onFailure { error ->
                                mensaje = error.message ?: "No se pudo actualizar el rol en el servidor."
                            }

                            procesandoEdicion = false
                        }
                    },
                    enabled = !procesandoEdicion
                ) {
                    if (procesandoEdicion) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text("Guardar Rol")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!procesandoEdicion) usuarioAEditar = null },
                    enabled = !procesandoEdicion
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    usuarioAEliminar?.let { dto ->
        val idUser = dto.idUsuario ?: 0L
        val partesNombre = listOfNotNull(dto.primerNombre, dto.segundoNombre, dto.primerApellido, dto.segundoApellido).filter { it.isNotBlank() }
        val nombreCompleto = if (partesNombre.isNotEmpty()) partesNombre.joinToString(" ") else dto.correo ?: "Usuario #${idUser}"

        AlertDialog(
            onDismissRequest = { if (!procesandoEliminacion) usuarioAEliminar = null },
            title = { Text("Eliminar usuario") },
            text = {
                Text("¿Seguro que deseas eliminar la cuenta de $nombreCompleto? Esta acción procesará la eliminación en el servidor.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (procesandoEliminacion) return@TextButton
                        scope.launch {
                            procesandoEliminacion = true
                            mensaje = null

                            // 1. Ejecutar primero la eliminacion remota en el servidor ms-usuarios
                            val resultadoRemoto = usuarioRepository.eliminarUsuarioRemoto(idUser)

                            resultadoRemoto.onSuccess {
                                // 2. Solo si el backend confirma respuesta HTTP exitosa (200 OK), recargar lista remota
                                cargarUsuarios()
                                mensaje = "Usuario eliminado correctamente del servidor."
                                usuarioAEliminar = null
                            }.onFailure { error ->
                                // 3. Si el backend falla, conservar el registro y mostrar mensaje de error real
                                mensaje = error.message ?: "No se pudo eliminar el usuario en el servidor."
                            }

                            procesandoEliminacion = false
                        }
                    },
                    enabled = !procesandoEliminacion
                ) {
                    if (procesandoEliminacion) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text("Sí, eliminar")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!procesandoEliminacion) usuarioAEliminar = null },
                    enabled = !procesandoEliminacion
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
