package cl.myciclo.eva.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.myciclo.eva.data.local.SesionManager
import cl.myciclo.eva.data.local.entities.InicioMenstrualEntity
import cl.myciclo.eva.data.local.entities.RegistroDiarioEntity
import cl.myciclo.eva.data.remote.ClimaRepository
import cl.myciclo.eva.data.remote.OpenMeteoApi
import cl.myciclo.eva.data.remote.PronosticoDto
import cl.myciclo.eva.data.remote.TiempoActualDto
import cl.myciclo.eva.data.repository.AuthRepository
import cl.myciclo.eva.data.repository.CicloRepository
import cl.myciclo.eva.data.repository.UsuarioPerfil
import cl.myciclo.eva.ui.screens.auth.CuentaViewModel
import cl.myciclo.eva.ui.screens.auth.LoginViewModel
import cl.myciclo.eva.ui.screens.auth.RegistroViewModel
import cl.myciclo.eva.ui.screens.bitacora.RegistroDiarioViewModel
import cl.myciclo.eva.ui.screens.calendario.CalendarioViewModel
import cl.myciclo.eva.ui.screens.historial.HistorialViewModel
import cl.myciclo.eva.ui.screens.inicio.ClimaEstado
import cl.myciclo.eva.ui.screens.inicio.ClimaViewModel
import cl.myciclo.eva.ui.screens.inicio.InicioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import java.io.IOException
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class FlujosViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val modelos = mutableListOf<ViewModel>()
    private val fecha = "2026-01-10"
    private val registro = RegistroDiarioEntity(fechaIso = fecha, patron = "Gotas", notas = "Observación")

    @Before fun preparar() { Dispatchers.setMain(dispatcher) }

    @After fun limpiar() {
        modelos.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    private fun <T : ViewModel> observar(modelo: T): T = modelo.also { modelos.add(it) }

    private fun ciclo(inicios: List<InicioMenstrualEntity> = emptyList()): CicloRepository =
        mock(CicloRepository::class.java).also {
            `when`(it.todosLosInicios).thenReturn(MutableStateFlow(inicios))
            `when`(it.todosLosRegistrosDiarios).thenReturn(MutableStateFlow(listOf(registro)))
        }

    @Test fun inicioCalculaDiaEImpideGuardarFechasInvalidas() = runTest {
        val hoy = LocalDate.now()
        val repo = ciclo(listOf(InicioMenstrualEntity(1, hoy.minusDays(2).toString()),
            InicioMenstrualEntity(2, hoy.plusDays(1).toString()), InicioMenstrualEntity(3, "inválida")))
        val vm = observar(InicioViewModel(repo))
        try {
            runCurrent()
            assertEquals(3, vm.estado.value.diaDelCiclo)
            vm.prepararFormulario()
            for (valor in listOf("ayer", "2026-02-30", hoy.plusDays(1).toString())) {
                vm.cambiarFecha(valor)
                vm.registrarNuevoInicio()
                assertNotNull(vm.estado.value.errorFecha)
            }
            vm.cambiarFecha(fecha)
            vm.registrarNuevoInicio()
            assertTrue(vm.estado.value.guardando)
            vm.registrarNuevoInicio()
            runCurrent()
            assertTrue(vm.estado.value.guardado)
            verify(repo).registrarInicioMenstrual(fecha)
            vm.confirmarGuardado()
            assertFalse(vm.estado.value.guardado)
            `when`(repo.registrarInicioMenstrual(fecha)).thenThrow(IllegalArgumentException("Fecha repetida"))
            vm.registrarNuevoInicio()
            runCurrent()
            assertEquals("Fecha repetida", vm.estado.value.errorFecha)
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test fun bitacoraCargaValidaGuardaYEliminaConEstadosObservables() = runTest {
        val repo = ciclo()
        `when`(repo.obtenerRegistroPorFecha(fecha)).thenReturn(registro)
        val vm = observar(RegistroDiarioViewModel(repo, fecha))
        assertTrue(vm.estado.value.cargando)
        runCurrent()
        assertEquals(registro, vm.estado.value.registro)
        vm.guardarRegistro("otro", "", "", "", "", "", null)
        assertNotNull(vm.estado.value.errorPatron)
        vm.limpiarErrorPatron()
        vm.guardarRegistro("Gotas", "", "", "", "", " Observación ", null)
        assertTrue(vm.estado.value.guardando)
        vm.cargarRegistro()
        runCurrent()
        assertTrue(vm.estado.value.guardado)
        verify(repo).registrarDiario(registro)

        val borrar = observar(RegistroDiarioViewModel(repo, fecha))
        runCurrent()
        borrar.eliminarRegistro()
        assertTrue(borrar.estado.value.eliminando)
        runCurrent()
        assertTrue(borrar.estado.value.eliminado)
        assertNull(borrar.estado.value.registro)
        verify(repo).eliminarRegistroDiario(registro)
    }

    @Test fun bitacoraPermiteReintentarYConservaRegistroAnteErrorDeBorrado() = runTest {
        val repo = ciclo()
        `when`(repo.obtenerRegistroPorFecha(fecha))
            .thenThrow(IllegalArgumentException("Sin conexión")).thenReturn(registro)
        val vm = observar(RegistroDiarioViewModel(repo, fecha))
        runCurrent()
        assertEquals("Sin conexión", vm.estado.value.error)
        vm.limpiarError()
        assertNull(vm.estado.value.error)
        vm.cargarRegistro()
        runCurrent()
        `when`(repo.eliminarRegistroDiario(registro)).thenThrow(IllegalArgumentException("Sin conexión"))
        vm.eliminarRegistro()
        runCurrent()
        assertEquals(registro, vm.estado.value.registro)
        assertEquals("Sin conexión", vm.estado.value.error)
        `when`(repo.registrarDiario(registro)).thenThrow(IllegalArgumentException("Sin conexión"))
        vm.guardarRegistro("Gotas", "", "", "", "", "Observación", null)
        runCurrent()
        assertFalse(vm.estado.value.guardado)
        assertEquals("Sin conexión", vm.estado.value.error)
    }

    @Test fun calendarioEHistorialMuestranDatosYConfirmanSusMutaciones() = runTest {
        val inicios = listOf(InicioMenstrualEntity(1, fecha), InicioMenstrualEntity(2, "2026-02-01"))
        val repo = ciclo(inicios)
        val calendario = observar(CalendarioViewModel(repo))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { calendario.inicios.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { calendario.registrosDiarios.collect() }
        runCurrent()
        assertEquals(inicios, calendario.inicios.value)
        assertEquals(listOf(registro), calendario.registrosDiarios.value)
        val historial = observar(HistorialViewModel(repo))
        assertEquals(22, historial.calcularDuraciones(inicios + InicioMenstrualEntity(9, "errónea")).single().duracionDias)
        historial.editarInicioMenstrual(fecha, "2026-01-11")
        runCurrent()
        verify(repo).editarInicioMenstrual(fecha, "2026-01-11")
        historial.confirmarMensaje()
        historial.eliminarRegistro(registro)
        runCurrent()
        assertTrue(historial.estado.value.eliminado)
        historial.eliminarInicioMenstrual(fecha)
        runCurrent()
        assertEquals("Inicio menstrual eliminado", historial.estado.value.mensaje)
        `when`(repo.eliminarInicioMenstrual(fecha)).thenThrow(IllegalArgumentException("Sin conexión"))
        historial.eliminarInicioMenstrual(fecha)
        runCurrent()
        assertEquals("Sin conexión", historial.estado.value.error)
        historial.limpiarError()
        assertNull(historial.estado.value.error)
    }

    @Test fun cuentaValidaRegistroIniciaSesionYActualizaPerfil() = runTest {
        val repository = mock(AuthRepository::class.java)
        val session = mock(SesionManager::class.java)
        val ids = MutableStateFlow<Long?>(null)
        `when`(session.usuarioId).thenReturn(ids)
        val vm = observar(CuentaViewModel(repository, session))
        runCurrent()
        vm.enviarFormulario(registro = true)
        assertNotNull(vm.estado.value.errorNombre)
        verifyNoInteractions(repository)
        vm.cambiarNombre("EVA")
        vm.cambiarCorreo("eva@example.com")
        vm.cambiarContrasena("clave-prueba")
        vm.cambiarConfirmacion("distinta")
        vm.enviarFormulario(registro = true)
        assertNotNull(vm.estado.value.errorConfirmacion)
        vm.cambiarConfirmacion("clave-prueba")
        vm.enviarFormulario(registro = true)
        assertTrue(vm.estado.value.procesando)
        runCurrent()
        verify(repository).registrar("EVA", "eva@example.com", "clave-prueba", "clave-prueba")
        verify(repository).iniciarSesion("eva@example.com", "clave-prueba")
        `when`(repository.obtenerPerfil(7)).thenReturn(UsuarioPerfil(7, "EVA", "eva@example.com"))
        ids.value = 7
        runCurrent()
        assertEquals("EVA", vm.estado.value.perfil?.nombre)
        vm.guardarPerfil("", "", null)
        assertNotNull(vm.estado.value.errorFechaNacimiento)
        vm.limpiarErrorFechaNacimiento()
        vm.limpiarErrorNombrePerfil()
        vm.guardarPerfil("Nuevo", "2000-05-01", null)
        runCurrent()
        assertEquals("Nuevo", vm.estado.value.perfil?.nombre)
        verify(repository).actualizarPerfil(7, "Nuevo", "2000-05-01", null)
        vm.guardarNombre("Otro")
        runCurrent()
        assertEquals("Otro", vm.estado.value.perfil?.nombre)
        vm.cerrarSesion()
        runCurrent()
        verify(session).cerrarSesion()
        ids.value = null
        runCurrent()
        assertNull(vm.estado.value.usuarioId)
    }

    @Test fun cuentaMuestraErroresDeRedYPermiteEntrarComoInvitada() = runTest {
        val repository = mock(AuthRepository::class.java)
        val session = mock(SesionManager::class.java)
        val ids = MutableStateFlow<Long?>(null)
        `when`(session.usuarioId).thenReturn(ids)
        val vm = observar(CuentaViewModel(repository, session))
        runCurrent()
        vm.prepararFormulario()
        vm.cambiarCorreo("eva@example.com")
        vm.cambiarContrasena("clave")
        `when`(repository.iniciarSesion("eva@example.com", "clave")).thenThrow(IllegalArgumentException("Sin conexión"))
        vm.enviarFormulario(registro = false)
        runCurrent()
        assertFalse(vm.estado.value.procesando)
        assertEquals("Sin conexión", vm.estado.value.error)
        vm.explorar()
        runCurrent()
        verify(session).entrarComoInvitada()
        ids.value = 0
        runCurrent()
        assertEquals(0L, vm.estado.value.usuarioId)
        `when`(repository.obtenerPerfil(7)).thenThrow(IllegalArgumentException("Tu sesión terminó."))
        ids.value = 7
        runCurrent()
        assertEquals("Tu sesión terminó.", vm.estado.value.error)
    }

    @Test fun formulariosValidanCorreoClaveYConfirmacion() {
        val login = observar(LoginViewModel())
        login.iniciarSesion()
        assertNotNull(login.estado.value.errorCorreo)
        login.cambiarCorreo("correo-inválido")
        assertNotNull(login.estado.value.errorCorreo)
        login.cambiarCorreo("eva@example.com")
        login.cambiarContrasena("clave")
        login.iniciarSesion()
        assertTrue(login.estado.value.mostrarAviso)
        login.cerrarAviso()
        assertFalse(login.estado.value.mostrarAviso)
        val registro = observar(RegistroViewModel())
        registro.crearCuenta()
        assertNotNull(registro.estado.value.errorNombre)
        registro.cambiarNombre("EVA")
        registro.cambiarCorreo("eva@example.com")
        registro.cambiarContrasena("corta")
        assertNotNull(registro.estado.value.errorContrasena)
        registro.cambiarContrasena("clave-segura")
        registro.cambiarConfirmacion("diferente")
        assertNotNull(registro.estado.value.errorConfirmacion)
        registro.cambiarConfirmacion("clave-segura")
        registro.crearCuenta()
        assertTrue(registro.estado.value.mostrarAviso)
        registro.cerrarAviso()
        assertFalse(registro.estado.value.mostrarAviso)
    }

    @Test fun erroresDePerfilConservanLosDatosYPermitenVolverAIntentar() = runTest {
        val repo = mock(AuthRepository::class.java)
        val session = mock(SesionManager::class.java)
        `when`(session.usuarioId).thenReturn(MutableStateFlow<Long?>(7))
        `when`(repo.obtenerPerfil(7)).thenReturn(UsuarioPerfil(7, "EVA", "eva@example.com"))
        val vm = observar(CuentaViewModel(repo, session))
        runCurrent()

        vm.guardarNombre("   ")
        assertEquals("Ingresa tu nombre.", vm.estado.value.error)
        vm.guardarPerfil("EVA", "2026-02-30", null)
        assertNotNull(vm.estado.value.errorFechaNacimiento)
        vm.guardarPerfil("EVA", LocalDate.now().plusDays(1).toString(), null)
        assertEquals("La fecha de nacimiento no puede ser futura.", vm.estado.value.errorFechaNacimiento)
        vm.limpiarErroresPerfil()
        assertNull(vm.estado.value.errorFechaNacimiento)
        `when`(repo.actualizarNombre(7, "Nuevo")).thenThrow(IllegalArgumentException("Sin conexión"))
        vm.guardarNombre("Nuevo")
        runCurrent()
        assertEquals("Sin conexión", vm.estado.value.error)
        assertEquals("EVA", vm.estado.value.perfil?.nombre)
        `when`(repo.actualizarPerfil(7, "Nuevo", "2000-05-01", null))
            .thenThrow(IllegalStateException("Respuesta inesperada"))
        vm.guardarPerfil("Nuevo", "2000-05-01", null)
        runCurrent()
        assertFalse(vm.estado.value.procesando)
        assertEquals("No se pudo actualizar el perfil.", vm.estado.value.error)
        assertEquals("EVA", vm.estado.value.perfil?.nombre)
    }

    @Test fun bitacoraNoConsultaFechasFuturasNiPermiteOperacionesDuplicadas() = runTest {
        val repo = ciclo()
        val futuro = observar(RegistroDiarioViewModel(repo, LocalDate.now().plusDays(1).toString()))
        futuro.eliminarRegistro()
        futuro.guardarRegistro("Gotas", "", "", "", "", "", null)
        runCurrent()
        assertEquals("No puedes registrar una fecha futura.", futuro.estado.value.error)
        assertNull(futuro.estado.value.registro)
        val noValida = observar(RegistroDiarioViewModel(repo, "fecha inválida"))
        runCurrent()
        assertEquals("No se pudo cargar el registro. Intenta nuevamente.", noValida.estado.value.error)
    }

    @Test fun historialInformaErroresAlEditarYEliminar() = runTest {
        val repo = ciclo()
        val vm = observar(HistorialViewModel(repo))
        `when`(repo.editarInicioMenstrual(fecha, "2026-01-11")).thenThrow(IllegalArgumentException("Fecha repetida"))
        vm.editarInicioMenstrual(fecha, "2026-01-11")
        runCurrent()
        assertEquals("Fecha repetida", vm.estado.value.error)
        `when`(repo.eliminarRegistroDiario(registro)).thenThrow(IllegalStateException("Sin conexión"))
        vm.eliminarRegistro(registro)
        runCurrent()
        assertFalse(vm.estado.value.eliminado)
        assertEquals("Sin conexión", vm.estado.value.error)
    }

    @Test fun climaIndependienteMuestraCargaErrorYReintento() = runTest {
        val api = mock(OpenMeteoApi::class.java)
        val campos = "temperature_2m,weather_code"
        `when`(api.consultar(-33.0246, -71.5518, campos, "America/Santiago"))
            .thenThrow(IllegalStateException("Sin conexión"))
            .thenReturn(PronosticoDto(TiempoActualDto(18.5, 63)))
        val vm = observar(ClimaViewModel(ClimaRepository(api)))
        assertEquals(ClimaEstado.Cargando, vm.estado.value)
        vm.consultar()
        runCurrent()
        assertEquals(ClimaEstado.Error, vm.estado.value)
        vm.consultar()
        runCurrent()
        val clima = (vm.estado.value as ClimaEstado.Disponible).clima
        assertEquals(18.5, clima.temperatura, 0.01)
        assertEquals("Lluvia", clima.condicion)
    }
}
