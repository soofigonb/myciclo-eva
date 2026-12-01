package cl.myciclo.eva.data.repository

import android.content.Context
import android.content.SharedPreferences
import cl.myciclo.eva.data.local.SesionManager
import cl.myciclo.eva.data.local.dao.InicioMenstrualDao
import cl.myciclo.eva.data.local.dao.RegistroDiarioDao
import cl.myciclo.eva.data.local.entities.InicioMenstrualEntity
import cl.myciclo.eva.data.local.entities.RegistroDiarioEntity
import cl.myciclo.eva.data.remote.BitacoraDatos
import cl.myciclo.eva.data.remote.BitacoraDto
import cl.myciclo.eva.data.remote.EvaApi
import cl.myciclo.eva.data.remote.EvaGateway
import cl.myciclo.eva.data.remote.InicioDto
import cl.myciclo.eva.data.remote.InicioRequest
import cl.myciclo.eva.data.remote.LoginRequest
import cl.myciclo.eva.data.remote.LoginResponse
import cl.myciclo.eva.data.remote.PerfilDto
import cl.myciclo.eva.data.remote.PerfilRequest
import cl.myciclo.eva.data.remote.RegistroRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when` as stub
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class RepositoriosTest {
    @get:Rule val archivos = TemporaryFolder()

    private val api = mock(EvaApi::class.java)
    private val sesion = mock(SesionManager::class.java)
    private val gateway = EvaGateway(sesion, api)
    private val context = mock(Context::class.java)
    private val inicios = mock(InicioMenstrualDao::class.java)
    private val diarios = mock(RegistroDiarioDao::class.java)

    private val token = "Bearer prueba"
    private val fecha = "2026-01-10"
    private val siguiente = "2026-01-11"

    private suspend fun ciclo(usuario: Long, locales: List<RegistroDiarioEntity> = emptyList()): CicloRepository {
        stub(context.applicationContext).thenReturn(context)
        stub(context.filesDir).thenReturn(archivos.root)
        stub(inicios.obtenerTodosInicios()).thenReturn(flowOf(emptyList()))
        stub(diarios.obtenerTodosLosRegistros()).thenReturn(flowOf(locales))
        stub(sesion.tokenDe(usuario)).thenReturn("prueba")
        return CicloRepository(inicios, diarios, context, gateway, usuario)
    }

    @Test fun inicioRemotoSeCargaCreaEditaYElimina() = runBlocking {
        val repo = ciclo(7)
        stub(api.inicios(token)).thenReturn(listOf(InicioDto(1, fecha)))
        stub(api.bitacoras(token)).thenReturn(emptyList())
        stub(api.crearInicio(token, InicioRequest(siguiente))).thenReturn(InicioDto(2, siguiente))
        val fechaEditada = "2026-01-12"
        stub(api.actualizarInicio(token, 2, InicioRequest(fechaEditada))).thenReturn(InicioDto(2, fechaEditada))

        repo.cargarSeguimiento()
        assertEquals(fecha, repo.obtenerUltimoInicio()?.fechaIso)
        repo.registrarInicioMenstrual(siguiente)
        assertEquals(listOf(siguiente, fecha), repo.todosLosInicios.first().map { it.fechaIso })
        repo.editarInicioMenstrual(siguiente, fechaEditada)
        assertEquals(fechaEditada, repo.obtenerUltimoInicio()?.fechaIso)
        repo.eliminarInicioMenstrual(fechaEditada)
        verify(api).eliminarInicio(token, 2)
        assertEquals(fecha, repo.obtenerUltimoInicio()?.fechaIso)
        assertTrue(runCatching { repo.eliminarInicioMenstrual(siguiente) }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun bitacoraRemotaMantieneLaFotoLocalYEliminaElRegistro() = runBlocking {
        val carpeta = archivos.newFolder("muestras_eva")
        val foto = carpeta.resolve("muestra.jpg").apply { writeText("foto de prueba") }
        val local = RegistroDiarioEntity(fechaIso = fecha, fotoPath = foto.path)
        val repo = ciclo(7, listOf(local))
        val registro = local.copy(patron = "Gotas")
        val datos = BitacoraDatos(fecha, "Gotas", "", "", "", "", "")
        val creada = BitacoraDto(9, fecha, "Gotas", null, null, null, null, null)
        stub(api.crearBitacora(token, datos)).thenReturn(creada)
        stub(api.actualizarBitacora(token, 9, datos.copy(notas = "Editada")))
            .thenReturn(creada.copy(notas = "Editada"))
        stub(diarios.obtenerRegistroPorFecha(fecha)).thenReturn(null, local, local, local, null)
        stub(diarios.obtenerRutasFotografias()).thenReturn(emptyList())

        repo.registrarDiario(registro)
        assertEquals(foto.path, repo.todosLosRegistrosDiarios.first().single().fotoPath)
        repo.registrarDiario(registro.copy(notas = "Editada"))
        assertEquals("Editada", repo.obtenerRegistroPorFecha(fecha)?.notas)
        repo.eliminarRegistroDiario(registro)
        verify(api).eliminarBitacora(token, 9)
        verify(diarios).eliminarRegistro(local)
        assertFalse(foto.exists())
        assertNull(repo.obtenerRegistroPorFecha(fecha))

        val nueva = registro.copy(fotoPath = null, estadoAnimo = "Tranquila")
        stub(api.crearBitacora(token, datos.copy(estadoAnimo = "Tranquila")))
            .thenReturn(creada.copy(id = 10, estadoAnimo = "Tranquila"))
        repo.registrarDiario(nueva)

        assertEquals("Tranquila", repo.todosLosRegistrosDiarios.first().single().estadoAnimo)
        assertEquals("Tranquila", repo.obtenerRegistroPorFecha(fecha)?.estadoAnimo)
    }

    @Test fun invitadaUsaDaosYDetectaFechasDuplicadas() = runBlocking {
        val repo = ciclo(0)
        val inicio = InicioMenstrualEntity(fechaIso = fecha)
        val registro = RegistroDiarioEntity(fechaIso = fecha, patron = "Gotas")
        stub(inicios.insertarSiNoExiste(inicio)).thenReturn(true, false)
        stub(inicios.obtenerUltimoInicio()).thenReturn(inicio)
        stub(diarios.obtenerRegistroPorFecha(fecha)).thenReturn(null, registro, registro, null)

        repo.cargarSeguimiento()
        repo.registrarInicioMenstrual(fecha)
        assertEquals(inicio, repo.obtenerUltimoInicio())
        assertTrue(runCatching { repo.registrarInicioMenstrual(fecha) }.exceptionOrNull() is IllegalArgumentException)
        repo.editarInicioMenstrual(fecha, siguiente)
        repo.eliminarInicioMenstrual(siguiente)
        verify(inicios).cambiarFecha(fecha, siguiente)
        verify(inicios).eliminarPorFecha(siguiente)
        repo.registrarDiario(registro)
        assertEquals(registro, repo.obtenerRegistroPorFecha(fecha))
        repo.eliminarRegistroDiario(registro)
        repo.eliminarRegistroDiario(registro)
        verify(diarios).insertarRegistro(registro)
        verify(diarios).eliminarRegistro(registro)
        verifyNoInteractions(api)
    }

    @Test fun autenticacionNormalizaDatosYActualizaPerfil() = runBlocking {
        val prefs = mock(SharedPreferences::class.java)
        val editor = mock(SharedPreferences.Editor::class.java)
        stub(context.getSharedPreferences(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt()))
            .thenReturn(prefs)
        stub(prefs.edit()).thenReturn(editor)
        stub(editor.putString("7", "foto.jpg")).thenReturn(editor)
        stub(prefs.getString("7", null)).thenReturn("foto.jpg")
        stub(sesion.tokenDe(7)).thenReturn("prueba")
        val perfil = PerfilDto(7, "EVA", "eva@example.com", "2000-01-01")
        val alta = RegistroRequest("EVA", "eva@example.com", "clave")
        stub(api.registrar(alta)).thenReturn(perfil)
        stub(api.login(LoginRequest("eva@example.com", "clave"))).thenReturn(LoginResponse("prueba", perfil))
        stub(api.perfil(token)).thenReturn(perfil)
        val repo = AuthRepository(gateway, sesion, context)

        assertTrue(runCatching { repo.registrar("EVA", "eva@example.com", "clave", "otra") }.isFailure)
        repo.registrar(" EVA ", " EVA@EXAMPLE.COM ", "clave", "clave")
        verify(api).registrar(alta)
        repo.iniciarSesion(" EVA@EXAMPLE.COM ", "clave")
        verify(sesion).iniciarSesion(7, "prueba")
        assertEquals("foto.jpg", repo.obtenerPerfil(7).fotoPerfilPath)
        repo.actualizarNombre(7, " Nombre ")
        verify(api).actualizarPerfil(token, PerfilRequest("Nombre", "2000-01-01"))
        repo.actualizarPerfil(7, " EVA ", "2001-02-03", "foto.jpg")
        verify(api).actualizarPerfil(token, PerfilRequest("EVA", "2001-02-03"))
        verify(editor).apply()
    }

    @Test fun gatewayInformaErroresDeConexionValidacionYSesion() = runBlocking {
        val repo = ciclo(7)
        val solicitud = InicioRequest(fecha)
        stub(api.crearInicio(token, solicitud))
            .thenAnswer { throw IOException("sin red") }
            .thenThrow(HttpException(Response.error<InicioDto>(400, """{"campos":{"fecha":"Fecha inválida"}}""".toResponseBody())))
            .thenThrow(HttpException(Response.error<InicioDto>(409, """{"mensaje":"Registro duplicado"}""".toResponseBody())))
            .thenThrow(HttpException(Response.error<InicioDto>(500, "".toResponseBody())))
            .thenThrow(HttpException(Response.error<InicioDto>(401, "".toResponseBody())))
        val errores = List(5) { runCatching { repo.registrarInicioMenstrual(fecha) }.exceptionOrNull()?.message }
        assertEquals(listOf(
            "No se pudo conectar con el servidor. Comprueba tu conexión.",
            "Fecha inválida",
            "Registro duplicado",
            "No se pudo completar la solicitud (HTTP 500).",
            "Tu sesión terminó. Vuelve a iniciar sesión."
        ), errores)
        verify(sesion).cerrarSesionSiCoincide(7, "prueba")
        assertTrue(repo.todosLosInicios.first().isEmpty())
        stub(sesion.tokenDe(7)).thenReturn(null)
        assertEquals("Inicia sesión para continuar.", runCatching { repo.cargarSeguimiento() }.exceptionOrNull()?.message)
    }
}
