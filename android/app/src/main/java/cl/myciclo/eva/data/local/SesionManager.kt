package cl.myciclo.eva.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.myciclo.eva.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// Una única instancia de DataStore para este archivo.
private val Context.sesionDataStore by preferencesDataStore(
    name = "sesion_eva"
)

class SesionManager(context: Context) {

    private val dataStore =
        context.applicationContext.sesionDataStore

    private val usuarioIdKey = longPreferencesKey(
        "usuario_id"
    )
    private val tokenKey = stringPreferencesKey("token_remoto")
    private val servidorKey = stringPreferencesKey("servidor_remoto")
    private val _sesionVencida = MutableStateFlow(false)
    val sesionVencida = _sesionVencida.asStateFlow()

    fun confirmarSesionVencida() {
        _sesionVencida.value = false
    }

    /*
     * null: sin sesión.
     * 0: modo invitada.
     * Mayor que 0: cuenta remota con token asociado.
     */
    val usuarioId: Flow<Long?> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferencias ->
            preferencias[usuarioIdKey]?.takeIf { id ->
                id == 0L || (id > 0L && preferencias[servidorKey] == BuildConfig.GATEWAY_URL &&
                    !preferencias[tokenKey].isNullOrBlank())
            }
        }

    suspend fun iniciarSesion(usuarioId: Long, token: String) {
        require(usuarioId > 0L) {
            "La cuenta seleccionada no es válida."
        }

        require(token.isNotBlank()) { "El servidor no devolvió un token válido." }
        dataStore.edit { preferencias ->
            preferencias[usuarioIdKey] = usuarioId
            preferencias[tokenKey] = token
            preferencias[servidorKey] = BuildConfig.GATEWAY_URL
        }
    }

    suspend fun tokenDe(usuarioId: Long): String? {
        val preferencias = dataStore.data.first()
        return preferencias[tokenKey].takeIf {
            preferencias[usuarioIdKey] == usuarioId && preferencias[servidorKey] == BuildConfig.GATEWAY_URL
        }
    }

    suspend fun cerrarSesionSiCoincide(usuarioId: Long, token: String) {
        var vencida = false
        dataStore.edit { preferencias ->
            if (preferencias[usuarioIdKey] == usuarioId && preferencias[tokenKey] == token) {
                preferencias.remove(usuarioIdKey)
                preferencias.remove(tokenKey)
                preferencias.remove(servidorKey)
                vencida = true
            }
        }
        if (vencida) _sesionVencida.value = true
    }

    suspend fun entrarComoInvitada() {
        dataStore.edit { preferencias ->
            preferencias[usuarioIdKey] = 0L
            preferencias.remove(tokenKey)
            preferencias.remove(servidorKey)
        }
    }

    suspend fun cerrarSesion() {
        dataStore.edit { preferencias ->
            preferencias.remove(usuarioIdKey)
            preferencias.remove(tokenKey)
            preferencias.remove(servidorKey)
        }
    }
}
