package cl.duoc.probadorapp.data.remote

import cl.duoc.probadorapp.domain.model.EstadoObjeto
import cl.duoc.probadorapp.domain.model.EstadoSolicitud
import cl.duoc.probadorapp.domain.model.Incidencia
import cl.duoc.probadorapp.domain.model.Movimiento
import cl.duoc.probadorapp.domain.model.ObjetoEncontrado
import cl.duoc.probadorapp.domain.model.SolicitudRefuerzo
import cl.duoc.probadorapp.domain.model.TipoIncidencia
import cl.duoc.probadorapp.domain.model.TipoMovimiento
import cl.duoc.probadorapp.domain.model.TipoObjeto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Prueba los endpoints de Retrofit contra un servidor falso que responde como los microservicios. */
class RepositoriosRemotosTest {

    private lateinit var servidor: MockWebServer
    private lateinit var incidencias: RepositorioRemotoIncidencias
    private lateinit var personal: RepositorioRemotoPersonal

    private fun <T> api(tipo: Class<T>): T = Retrofit.Builder()
        .baseUrl(servidor.url("/"))
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(tipo)

    @Before
    fun iniciar() {
        servidor = MockWebServer()
        servidor.start()
        incidencias = RepositorioRemotoIncidencias(api(ApiIncidencias::class.java))
        personal = RepositorioRemotoPersonal(api(ApiPersonal::class.java))
    }

    @After
    fun detener() {
        servidor.shutdown()
    }

