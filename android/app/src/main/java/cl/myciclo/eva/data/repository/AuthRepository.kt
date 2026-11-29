package cl.myciclo.eva.data.repository

import android.content.Context
import cl.myciclo.eva.BuildConfig
import cl.myciclo.eva.data.local.SesionManager
import cl.myciclo.eva.data.remote.EvaGateway
import cl.myciclo.eva.data.remote.LoginRequest
import cl.myciclo.eva.data.remote.PerfilDto
import cl.myciclo.eva.data.remote.PerfilRequest
import cl.myciclo.eva.data.remote.RegistroRequest
import java.util.Locale

data class UsuarioPerfil(
    val id: Long,
    val nombre: String,
    val correo: String,
    val fechaNacimiento: String? = null,
    val fotoPerfilPath: String? = null
)

class AuthRepository internal constructor(
    private val gateway: EvaGateway,
    private val sesion: SesionManager,
    context: Context
) {
    private val fotos = context.getSharedPreferences(
        "fotos_perfil_remoto_${BuildConfig.GATEWAY_URL.hashCode()}", Context.MODE_PRIVATE
    )

    suspend fun registrar(nombre: String, correo: String, contrasena: String, confirmacion: String) {
        require(contrasena == confirmacion) { "Las contraseñas no coinciden." }
        gateway.publica { registrar(RegistroRequest(nombre.trim(), normalizarCorreo(correo), contrasena)) }
    }

    suspend fun iniciarSesion(correo: String, contrasena: String) {
        val respuesta = gateway.publica { login(LoginRequest(normalizarCorreo(correo), contrasena)) }
        sesion.iniciarSesion(respuesta.usuario.id, respuesta.token)
    }

    suspend fun obtenerPerfil(id: Long): UsuarioPerfil =
        gateway.protegida(id) { token -> perfil(token) }.toPerfil()

    suspend fun actualizarNombre(id: Long, nombre: String) {
        val actual = obtenerPerfil(id)
        gateway.protegida(id) { token ->
            actualizarPerfil(token, PerfilRequest(nombre.trim(), actual.fechaNacimiento))
        }
    }

    suspend fun actualizarPerfil(id: Long, nombre: String, fechaNacimiento: String, fotoPerfilPath: String?) {
        gateway.protegida(id) { token ->
            actualizarPerfil(token, PerfilRequest(nombre.trim(), fechaNacimiento))
        }
        fotos.edit().putString(id.toString(), fotoPerfilPath).apply()
    }

    private fun normalizarCorreo(correo: String): String = correo.trim().lowercase(Locale.ROOT)

    private fun PerfilDto.toPerfil() = UsuarioPerfil(id, nombre, correo, fechaNacimiento,
        fotos.getString(id.toString(), null))
}
