package cl.duoc.probadorapp.data.remote

import cl.duoc.probadorapp.RelojFalso
import cl.duoc.probadorapp.data.repository.DatosIniciales
import cl.duoc.probadorapp.data.repository.RepositorioTiendaLocal
import cl.duoc.probadorapp.domain.model.EstadoGuardado
import cl.duoc.probadorapp.domain.model.EstadoSolicitud
import cl.duoc.probadorapp.domain.model.Incidencia
import cl.duoc.probadorapp.domain.model.Movimiento
import cl.duoc.probadorapp.domain.model.ObjetoEncontrado
import cl.duoc.probadorapp.domain.model.SolicitudRefuerzo
import cl.duoc.probadorapp.domain.model.TipoIncidencia
import cl.duoc.probadorapp.domain.model.TipoMovimiento
import cl.duoc.probadorapp.domain.model.TipoObjeto
import cl.duoc.probadorapp.engine.MotorReglas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Servidor falso en memoria que implementa las interfaces de Retrofit de los dos
 * microservicios. Así se prueban juntos los repositorios remotos y la sincronización.
 */
class ServidorFalso : ApiIncidencias, ApiPersonal {
    val incidencias = mutableMapOf<String, IncidenciaDto>()
    val objetos = mutableMapOf<String, ObjetoDto>()
    val movimientos = mutableMapOf<String, MovimientoDto>()
    val solicitudes = mutableMapOf<String, SolicitudDto>()
    var apagado = false
    var errorAlCrear: Int? = null
    val llamadas = mutableListOf<String>()

    private fun <T> responder(llamada: String, bloque: () -> T): T {
        if (apagado) throw IOException("sin red")
        llamadas += llamada
        return bloque()
    }

    private fun revisarCreacion() {
        errorAlCrear?.let { throw HttpException(Response.error<Any>(it, "".toResponseBody(null))) }
    }

    private fun borrar(mapa: MutableMap<String, *>, id: String): Response<Unit> =
        if (mapa.remove(id) != null) Response.success(Unit) else Response.error(404, "".toResponseBody(null))

    override suspend fun listarIncidencias() = responder("GET incidencias") { incidencias.values.toList() }
    override suspend fun crearIncidencia(incidencia: IncidenciaDto) =
        responder("POST incidencia") { revisarCreacion(); incidencias[incidencia.id!!] = incidencia; incidencia }
    override suspend fun guardarIncidencia(id: String, incidencia: IncidenciaDto) =
        responder("PUT incidencia") { incidencias[id] = incidencia; incidencia }
    override suspend fun eliminarIncidencia(id: String) = responder("DELETE incidencia") { borrar(incidencias, id) }

    override suspend fun listarObjetos() = responder("GET objetos") { objetos.values.toList() }
    override suspend fun crearObjeto(objeto: ObjetoDto) = responder("POST objeto") { objetos[objeto.id!!] = objeto; objeto }
    override suspend fun guardarObjeto(id: String, objeto: ObjetoDto) = responder("PUT objeto") { objetos[id] = objeto; objeto }
    override suspend fun eliminarObjeto(id: String) = responder("DELETE objeto") { borrar(objetos, id) }

    override suspend fun listarMovimientos() = responder("GET movimientos") { movimientos.values.toList() }
    override suspend fun crearMovimiento(movimiento: MovimientoDto) =
        responder("POST movimiento") { revisarCreacion(); movimientos[movimiento.id!!] = movimiento; movimiento }
    override suspend fun guardarMovimiento(id: String, movimiento: MovimientoDto) =
        responder("PUT movimiento") { movimientos[id] = movimiento; movimiento }

    override suspend fun listarSolicitudes() = responder("GET solicitudes") { solicitudes.values.toList() }
    override suspend fun crearSolicitud(solicitud: SolicitudDto) =
        responder("POST solicitud") { solicitudes[solicitud.id!!] = solicitud; solicitud }
    override suspend fun guardarSolicitud(id: String, solicitud: SolicitudDto) =
        responder("PUT solicitud") { solicitudes[id] = solicitud; solicitud }

