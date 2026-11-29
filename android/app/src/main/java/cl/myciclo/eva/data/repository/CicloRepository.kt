package cl.myciclo.eva.data.repository

import android.content.Context
import android.util.Log
import cl.myciclo.eva.data.local.dao.InicioMenstrualDao
import cl.myciclo.eva.data.local.dao.RegistroDiarioDao
import cl.myciclo.eva.data.local.entities.InicioMenstrualEntity
import cl.myciclo.eva.data.local.entities.RegistroDiarioEntity
import cl.myciclo.eva.data.remote.BitacoraDatos
import cl.myciclo.eva.data.remote.BitacoraDto
import cl.myciclo.eva.data.remote.EvaGateway
import cl.myciclo.eva.data.remote.InicioRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

// REPOSITORIO:
// Recibo solicitudes de los ViewModel y coordino
// las operaciones de datos y los archivos relacionados.
class CicloRepository internal constructor(
    private val inicioDao: InicioMenstrualDao,
    private val registroDiarioDao: RegistroDiarioDao,
    context: Context,
    private val gateway: EvaGateway,
    private val usuarioId: Long
) {
    // Esta es la ubicación privada de las fotografías de muestras.
    private val carpetaFotografias = File(
        context.applicationContext.filesDir,
        "muestras_eva"
    )

    // Da un turno a la vez a las operaciones que usan este bloqueo
    // dentro de esta misma instancia del repositorio.
    private val cambiosDiarios = Mutex()
    private val iniciosRemotos = MutableStateFlow<List<InicioMenstrualEntity>>(emptyList())
    private val bitacorasRemotas = MutableStateFlow<List<BitacoraDto>>(emptyList())
    private val esInvitada get() = usuarioId == 0L

    // Estas listas pueden informar cambios a quienes las observan.
    val todosLosInicios: Flow<List<InicioMenstrualEntity>> =
        if (esInvitada) inicioDao.obtenerTodosInicios() else iniciosRemotos

    val todosLosRegistrosDiarios: Flow<List<RegistroDiarioEntity>> =
        if (esInvitada) registroDiarioDao.obtenerTodosLosRegistros()
        else combine(bitacorasRemotas, registroDiarioDao.obtenerTodosLosRegistros()) { remotas, locales ->
            val fotos = locales.associate { it.fechaIso to it.fotoPath }
            remotas.map { it.toRegistro(fotos[it.fecha]) }
        }

    suspend fun cargarSeguimiento() {
        if (esInvitada) return
        cambiosDiarios.withLock {
            val inicios = gateway.protegida(usuarioId) { inicios(it) }
            val bitacoras = gateway.protegida(usuarioId) { bitacoras(it) }
            iniciosRemotos.value = inicios.map { InicioMenstrualEntity(it.id, it.fecha) }
                .sortedByDescending { it.fechaIso }
            bitacorasRemotas.value = bitacoras.sortedByDescending { it.fecha }
        }
    }

    suspend fun registrarInicioMenstrual(fechaIso: String) {
        if (!esInvitada) {
            cambiosDiarios.withLock {
                val creado = gateway.protegida(usuarioId) { crearInicio(it, InicioRequest(fechaIso)) }
                guardarInicioRemoto(InicioMenstrualEntity(creado.id, creado.fecha))
            }
            return
        }
        // El DAO comprueba si esta fecha ya estaba registrada.
        val insertado = inicioDao.insertarSiNoExiste(
            InicioMenstrualEntity(fechaIso = fechaIso)
        )

        // Si no se insertó porque ya existía, informo el motivo.
        require(insertado) {
            "Ya registraste un inicio menstrual para esta fecha."
        }
    }

    suspend fun obtenerUltimoInicio(): InicioMenstrualEntity? {
        // Pido al DAO el inicio más reciente.
        return if (esInvitada) inicioDao.obtenerUltimoInicio() else iniciosRemotos.value.firstOrNull()
    }

    suspend fun eliminarInicioMenstrual(fechaIso: String) {
        if (!esInvitada) {
            cambiosDiarios.withLock {
                val inicio = buscarInicioRemoto(fechaIso)
                gateway.protegida(usuarioId) { eliminarInicio(it, inicio.id) }
                iniciosRemotos.value = iniciosRemotos.value.filterNot { it.id == inicio.id }
            }
            return
        }
        // Eliminar un inicio es una operación distinta
        // de eliminar una bitácora diaria.
        inicioDao.eliminarPorFecha(fechaIso)
    }

    suspend fun editarInicioMenstrual(fechaAnterior: String, fechaNueva: String) {
        cambiosDiarios.withLock {
            if (esInvitada) {
                inicioDao.cambiarFecha(fechaAnterior, fechaNueva)
            } else {
                val inicio = buscarInicioRemoto(fechaAnterior)
                val actualizado = gateway.protegida(usuarioId) {
                    actualizarInicio(it, inicio.id, InicioRequest(fechaNueva))
                }
                guardarInicioRemoto(InicioMenstrualEntity(actualizado.id, actualizado.fecha))
            }
        }
    }

    private fun buscarInicioRemoto(fecha: String): InicioMenstrualEntity =
        requireNotNull(iniciosRemotos.value.firstOrNull { it.fechaIso == fecha }) {
            "No se encontró el inicio menstrual."
        }

    private fun guardarInicioRemoto(inicio: InicioMenstrualEntity) {
        iniciosRemotos.value = (iniciosRemotos.value.filterNot { it.id == inicio.id } + inicio)
            .sortedByDescending { it.fechaIso }
    }

    suspend fun obtenerRegistroPorFecha(
        fechaIso: String
    ): RegistroDiarioEntity? {
        // Consulto al DAO y devuelvo el registro encontrado.
        // Puede ser null si no hay registro de esa fecha.
        val local = registroDiarioDao.obtenerRegistroPorFecha(fechaIso)
        if (esInvitada) return local
        return bitacorasRemotas.value.firstOrNull { it.fecha == fechaIso }?.toRegistro(local?.fotoPath)
    }

    suspend fun registrarDiario(registro: RegistroDiarioEntity) {
        cambiosDiarios.withLock {
            // Busco la versión anterior para conocer su fotografía.
            val anterior = registroDiarioDao.obtenerRegistroPorFecha(
                registro.fechaIso
            )

            if (!esInvitada) {
                val existente = bitacorasRemotas.value.firstOrNull { it.fecha == registro.fechaIso }
                val datos = BitacoraDatos(registro.fechaIso, registro.patron, registro.sintomas,
                    registro.estadoAnimo, registro.flujoMenstrual, registro.flujoVaginal, registro.notas)
                val guardado = gateway.protegida(usuarioId) {
                    if (existente == null) crearBitacora(it, datos)
                    else actualizarBitacora(it, existente.id, datos)
                }
                bitacorasRemotas.value = (bitacorasRemotas.value.filterNot { it.id == guardado.id } + guardado)
                    .sortedByDescending { it.fecha }
                actualizarFotoLocal(anterior, registro)
                return@withLock
            }

            // Primero guardo el registro.
            // Si esto falla, todavía no intenté borrar la foto anterior.
            registroDiarioDao.insertarRegistro(registro)

            // Si cambió la foto o se quitó,
            // reviso si la anterior puede limpiarse.
            if (anterior?.fotoPath != registro.fotoPath) {
                limpiarFotografiaSinUso(anterior?.fotoPath)
            }
        }
    }

    suspend fun eliminarRegistroDiario(
        registro: RegistroDiarioEntity
    ) {
        cambiosDiarios.withLock {
            if (!esInvitada) {
                val remoto = requireNotNull(bitacorasRemotas.value.firstOrNull { it.fecha == registro.fechaIso }) {
                    "No se encontró la bitácora."
                }
                gateway.protegida(usuarioId) { eliminarBitacora(it, remoto.id) }
                bitacorasRemotas.value = bitacorasRemotas.value.filterNot { it.id == remoto.id }
                actualizarFotoLocal(registroDiarioDao.obtenerRegistroPorFecha(registro.fechaIso), null)
                return@withLock
            }
            // Consulto la versión que está realmente guardada.
            // Así obtengo su fotografía actual.
            // Si ya no existe, salgo de este bloque.
            val guardado = registroDiarioDao.obtenerRegistroPorFecha(
                registro.fechaIso
            ) ?: return@withLock

            // Primero elimino el registro de la base.
            // Si falla, no continúo con la limpieza de su foto.
            registroDiarioDao.eliminarRegistro(guardado)

            // Después intento limpiar el archivo asociado.
            limpiarFotografiaSinUso(guardado.fotoPath)
        }
    }

    private suspend fun actualizarFotoLocal(anterior: RegistroDiarioEntity?, nuevo: RegistroDiarioEntity?) {
        try {
            if (nuevo?.fotoPath != null) registroDiarioDao.insertarRegistro(
                RegistroDiarioEntity(fechaIso = nuevo.fechaIso, fotoPath = nuevo.fotoPath)
            )
            else if (anterior != null) registroDiarioDao.eliminarRegistro(anterior)
            if (anterior?.fotoPath != nuevo?.fotoPath) limpiarFotografiaSinUso(anterior?.fotoPath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CicloRepository", "No se pudo actualizar la fotografía local.", e)
        }
    }

    private fun BitacoraDto.toRegistro(foto: String?) = RegistroDiarioEntity(
        fechaIso = fecha,
        patron = patron.orEmpty(),
        sintomas = sintomas.orEmpty(),
        estadoAnimo = estadoAnimo.orEmpty(),
        flujoMenstrual = flujoMenstrual.orEmpty(),
        flujoVaginal = flujoVaginal.orEmpty(),
        notas = notas.orEmpty(),
        fotoPath = foto
    )

    private suspend fun limpiarFotografiaSinUso(ruta: String?) {
        // Sin una ruta con contenido, no hay nada que revisar.
        if (ruta.isNullOrBlank()) return

        // Realizo la limpieza de archivos en el contexto adecuado.
        // Protejo este bloque de la cancelación normal de la tarea.
        // Esto no lo protege de que se termine el proceso de la app.
        withContext(NonCancellable + Dispatchers.IO) {
            try {
                // Solo continúo si corresponde a un archivo permitido.
                val archivo = fotografiaPrivada(ruta)
                    ?: return@withContext

                // Consulto las fotos todavía asociadas
                // a registros de esta base de datos.
                val rutasGuardadas =
                    registroDiarioDao.obtenerRutasFotografias()

                // Compruebo si alguna referencia apunta al mismo archivo.
                val sigueEnUso = rutasGuardadas.any { otraRuta ->
                    fotografiaPrivada(otraRuta) == archivo
                }

                // Si todavía está referenciado, lo conservo.
                if (sigueEnUso) return@withContext

                // Intento borrarlo.
                // Si el sistema no pudo, dejo un aviso para revisarlo.
                if (archivo.exists() && !archivo.delete()) {
                    Log.w(
                        "CicloRepository",
                        "No se pudo eliminar una fotografía sin uso."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // El cambio en la base ya terminó.
                // Un problema al limpiar la foto se registra,
                // sin presentarlo como un fallo de ese guardado.
                Log.w(
                    "CicloRepository",
                    "No se pudo completar la limpieza de fotografías.",
                    e
                )
            }
        }
    }

    private fun fotografiaPrivada(ruta: String): File? {
        // No acepto rutas vacías.
        if (ruta.isBlank()) return null

        val archivo = File(ruta)

        // Solo proceso rutas completas de archivos.
        // Referencias como content:// no se procesan aquí.
        if (!archivo.isAbsolute) return null

        // Obtengo las rutas resueltas para comparar sus ubicaciones.
        val carpetaReal = carpetaFotografias.canonicalFile
        val archivoReal = archivo.canonicalFile

        // Solo permito archivos directamente dentro de muestras_eva.
        if (archivoReal.parentFile != carpetaReal) return null

        // También compruebo que sea un archivo existente.
        if (!archivoReal.isFile) return null

        return archivoReal
    }
}
