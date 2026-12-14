package com.example.proyecto_esfocar

import com.example.proyecto_esfocar.data.local.UsuarioDao
import com.example.proyecto_esfocar.data.remote.api.AuthApi
import com.example.proyecto_esfocar.data.remote.api.UsuarioApi
import com.example.proyecto_esfocar.data.remote.dto.AuthResponseDTO
import com.example.proyecto_esfocar.data.remote.dto.CambiarRolDTO
import com.example.proyecto_esfocar.data.remote.dto.LoginRequestDTO
import com.example.proyecto_esfocar.data.remote.dto.RegistroUsuarioDTO
import com.example.proyecto_esfocar.data.remote.dto.UsuarioDTO
import com.example.proyecto_esfocar.data.repository.LoginErrorReason
import com.example.proyecto_esfocar.data.repository.LoginRemoteException
import com.example.proyecto_esfocar.data.repository.UsuarioRepository
import com.example.proyecto_esfocar.model.Usuario
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class UsuarioRepositoryLoginErrorTest {

    @Test
    fun loginHttp400_muestraMensajeDelBackendSinConsultarRoom() {
        assertHttpError(
            code = 400,
            body = """{"estado":400,"mensaje":"Datos invalidos"}""",
            expectedReason = LoginErrorReason.INVALID_REQUEST,
            expectedMessage = "Datos invalidos"
        )
    }

    @Test
    fun loginHttp401_muestraCredencialesIncorrectasSinConsultarRoom() {
        assertHttpError(
            code = 401,
            body = """{"estado":401,"mensaje":"Credenciales incorrectas"}""",
            expectedReason = LoginErrorReason.UNAUTHORIZED,
            expectedMessage = "Credenciales incorrectas"
        )
    }

    @Test
    fun loginHttp403_muestraAccesoDenegadoSinConsultarRoom() {
        assertHttpError(
            code = 403,
            body = """{"estado":403,"mensaje":"Acceso denegado"}""",
            expectedReason = LoginErrorReason.FORBIDDEN,
            expectedMessage = "Acceso denegado"
        )
    }

    @Test
    fun loginHttp500_muestraErrorDelServidorSinConsultarRoom() {
        assertHttpError(
            code = 500,
            body = """{"estado":500,"mensaje":"Fallo interno"}""",
            expectedReason = LoginErrorReason.SERVER,
            expectedMessage = "Fallo interno"
        )
    }

    @Test
    fun loginSocketTimeout_distingueTimeoutSinConsultarRoom() {
        assertTransportError(
            SocketTimeoutException("timeout"),
            LoginErrorReason.TIMEOUT,
            "tardo demasiado"
        )
    }

    @Test
    fun loginUnknownHost_distingueResolucionSinConsultarRoom() {
        assertTransportError(
            UnknownHostException("host"),
            LoginErrorReason.UNKNOWN_HOST,
            "resolver"
        )
    }

    @Test
    fun loginConnectException_distingueConexionSinConsultarRoom() {
        assertTransportError(
            ConnectException("connection refused"),
            LoginErrorReason.CONNECTION,
            "establecer conexion"
        )
    }

    @Test
    fun loginIOExceptionGeneral_distingueErrorDeRedSinConsultarRoom() {
        assertTransportError(
            IOException("network failure"),
            LoginErrorReason.NETWORK,
            "error de red"
        )
    }

    @Test
    fun cambiarRolUsuarioRemoto_sinTokenValido_retornaError401SinPeticion() {
        val dao = RecordingUsuarioDao()
        val result = runBlocking {
            UsuarioRepository(dao, tokenManager = null).cambiarRolUsuarioRemoto(1L, "PROFESOR")
        }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("valida con token") == true)
    }

    @Test
    fun cambiarRolUsuarioRemoto_conTokenValido_enviaEncabezadoAuthorizationBearer() {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"idUsuario":1,"correo":"admin@esfocar.cl","rol":"PROFESOR","activo":true}""")
            )

            val retrofit = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(OkHttpClient())
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            val usuarioApiMock = retrofit.create(UsuarioApi::class.java)

            val response = runBlocking {
                usuarioApiMock.cambiarRolUsuario(1L, CambiarRolDTO("PROFESOR"), authHeader = "Bearer mock_jwt_token_123")
            }

            val requestRecorded = server.takeRequest()
            assertEquals("PUT", requestRecorded.method)
            assertEquals("/api/usuarios/1/rol", requestRecorded.path)
            assertEquals("Bearer mock_jwt_token_123", requestRecorded.getHeader("Authorization"))
            assertTrue(response.isSuccessful)
        }
    }

    private fun assertHttpError(
        code: Int,
        body: String,
        expectedReason: LoginErrorReason,
        expectedMessage: String
    ) {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(code).setBody(body))
            val authApi = createAuthApi(server)
            val dao = RecordingUsuarioDao()
            val result = runBlocking {
                UsuarioRepository(dao, authApi = authApi)
                    .loginRemoto("user@esfocar.cl", "Password1")
            }

            val exception = result.exceptionOrNull() as LoginRemoteException
            assertEquals(expectedReason, exception.reason)
            assertEquals(expectedMessage, exception.message)
            assertFalse(dao.loginCalled)
        }
    }

    private fun assertTransportError(
        failure: IOException,
        expectedReason: LoginErrorReason,
        expectedText: String
    ) {
        val dao = RecordingUsuarioDao()
        val result = runBlocking {
            UsuarioRepository(
                dao,
                authApi = FailingAuthApi(failure)
            ).loginRemoto("user@esfocar.cl", "Password1")
        }

        val exception = result.exceptionOrNull() as LoginRemoteException
        assertEquals(expectedReason, exception.reason)
        assertTrue(exception.message.orEmpty().contains(expectedText))
        assertEquals(failure, exception.cause)
        assertFalse(dao.loginCalled)
    }

    private fun createAuthApi(server: MockWebServer): AuthApi =
        Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthApi::class.java)

    private class FailingAuthApi(
        private val failure: IOException
    ) : AuthApi {
        override suspend fun registrarUsuario(
            registroDTO: RegistroUsuarioDTO
        ): Response<UsuarioDTO> = throw failure

        override suspend fun login(
            loginDTO: LoginRequestDTO
        ): Response<AuthResponseDTO> = throw failure
    }

    private class RecordingUsuarioDao : UsuarioDao {
        var loginCalled = false

        override suspend fun insertarUsuario(usuario: Usuario): Long = 1L

        override suspend fun login(email: String, password: String): Usuario? {
            loginCalled = true
            return null
        }

        override suspend fun obtenerUsuarioPorEmail(email: String): Usuario? = null

        override suspend fun obtenerTodosLosUsuarios(): List<Usuario> = emptyList()

        override suspend fun actualizarUsuario(usuario: Usuario): Int = 0

        override suspend fun eliminarUsuario(usuario: Usuario): Int = 0
    }
}
