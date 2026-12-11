package com.example.proyecto_esfocar.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.data.worker.SincronizacionEvaluacionesWorker
import com.example.proyecto_esfocar.model.Usuario
import com.example.proyecto_esfocar.ui.screens.*
import com.example.proyecto_esfocar.viewmodel.*
import java.util.concurrent.TimeUnit

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Registro : Screen("registro")
    object Home : Screen("home")
    object Documentos : Screen("documentos")
    object Bienvenida : Screen("bienvenida")
    object Perfil : Screen("perfil")
    object GestionarUsuarios : Screen("gestionar_usuarios")
    object Configuraciones : Screen("configuraciones")
    object CentroPractica : Screen("centro_practica")
    object TriviaDiaria : Screen("trivia_diaria")
    object PruebasSimuladas : Screen("pruebas_simuladas")
    object HistorialProgreso : Screen("historial_progreso")
}

@Composable
fun AppNavigation(
    loginViewModel: LoginViewModel,
    registroViewModel: RegistroViewModel,
    documentosViewModel: DocumentosViewModel,
    perfilViewModel: PerfilViewModel,
    triviaViewModel: TriviaViewModel,
    simulacrosViewModel: SimulacrosViewModel,
    historialProgresoViewModel: HistorialProgresoViewModel,
    usuarioRepository: UsuarioRepository,
    tokenManager: TokenManager? = null
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    var usuarioActual by remember { mutableStateOf<Usuario?>(null) }

    NavHost(navController = navController, startDestination = Screen.Bienvenida.route) {
        composable(Screen.Bienvenida.route) {
            BienvenidaScreen(
                onIniciarSesion = { navController.navigate(Screen.Login.route) },
                onRegistrarse = { navController.navigate(Screen.Registro.route) }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = loginViewModel,
                onLoginExitoso = { usuario ->
                    usuarioActual = usuario
                    simulacrosViewModel.resetearEstado()
                    triviaViewModel.resetearEstado()
                    try {
                        val constraints = Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build()
                        val workRequest = OneTimeWorkRequestBuilder<SincronizacionEvaluacionesWorker>()
                            .setConstraints(constraints)
                            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                            .build()
                        WorkManager.getInstance(context).enqueueUniqueWork(
                            "sincronizar_evaluaciones",
                            ExistingWorkPolicy.REPLACE,
                            workRequest
                        )
                    } catch (_: Exception) { }
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onIrARegistro = { navController.navigate(Screen.Registro.route) }
            )
        }

        composable(Screen.Registro.route) {
            RegistroScreen(
                viewModel = registroViewModel,
                onRegistroExitoso = { usuarioCreado ->
                    usuarioActual = usuarioCreado
                    simulacrosViewModel.resetearEstado()
                    triviaViewModel.resetearEstado()
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Registro.route) { inclusive = true }
                    }
                },
                onVolverALogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Home.route) {
            val usuario = usuarioActual
            if (usuario != null) {
                HomeScreen(
                    usuario = usuario,
                    onIrADocumentos = { navController.navigate(Screen.CentroPractica.route) },
                    onIrAGestionarUsuarios = { navController.navigate(Screen.GestionarUsuarios.route) },
                    onIrAPerfil = { navController.navigate(Screen.Perfil.route) },
                    onIrAConfiguraciones = { navController.navigate(Screen.Configuraciones.route) },
                    onCerrarSesion = {
                        usuarioActual = null
                        tokenManager?.cerrarSesion()
                        simulacrosViewModel.resetearEstado()
                        triviaViewModel.resetearEstado()
                        try {
                            WorkManager.getInstance(context).cancelUniqueWork("sincronizar_evaluaciones")
                        } catch (_: Exception) { }
                        navController.navigate(Screen.Login.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            } else {
                navController.navigate(Screen.Login.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }

        // CENTRO DE PRÁCTICA
        composable(Screen.CentroPractica.route) {
            CentroPracticaScreen(
                onIrATrivia = {
                    triviaViewModel.cargarTriviaHoy()
                    navController.navigate(Screen.TriviaDiaria.route)
                },
                onIrASimulacros = {
                    simulacrosViewModel.cargarEnsayos()
                    navController.navigate(Screen.PruebasSimuladas.route)
                },
                onIrAHistorial = {
                    historialProgresoViewModel.cargarTodo()
                    navController.navigate(Screen.HistorialProgreso.route)
                },
                onIrALecciones = { navController.navigate(Screen.Documentos.route) },
                onIrAHome = { navController.navigate(Screen.Home.route) },
                onIrAPerfil = { navController.navigate(Screen.Perfil.route) },
                onIrAConfiguraciones = { navController.navigate(Screen.Configuraciones.route) }
            )
        }

        // TRIVIA DIARIA
        composable(Screen.TriviaDiaria.route) {
            TriviaScreen(
                viewModel = triviaViewModel,
                onVolver = { navController.popBackStack() },
                onIrAPerfil = { navController.navigate(Screen.Perfil.route) },
                onIrAConfiguraciones = { navController.navigate(Screen.Configuraciones.route) }
            )
        }

        // PRUEBAS SIMULADAS
        composable(Screen.PruebasSimuladas.route) {
            SimulacrosScreen(
                viewModel = simulacrosViewModel,
                onVolver = { navController.popBackStack() },
                onIrAPerfil = { navController.navigate(Screen.Perfil.route) },
                onIrAConfiguraciones = { navController.navigate(Screen.Configuraciones.route) }
            )
        }

        // HISTORIAL Y PROGRESO
        composable(Screen.HistorialProgreso.route) {
            HistorialProgresoScreen(
                viewModel = historialProgresoViewModel,
                onVolver = { navController.popBackStack() },
                onIrAPerfil = { navController.navigate(Screen.Perfil.route) },
                onIrAConfiguraciones = { navController.navigate(Screen.Configuraciones.route) }
            )
        }

        composable(Screen.Perfil.route) {
            val usuario = usuarioActual
            if (usuario != null) {
                PerfilScreen(
                    usuario = usuario,
                    viewModel = perfilViewModel,
                    onVolver = { navController.popBackStack() },
                    onIrADocumentos = { navController.navigate(Screen.CentroPractica.route) },
                    onIrAConfiguraciones = { navController.navigate(Screen.Configuraciones.route) }
                )
            } else {
                navController.navigate(Screen.Login.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }

        composable(Screen.Documentos.route) {
            val usuario = usuarioActual
            if (usuario != null) {
                val rol = usuario.rol
                val esAdmin = rol.equals("ADMINISTRADOR", ignoreCase = true)
                val esProfesor = rol.equals("PROFESOR", ignoreCase = true)

                DocumentosScreen(
                    viewModel = documentosViewModel,
                    puedeSubirDocumentos = esAdmin || esProfesor,
                    puedeEliminarDocumentos = esAdmin,
                    onVolver = { navController.popBackStack() },
                    onIrAPerfil = { navController.navigate(Screen.Perfil.route) },
                    onIrAConfiguraciones = { navController.navigate(Screen.Configuraciones.route) }
                )
            } else {
                navController.navigate(Screen.Login.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }

        composable(Screen.GestionarUsuarios.route) {
            val usuario = usuarioActual
            if (usuario != null && usuario.rol.equals("ADMINISTRADOR", ignoreCase = true)) {
                GestionarUsuariosScreen(
                    usuarioRepository = usuarioRepository,
                    onVolver = { navController.popBackStack() }
                )
            } else {
                navController.navigate(Screen.Login.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }

        composable(Screen.Configuraciones.route) {
            ConfiguracionesScreen(
                onIrAHome = { navController.navigate(Screen.Home.route) },
                onIrAPerfil = { navController.navigate(Screen.Perfil.route) },
                onIrADocumentos = { navController.navigate(Screen.CentroPractica.route) },
                onCerrarSesion = {
                    usuarioActual = null
                    tokenManager?.cerrarSesion()
                    simulacrosViewModel.resetearEstado()
                    triviaViewModel.resetearEstado()
                    try {
                        WorkManager.getInstance(context).cancelUniqueWork("sincronizar_evaluaciones")
                    } catch (_: Exception) { }
                    navController.navigate(Screen.Login.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }
    }
}