    fun cuenta(llamada: String) = llamadas.count { it == llamada }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SincronizacionRemotaTest {

    private val reloj = RelojFalso()
    private val repo = RepositorioTiendaLocal(DatosIniciales.estado(reloj.ahora()))
    private val motor = MotorReglas(repo, reloj, sinSenalMs = 24 * 3_600_000L)
    private val srv = ServidorFalso()

    private val sync = SincronizacionRemota(
        repo,
        RepositorioRemotoIncidencias(srv),
        RepositorioRemotoPersonal(srv),
        reloj,
        alCerrarIncidencia = { motor.cerrarIncidencia(it) },
        alEliminarIncidencia = { motor.eliminarIncidencia(it) },
        intervaloMs = 1_000L,
    )

    private suspend fun reportar(probador: String = "mujer-1") =
        motor.reportarIncidencia(probador, TipoIncidencia.PROBADOR_SUCIO, "Hay restos de papel en el piso", null, "camila")

    @Test
    fun enviaConPostLoQueElServidorNoTiene() = runTest {
        val inc = reportar()
        repo.transaccion { e ->
            val o = ObjetoEncontrado("o1", "mujer-2", TipoObjeto.LLAVES, "Llavero", null, null, null, "camila", 1L)
            val m = Movimiento("m1", "diego", "hombre", "mujer", TipoMovimiento.DIRECTO, 1L, "ana")
            val s = SolicitudRefuerzo("s1", "matias", "hombre", "mujer", EstadoSolicitud.PENDIENTE, 1L)
            e.copy(objetos = e.objetos + (o.id to o), movimientos = e.movimientos + (m.id to m), solicitudes = e.solicitudes + (s.id to s)) to Unit
        }
        sync.sincronizar()
        assertEquals(inc, srv.incidencias.getValue(inc.id).aModelo())
        assertEquals(setOf("o1"), srv.objetos.keys)
        assertEquals(setOf("m1"), srv.movimientos.keys)
        assertEquals(setOf("s1"), srv.solicitudes.keys)
        val e = sync.estado.value
        assertEquals(EstadoServicio.EN_LINEA, e.incidencias)
        assertEquals(EstadoServicio.EN_LINEA, e.personal)
        assertEquals(4, e.enviados)
        assertEquals(0, e.pendientes)
        assertEquals(reloj.ahora(), e.ultima)
        assertFalse(e.sincronizando)
        assertEquals(1, srv.cuenta("POST incidencia"))

        // Una segunda vuelta sin cambios no vuelve a enviar nada
        sync.sincronizar()
        assertEquals(1, srv.cuenta("POST incidencia"))
        assertEquals(0, srv.cuenta("PUT incidencia"))
    }

    @Test
    fun usaPutParaLoQueCambioYDeleteParaLoQueSeBorro() = runTest {
        val inc = reportar()
        val o = ObjetoEncontrado("o1", "mujer-2", TipoObjeto.LLAVES, "Llavero", null, null, null, "camila", 1L)
        repo.transaccion { e -> e.copy(objetos = e.objetos + (o.id to o)) to Unit }
        sync.sincronizar()

        motor.cerrarIncidencia(inc.id)
        sync.enviarPendientes()
        assertEquals(false, srv.incidencias.getValue(inc.id).abierta)
        assertEquals(1, srv.cuenta("PUT incidencia"))

        motor.eliminarIncidencia(inc.id)
        repo.transaccion { e -> e.copy(objetos = e.objetos - o.id) to Unit }
        sync.enviarPendientes()
        assertTrue(srv.incidencias.isEmpty())
        assertTrue(srv.objetos.isEmpty())
        assertEquals(1, srv.cuenta("DELETE incidencia"))
        assertEquals(1, srv.cuenta("DELETE objeto"))
    }

    @Test
    fun recibeLoNuevoDelServidorYDejaElProbadorEnRevision() = runTest {
        val remota = Incidencia("r1", "hombre-2", TipoIncidencia.PROBADOR_DANADO, "Espejo trizado en la esquina", null, "matias", 5L)
        srv.incidencias[remota.id] = remota.aDto()
        val m = Movimiento("m9", "tomas", "nino", "hombre", TipoMovimiento.DIRECTO, 5L, "ana")
        srv.movimientos[m.id] = m.aDto()
        srv.objetos["o9"] = ObjetoEncontrado("o9", "nino-1", TipoObjeto.CELULAR, "Celular", null, null, null, "ana", 5L).aDto()
        sync.sincronizar()
        assertEquals(remota, repo.estado.value.incidencias["r1"])
        assertEquals(EstadoGuardado.EN_REVISION, repo.estado.value.probadores.getValue("hombre-2").estado)
        assertEquals(m, repo.estado.value.movimientos["m9"])
        assertNotNull(repo.estado.value.objetos["o9"])
        assertEquals(3, sync.estado.value.recibidos)
        assertEquals(1, sync.estado.value.enServidor["Incidencias"])
        assertEquals(1, sync.estado.value.enServidor["Movimientos"])
        // No se vuelve a enviar lo que vino del servidor
        assertEquals(0, srv.cuenta("POST incidencia"))
        assertEquals(0, srv.cuenta("POST movimiento"))
    }

    @Test
    fun aplicaUnCierreYUnaEliminacionHechosEnElServidor() = runTest {
        val a = reportar("mujer-1")
        val b = reportar("mujer-2")
        sync.sincronizar()

        // Desde Postman: se cierra una y se elimina la otra
        srv.incidencias[a.id] = a.copy(abierta = false, cierre = 99L).aDto()
        srv.incidencias.remove(b.id)
        sync.sincronizar()

        val local = repo.estado.value
        assertFalse(local.incidencias.getValue(a.id).abierta)
        assertEquals(99L, local.incidencias.getValue(a.id).cierre)
        assertNull(local.incidencias[b.id])
        assertEquals(EstadoGuardado.LIBRE, local.probadores.getValue("mujer-1").estado)
        assertEquals(EstadoGuardado.LIBRE, local.probadores.getValue("mujer-2").estado)
        assertEquals(0, sync.estado.value.pendientes)
        assertEquals(0, srv.cuenta("PUT incidencia"))
    }

    @Test
    fun siLaAppCambioUnRegistroGanaLaApp() = runTest {
        val inc = reportar()
        sync.sincronizar()
        // El servidor no lo cambió, la app sí: se envía con PUT y no se pisa
        motor.cerrarIncidencia(inc.id)
        sync.sincronizar()
        assertEquals(false, srv.incidencias.getValue(inc.id).abierta)
        assertFalse(repo.estado.value.incidencias.getValue(inc.id).abierta)
    }

    @Test
    fun unCambioDelServidorEnUnaSolicitudSeAplica() = runTest {
        val s = SolicitudRefuerzo("s1", "matias", "hombre", "mujer", EstadoSolicitud.PENDIENTE, 1L)
        repo.transaccion { e -> e.copy(solicitudes = e.solicitudes + (s.id to s)) to Unit }
        sync.sincronizar()
        srv.solicitudes[s.id] = s.copy(estado = EstadoSolicitud.RECHAZADA, motivo = "Sin personal").aDto()
        sync.sincronizar()
        assertEquals(EstadoSolicitud.RECHAZADA, repo.estado.value.solicitudes.getValue("s1").estado)
    }

    @Test
    fun sinConexionGuardaLosPendientesYLosEnviaAlVolver() = runTest {
        srv.apagado = true
        val inc = reportar()
        sync.sincronizar()
        val e = sync.estado.value
        assertEquals(EstadoServicio.SIN_CONEXION, e.incidencias)
        assertEquals(EstadoServicio.SIN_CONEXION, e.personal)
        assertEquals("No se pudo conectar con el servidor", e.error)
        assertEquals(1, e.pendientes)
        sync.enviarPendientes()
        assertTrue(srv.incidencias.isEmpty())

        srv.apagado = false
        sync.sincronizar()
        assertEquals(inc, srv.incidencias.getValue(inc.id).aModelo())
        assertEquals(0, sync.estado.value.pendientes)
        assertNull(sync.estado.value.error)
    }

    @Test
    fun siElServidorFallaAlEnviarQuedaSinConexion() = runTest {
        sync.sincronizar()
        srv.errorAlCrear = 500
        reportar()
        repo.transaccion { e ->
            val m = Movimiento("m1", "diego", "hombre", "mujer", TipoMovimiento.DIRECTO, 1L, "ana")
            e.copy(movimientos = e.movimientos + (m.id to m)) to Unit
        }
        sync.enviarPendientes()
        assertEquals(EstadoServicio.SIN_CONEXION, sync.estado.value.incidencias)
        assertEquals(EstadoServicio.SIN_CONEXION, sync.estado.value.personal)
        assertEquals("El servidor respondió con el código 500", sync.estado.value.error)
        assertEquals(2, sync.estado.value.pendientes)
    }

    @Test
    fun iniciarSincronizaYEnviaCadaCambio() = runTest {
        val alcance = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
        val trabajo = sync.iniciar(alcance)
        assertEquals(EstadoServicio.EN_LINEA, sync.estado.value.incidencias)
        val inc = reportar()
        assertNotNull(srv.incidencias[inc.id])

        // El servidor recibe una incidencia nueva y la app la trae en la siguiente vuelta
        srv.incidencias["r2"] = Incidencia("r2", "nino-1", TipoIncidencia.OTRO, "Recibida en la siguiente vuelta", null, "ana", 7L).aDto()
        advanceTimeBy(1_500L)
        assertNotNull(repo.estado.value.incidencias["r2"])
        trabajo.cancel()
    }

    @Test
    fun compararConServidorDistingueNuevosCambiadosYBorrados() {
        val c = SincronizacionRemota.compararConServidor(
            locales = mapOf("a" to 1, "b" to 2, "c" to 3),
            conocidos = mapOf("a" to 1, "b" to 2, "c" to 3),
            servidor = mapOf("a" to 10, "b" to 2, "d" to 4),
            borrarLocales = true,
        )
        assertEquals(listOf(4), c.nuevos)
        assertEquals(listOf(10), c.cambiados)
        assertEquals(listOf("c"), c.borrados)
        assertEquals(3, c.total)
        assertTrue(c.hayCambios)

        val sinBorrar = SincronizacionRemota.compararConServidor(mapOf("c" to 3), mapOf("c" to 3), emptyMap(), borrarLocales = false)
        assertFalse(sinBorrar.hayCambios)
    }

    @Test
    fun diferenciasYMensajes() {
        assertEquals(2, SincronizacionRemota.diferencias(mapOf("a" to 1, "b" to 2), mapOf("a" to 1, "c" to 3), contarBorrados = true))
        assertEquals(1, SincronizacionRemota.diferencias(mapOf("a" to 1, "b" to 2), mapOf("a" to 1, "c" to 3), contarBorrados = false))
        assertEquals("Error desconocido", SincronizacionRemota.mensaje(null))
        assertEquals("falló", SincronizacionRemota.mensaje(IllegalStateException("falló")))
    }
}
