package cl.myciclo.eva.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.LinkedBlockingQueue

class EvaApiTest {
    @Test
    fun rutasDeSesionYCrudRespetanElContratoHttp() = runBlocking {
        val solicitudes = LinkedBlockingQueue<Solicitud>()
        val cliente = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                val path = request.url.encodedPath
                val method = request.method
                val buffer = Buffer()
                request.body?.writeTo(buffer)
                solicitudes.add(Solicitud(path, method, request.header("Authorization"), buffer.readUtf8()))
                val perfil = """{"id":7,"nombre":"EVA","correo":"eva@example.com","fechaNacimiento":null}"""
                val inicio = """{"id":11,"usuarioId":7,"fecha":"2026-11-28"}"""
                val bitacora = """{"id":12,"usuarioId":7,"fecha":"2026-11-28","patron":"Gotas"}"""
                val json = when {
                    path.endsWith("/login") -> """{"token":"token-de-prueba","usuario":$perfil}"""
                    path.startsWith("/api/v1/usuarios/") -> perfil
                    path.endsWith("/inicios-menstruales") && method == "GET" -> "[$inicio]"
                    path.contains("/inicios-menstruales") -> inicio
                    path.endsWith("/bitacoras") && method == "GET" -> "[$bitacora]"
                    else -> bitacora
                }
                val status = when {
                    method == "DELETE" -> 204
                    method == "POST" && !path.endsWith("/login") -> 201
                    else -> 200
                }
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                    .code(status).message("Respuesta de prueba")
                    .body((if (status == 204) "" else json).toResponseBody("application/json".toMediaType()))
                    .build()
        }.build()

        try {
            val api = Retrofit.Builder().baseUrl("https://gateway.example/")
                .client(cliente)
                .addConverterFactory(GsonConverterFactory.create())
                .build().create(EvaApi::class.java)
            assertEquals(7L, api.registrar(RegistroRequest("EVA", "eva@example.com", "clave-prueba")).id)
            val login = api.login(LoginRequest("eva@example.com", "clave-prueba"))
            val token = "Bearer ${login.token}"
            assertEquals("Bearer token-de-prueba", token)
            assertEquals(7L, api.perfil(token).id)
            api.actualizarPerfil(token, PerfilRequest("EVA", "2000-05-01"))
            val fecha = InicioRequest("2026-11-28")
            val inicio = api.crearInicio(token, fecha)
            assertEquals(11L, api.inicios(token).single().id)
            api.actualizarInicio(token, inicio.id, fecha)
            api.eliminarInicio(token, inicio.id)

            val datos = BitacoraDatos(fecha.fecha, "Gotas", null, null, null, null, null)
            val bitacora = api.crearBitacora(token, datos)
            assertEquals("Gotas", api.bitacoras(token).single().patron)
            api.actualizarBitacora(token, bitacora.id, datos)
            api.eliminarBitacora(token, bitacora.id)

            assertEquals(listOf(
                "POST /api/v1/usuarios/registro",
                "POST /api/v1/usuarios/login",
                "GET /api/v1/usuarios/perfil",
                "PUT /api/v1/usuarios/perfil",
                "POST /api/v1/seguimiento/inicios-menstruales",
                "GET /api/v1/seguimiento/inicios-menstruales",
                "PUT /api/v1/seguimiento/inicios-menstruales/11",
                "DELETE /api/v1/seguimiento/inicios-menstruales/11",
                "POST /api/v1/seguimiento/bitacoras",
                "GET /api/v1/seguimiento/bitacoras",
                "PUT /api/v1/seguimiento/bitacoras/12",
                "DELETE /api/v1/seguimiento/bitacoras/12"
            ), solicitudes.map { "${it.metodo} ${it.ruta}" })
            assertEquals(listOf(null, null) + List(10) { token }, solicitudes.map { it.autorizacion })
            assertEquals("""{"fecha":"2026-11-28"}""", solicitudes.elementAt(4).cuerpo)
        } finally {
            cliente.dispatcher.executorService.shutdown()
        }
    }

    private data class Solicitud(val ruta: String, val metodo: String, val autorizacion: String?, val cuerpo: String)
}
