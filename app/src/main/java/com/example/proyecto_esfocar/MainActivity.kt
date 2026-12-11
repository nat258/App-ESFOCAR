package com.example.proyecto_esfocar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.proyecto_esfocar.data.local.EsfocarDatabase
import com.example.proyecto_esfocar.data.local.TokenManager
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.repository.DocumentoRepository
import com.example.proyecto_esfocar.data.repository.EvaluacionesRepository
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.data.worker.SincronizacionEvaluacionesWorker
import com.example.proyecto_esfocar.ui.navigation.AppNavigation
import com.example.proyecto_esfocar.ui.theme.Proyecto_EsfocarTheme
import com.example.proyecto_esfocar.viewmodel.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Inicializar TokenManager y RetrofitClient
        val tokenManager = TokenManager(applicationContext)
        RetrofitClient.inicializar(tokenManager)

        val database = EsfocarDatabase.getDatabase(this)
        val usuarioRepository = UsuarioRepository(database.usuarioDao(), tokenManager)

        lifecycleScope.launch {
            usuarioRepository.crearAdministradorDemo()
        }

        val documentoRepository = DocumentoRepository(database.documentoDao(), applicationContext)
        val evaluacionesRepository = EvaluacionesRepository(
            respuestaPendienteDao = database.respuestaPendienteDao(),
            preguntaCacheDao = database.preguntaCacheDao(),
            tokenManager = tokenManager,
            context = applicationContext
        )

        // Reactivar sincronizacion con WorkManager si hay sesion activa al iniciar
        if (tokenManager.haySesionActiva()) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val workRequest = OneTimeWorkRequestBuilder<SincronizacionEvaluacionesWorker>()
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                    "sincronizar_evaluaciones",
                    ExistingWorkPolicy.KEEP,
                    workRequest
                )
            } catch (_: Exception) { }
        }

        val loginViewModel = LoginViewModel(usuarioRepository)
        val registroViewModel = RegistroViewModel(usuarioRepository)
        val documentosViewModel = DocumentosViewModel(documentoRepository, tokenManager)
        val perfilViewModel = PerfilViewModel(usuarioRepository)
        val triviaViewModel = TriviaViewModel(evaluacionesRepository)
        val simulacrosViewModel = SimulacrosViewModel(evaluacionesRepository)
        val historialProgresoViewModel = HistorialProgresoViewModel(evaluacionesRepository)

        setContent {
            Proyecto_EsfocarTheme {
                AppNavigation(
                    loginViewModel = loginViewModel,
                    registroViewModel = registroViewModel,
                    documentosViewModel = documentosViewModel,
                    perfilViewModel = perfilViewModel,
                    triviaViewModel = triviaViewModel,
                    simulacrosViewModel = simulacrosViewModel,
                    historialProgresoViewModel = historialProgresoViewModel,
                    usuarioRepository = usuarioRepository,
                    tokenManager = tokenManager
                )
            }
        }
    }
}
