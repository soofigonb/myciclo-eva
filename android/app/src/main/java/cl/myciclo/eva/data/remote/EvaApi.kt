package cl.myciclo.eva.data.remote

import cl.myciclo.eva.BuildConfig
import cl.myciclo.eva.data.local.SesionManager
import com.google.gson.Gson
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import java.io.IOException

internal data class RegistroRequest(val nombre: String, val correo: String, val contrasena: String)
internal data class LoginRequest(val correo: String, val contrasena: String)
internal data class LoginResponse(val token: String, val usuario: PerfilDto)
internal data class PerfilDto(val id: Long, val nombre: String, val correo: String, val fechaNacimiento: String?)
internal data class PerfilRequest(val nombre: String, val fechaNacimiento: String?)
internal data class InicioRequest(val fecha: String)
internal data class InicioDto(val id: Long, val fecha: String)
internal data class BitacoraDatos(
    val fecha: String,
    val patron: String?,
    val sintomas: String?,
    val estadoAnimo: String?,
    val flujoMenstrual: String?,
    val flujoVaginal: String?,
    val notas: String?
)
internal data class BitacoraDto(
    val id: Long,
    val fecha: String,
    val patron: String?,
    val sintomas: String?,
    val estadoAnimo: String?,
    val flujoMenstrual: String?,
    val flujoVaginal: String?,
    val notas: String?
)

internal interface EvaApi {
    @POST("api/v1/usuarios/registro")
    suspend fun registrar(@Body datos: RegistroRequest): PerfilDto

    @POST("api/v1/usuarios/login")
    suspend fun login(@Body datos: LoginRequest): LoginResponse

    @GET("api/v1/usuarios/perfil")
    suspend fun perfil(@Header("Authorization") token: String): PerfilDto

    @PUT("api/v1/usuarios/perfil")
    suspend fun actualizarPerfil(@Header("Authorization") token: String, @Body datos: PerfilRequest): PerfilDto

    @GET("api/v1/seguimiento/inicios-menstruales")
    suspend fun inicios(@Header("Authorization") token: String): List<InicioDto>

    @POST("api/v1/seguimiento/inicios-menstruales")
    suspend fun crearInicio(@Header("Authorization") token: String, @Body datos: InicioRequest): InicioDto

    @PUT("api/v1/seguimiento/inicios-menstruales/{id}")
    suspend fun actualizarInicio(@Header("Authorization") token: String, @Path("id") id: Long, @Body datos: InicioRequest): InicioDto

    @DELETE("api/v1/seguimiento/inicios-menstruales/{id}")
    suspend fun eliminarInicio(@Header("Authorization") token: String, @Path("id") id: Long)

    @GET("api/v1/seguimiento/bitacoras")
    suspend fun bitacoras(@Header("Authorization") token: String): List<BitacoraDto>

    @POST("api/v1/seguimiento/bitacoras")
    suspend fun crearBitacora(@Header("Authorization") token: String, @Body datos: BitacoraDatos): BitacoraDto

    @PUT("api/v1/seguimiento/bitacoras/{id}")
    suspend fun actualizarBitacora(@Header("Authorization") token: String, @Path("id") id: Long, @Body datos: BitacoraDatos): BitacoraDto

    @DELETE("api/v1/seguimiento/bitacoras/{id}")
    suspend fun eliminarBitacora(@Header("Authorization") token: String, @Path("id") id: Long)
}

internal class EvaGateway(
    private val sesion: SesionManager,
    private val apiOverride: EvaApi? = null
) {
    private val gson = Gson()
    private val api by lazy {
        apiOverride ?: crearApi()
    }

    private fun crearApi(): EvaApi {
        require(BuildConfig.GATEWAY_URL.isNotBlank()) { "Configura EVA_GATEWAY_URL para conectar la app al Gateway." }
        return Retrofit.Builder()
            .baseUrl(BuildConfig.GATEWAY_URL)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(EvaApi::class.java)
    }

    suspend fun <T> publica(operacion: suspend EvaApi.() -> T): T = solicitar {
        api.operacion()
    }

    suspend fun <T> protegida(id: Long, operacion: suspend EvaApi.(String) -> T): T {
        val token = sesion.tokenDe(id) ?: throw IllegalArgumentException("Inicia sesión para continuar.")
        return solicitar(alNoAutenticado = { sesion.cerrarSesionSiCoincide(id, token) }) {
            api.operacion("Bearer $token")
        }
    }

    private suspend fun <T> solicitar(
        alNoAutenticado: (suspend () -> Unit)? = null,
        operacion: suspend () -> T
    ): T = try {
        operacion()
    } catch (e: HttpException) {
        if (e.code() == 401 && alNoAutenticado != null) {
            alNoAutenticado()
            throw IllegalArgumentException("Tu sesión terminó. Vuelve a iniciar sesión.")
        }
        val detalle = runCatching {
            e.response()?.errorBody()?.use { gson.fromJson(it.charStream(), ErrorApi::class.java) }
        }.getOrNull()
        throw IllegalArgumentException(
            detalle?.campos?.values?.firstOrNull() ?: detalle?.mensaje
            ?: "No se pudo completar la solicitud (HTTP ${e.code()})."
        )
    } catch (e: IOException) {
        throw IllegalArgumentException("No se pudo conectar con el servidor. Comprueba tu conexión.", e)
    }

    private data class ErrorApi(val mensaje: String?, val campos: Map<String, String>?)
}