    private fun responder(codigo: Int = 200, cuerpo: String = "") =
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo).addHeader("Content-Type", "application/json"))

    private val incidencia = Incidencia("i1", "mujer-1", TipoIncidencia.PROBADOR_SUCIO, "Hay restos de papel en el piso", null, "camila", 1_000L)
    private val objeto = ObjetoEncontrado("o1", "mujer-2", TipoObjeto.CELULAR, "Celular negro", null, null, 3, "camila", 2_000L)
    private val movimiento = Movimiento("m1", "diego", "hombre", "mujer", TipoMovimiento.DIRECTO, 3_000L, "ana")
    private val solicitud = SolicitudRefuerzo("s1", "matias", "hombre", "mujer", EstadoSolicitud.PENDIENTE, 4_000L)

    @Test
    fun listarIncidenciasConvierteElJsonYDescartaLasIncompletas() = runTest {
        responder(cuerpo = """
            [{"id":"i1","probadorId":"mujer-1","tipo":"PROBADOR_SUCIO","descripcion":"Hay restos de papel en el piso",
              "fotoUri":null,"usuarioUid":"camila","fecha":1000,"abierta":false,"cierre":2000},
             {"id":"i2","probadorId":"mujer-2","tipo":"DESCONOCIDO","usuarioUid":"camila","fecha":1000}]
        """.trimIndent())
        val lista = incidencias.listarIncidencias().getOrThrow()
        assertEquals(1, lista.size)
        assertEquals(false, lista.single().abierta)
        assertEquals(2_000L, lista.single().cierre)
        assertEquals("/api/incidencias", servidor.takeRequest().path)
    }

    @Test
    fun crearActualizarYEliminarIncidencia() = runTest {
        responder(201, """{"id":"i1"}""")
        assertTrue(incidencias.crearIncidencia(incidencia).isSuccess)
        val post = servidor.takeRequest()
        assertEquals("POST", post.method)
        assertTrue(post.body.readUtf8().contains("\"tipo\":\"PROBADOR_SUCIO\""))

        responder(200, """{"id":"i1"}""")
        assertTrue(incidencias.actualizarIncidencia(incidencia.copy(abierta = false)).isSuccess)
        val put = servidor.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/api/incidencias/i1", put.path)

        responder(204)
        assertTrue(incidencias.eliminarIncidencia("i1").isSuccess)
        assertEquals("DELETE", servidor.takeRequest().method)

        // Si ya no existe en el servidor, también queda eliminada
        responder(404)
        assertTrue(incidencias.eliminarIncidencia("i1").isSuccess)
    }

    @Test
    fun unErrorDelServidorSeDevuelveComoFallo() = runTest {
        responder(500)
        val r = incidencias.eliminarIncidencia("i1")
        assertTrue(r.exceptionOrNull() is HttpException)
        responder(400, """{"error":"Datos no válidos"}""")
        assertTrue(incidencias.crearIncidencia(incidencia).isFailure)
    }

    @Test
    fun crudDeObjetos() = runTest {
        responder(cuerpo = """[{"id":"o1","probadorId":"mujer-2","tipo":"CELULAR","descripcion":"Celular negro",
            "numero":3,"registradoPor":"camila","fecha":2000,"estado":"ENTREGADO","cierre":2500,"cerradoPor":"valentina"}]""")
        val lista = incidencias.listarObjetos().getOrThrow()
        assertEquals(EstadoObjeto.ENTREGADO, lista.single().estado)
        assertEquals("/api/objetos", servidor.takeRequest().path)

        responder(201, "{}")
        assertTrue(incidencias.crearObjeto(objeto).isSuccess)
        assertEquals("POST", servidor.takeRequest().method)
        responder(200, "{}")
        assertTrue(incidencias.actualizarObjeto(objeto).isSuccess)
        assertEquals("/api/objetos/o1", servidor.takeRequest().path)
        responder(204)
        assertTrue(incidencias.eliminarObjeto("o1").isSuccess)
        assertEquals("DELETE", servidor.takeRequest().method)
    }

    @Test
    fun movimientosYSolicitudesDelPersonal() = runTest {
        responder(cuerpo = """[{"id":"m1","usuarioUid":"diego","origenId":"hombre","destinoId":"mujer","tipo":"DIRECTO","hora":3000,"autorUid":"ana"}]""")
        assertEquals(movimiento, personal.listarMovimientos().getOrThrow().single())
        assertEquals("/api/movimientos", servidor.takeRequest().path)

        responder(201, "{}")
        assertTrue(personal.crearMovimiento(movimiento).isSuccess)
        assertEquals("POST", servidor.takeRequest().method)
        responder(200, "{}")
        assertTrue(personal.actualizarMovimiento(movimiento).isSuccess)
        assertEquals("/api/movimientos/m1", servidor.takeRequest().path)

        responder(cuerpo = """[{"id":"s1","solicitanteUid":"matias","departamentoOrigen":"hombre","departamentoPedido":"mujer","estado":"PENDIENTE","creada":4000}]""")
        assertEquals(solicitud, personal.listarSolicitudes().getOrThrow().single())
        servidor.takeRequest()
        responder(201, "{}")
        assertTrue(personal.crearSolicitud(solicitud).isSuccess)
        assertEquals("/api/solicitudes", servidor.takeRequest().path)
        responder(200, "{}")
        assertTrue(personal.actualizarSolicitud(solicitud.copy(estado = EstadoSolicitud.ACEPTADA)).isSuccess)
        val put = servidor.takeRequest()
        assertEquals("PUT", put.method)
        assertTrue(put.body.readUtf8().contains("ACEPTADA"))
    }

    @Test
    fun sinServidorElResultadoEsUnFallo() = runTest {
        // Puerto 1: nadie escucha, la conexión se rechaza de inmediato
        val apagado = RepositorioRemotoPersonal(
            Retrofit.Builder().baseUrl("http://127.0.0.1:1/").addConverterFactory(GsonConverterFactory.create()).build()
                .create(ApiPersonal::class.java),
        )
        assertTrue(apagado.listarMovimientos().isFailure)
        assertEquals("No se pudo conectar con el servidor", SincronizacionRemota.mensaje(apagado.listarSolicitudes().exceptionOrNull()))
    }

    @Test
    fun laApiDeFeriadosSeConsultaPorAnioYPais() = runTest {
        responder(cuerpo = """[{"date":"2026-12-25","localName":"Navidad","name":"Christmas Day","countryCode":"CL","global":true,"types":["Public"]}]""")
        val feriados = RepositorioFeriados(api(ApiFeriados::class.java))
        val lista = feriados.delAnio(2026).getOrThrow()
        assertEquals("Navidad", lista.single().nombre)
        assertEquals("/api/v3/PublicHolidays/2026/CL", servidor.takeRequest().path)
    }
}
