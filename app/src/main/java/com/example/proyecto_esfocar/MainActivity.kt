
package com.example.proyecto_esfocar

import android.os.Bundle
import android.os.Build
import android.util.Log
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.proyecto_esfocar.data.local.EsfocarDatabase
import com.example.proyecto_esfocar.data.repository.DocumentoRepository
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.data.remote.RetrofitClient
import com.example.proyecto_esfocar.data.remote.api.ConexionApi
import com.example.proyecto_esfocar.ui.navigation.AppNavigation
import com.example.proyecto_esfocar.ui.theme.Proyecto_EsfocarTheme
import com.example.proyecto_esfocar.viewmodel.DocumentosViewModel
import com.example.proyecto_esfocar.viewmodel.LoginViewModel
import com.example.proyecto_esfocar.viewmodel.RegistroViewModel
import com.example.proyecto_esfocar.viewmodel.PerfilViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class MainActivity : ComponentActivity() {

    // Permiso de red local para Android 17
    private val permisoRedLocal =
        "android.permission.ACCESS_LOCAL_NETWORK"

    // Solicitud del permiso al usuario
    private val solicitarPermisoRedLocal =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { concedido ->

            if (concedido) {
                Log.d("ESFOCAR_API", "Permiso de red local concedido")
                probarConexion()
            } else {
                Log.e("ESFOCAR_API", "Permiso de red local denegado")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = EsfocarDatabase.getDatabase(this)
        val usuarioRepository = UsuarioRepository(database.usuarioDao())

        lifecycleScope.launch {
            usuarioRepository.crearAdministradorDemo()
        }

        val documentoRepository =
            DocumentoRepository(database.documentoDao())

        val loginViewModel = LoginViewModel(usuarioRepository)
        val registroViewModel = RegistroViewModel(usuarioRepository)
        val documentosViewModel = DocumentosViewModel(documentoRepository)
        val perfilViewModel = PerfilViewModel(usuarioRepository)

        setContent {
            Proyecto_EsfocarTheme {
                AppNavigation(
                    loginViewModel = loginViewModel,
                    registroViewModel = registroViewModel,
                    documentosViewModel = documentosViewModel,
                    perfilViewModel = perfilViewModel,
                    usuarioRepository = usuarioRepository
                )
            }
        }

        // Prueba temporal solo durante el desarrollo
        if (applicationInfo.flags and
            android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        ) {
            verificarPermisoRedLocal()
        }
    }

    // Verificar permiso segun la version de Android
    private fun verificarPermisoRedLocal() {

        if (Build.VERSION.SDK_INT >= 37) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    permisoRedLocal
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                probarConexion()
            } else {
                solicitarPermisoRedLocal.launch(permisoRedLocal)
            }

        } else {
            probarConexion()
        }
    }

    // Funcion temporal para verificar la conexion
    private fun probarConexion() {

        lifecycleScope.launch {

            try {
                Log.d("ESFOCAR_API", "Iniciando prueba de conexion")

                val api = RetrofitClient.usuarios
                    .create(ConexionApi::class.java)

                val respuesta = api.verificarConexion()

                Log.d("ESFOCAR_API", "Estado: ${respuesta.estado}")
                Log.d("ESFOCAR_API", "Base de datos: ${respuesta.baseDatos}")
                Log.d("ESFOCAR_API", "Motor: ${respuesta.motor}")

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ESFOCAR_API", "Error de conexion", e)
            }
        }
    }
}
