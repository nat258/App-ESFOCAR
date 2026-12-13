package com.example.proyecto_esfocar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.model.Usuario
import com.example.proyecto_esfocar.ui.components.EsfocarTopBar
import kotlinx.coroutines.launch

@Composable
fun GestionarUsuariosScreen(
    usuarioRepository: UsuarioRepository,
    onVolver: () -> Unit
) {
    var usuarios by remember { mutableStateOf<List<Usuario>>(emptyList()) }
    var usuarioAEditar by remember { mutableStateOf<Usuario?>(null) }
    var usuarioAEliminar by remember { mutableStateOf<Usuario?>(null) }
    var procesandoEliminacion by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun cargarUsuarios() {
        val resultadoRemoto = usuarioRepository.obtenerTodosLosUsuariosRemotos()
        resultadoRemoto.onSuccess { lista ->
            usuarios = lista
        }.onFailure {
            usuarios = usuarioRepository.obtenerTodosLosUsuarios()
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
                text = "Usuarios registrados: ${usuarios.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            mensaje?.let {
                Text(text = it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(usuarios, key = { it.id }) { usuario ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = usuario.nombre,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = usuario.email, style = MaterialTheme.typography.bodyMedium)
                            Text(text = "Rol: ${usuario.rol}", style = MaterialTheme.typography.bodySmall)

                            if (!usuario.rol.equals("Administrador", ignoreCase = true)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            usuarioAEditar = usuario
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                    ) {
                                        Text("Editar")
                                    }

                                    Button(
                                        onClick = {
                                            usuarioAEliminar = usuario
                                        },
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

    usuarioAEditar?.let { usuario ->
        var nombre by remember(usuario.id) { mutableStateOf(usuario.nombre) }
        var email by remember(usuario.id) { mutableStateOf(usuario.email) }
        var rol by remember(usuario.id) { mutableStateOf(usuario.rol) }

        AlertDialog(
            onDismissRequest = { usuarioAEditar = null },
            title = { Text("Editar usuario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Correo electrónico") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Rol actual: $rol", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { rol = "Estudiante" },
                            enabled = rol != "Estudiante",
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Estudiante")
                        }
                        OutlinedButton(
                            onClick = { rol = "Profesor" },
                            enabled = rol != "Profesor",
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
                        val nombreLimpio = nombre.trim()
                        val emailLimpio = email.trim()

                        if (nombreLimpio.isBlank() || emailLimpio.isBlank()) {
                            mensaje = "El nombre y el correo son obligatorios."
                        } else {
                            scope.launch {
                                val usuarioActualizado = usuario.copy(
                                    nombre = nombreLimpio,
                                    email = emailLimpio,
                                    rol = rol
                                )
                                val resultado =
                                    usuarioRepository.actualizarUsuario(usuarioActualizado)

                                if (resultado > 0) {
                                    cargarUsuarios()
                                    mensaje = "Usuario actualizado correctamente."
                                    usuarioAEditar = null
                                } else {
                                    mensaje = "No se pudo actualizar el usuario."
                                }
                            }
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { usuarioAEditar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    usuarioAEliminar?.let { usuario ->
        AlertDialog(
            onDismissRequest = { if (!procesandoEliminacion) usuarioAEliminar = null },
            title = { Text("Eliminar usuario") },
            text = {
                Text("¿Seguro que deseas eliminar la cuenta de ${usuario.nombre}? Esta acción llamará al servidor para procesar la eliminación.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (procesandoEliminacion) return@TextButton
                        scope.launch {
                            procesandoEliminacion = true
                            mensaje = null

                            // 1. Ejecutar primero la eliminacion remota en el servidor ms-usuarios
                            val resultadoRemoto = usuarioRepository.eliminarUsuarioRemoto(usuario.id.toLong())

                            resultadoRemoto.onSuccess {
                                // 2. Solo si el backend confirma respuesta HTTP exitosa (200 OK), borrar copia local en Room
                                usuarioRepository.eliminarUsuario(usuario)
                                cargarUsuarios()
                                mensaje = "Usuario eliminado correctamente del servidor."
                                usuarioAEliminar = null
                            }.onFailure { error ->
                                // 3. Si el backend falla, conservar el registro local y mostrar mensaje de error real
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
