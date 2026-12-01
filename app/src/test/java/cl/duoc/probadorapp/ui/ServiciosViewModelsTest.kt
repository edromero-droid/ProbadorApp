package cl.duoc.probadorapp.ui

import cl.duoc.probadorapp.ReglaDespachadorPrincipal
import cl.duoc.probadorapp.RelojFalso
import cl.duoc.probadorapp.data.remote.EstadoServicio
import cl.duoc.probadorapp.data.remote.EstadoSincronizacion
import cl.duoc.probadorapp.data.remote.RepositorioRemotoIncidencias
import cl.duoc.probadorapp.data.remote.RepositorioRemotoPersonal
import cl.duoc.probadorapp.data.remote.ServidorFalso
import cl.duoc.probadorapp.data.remote.SincronizacionRemota
import cl.duoc.probadorapp.data.repository.DatosIniciales
import cl.duoc.probadorapp.data.repository.RepositorioTiendaLocal
import cl.duoc.probadorapp.domain.model.Feriado
import cl.duoc.probadorapp.domain.model.TipoIncidencia
import cl.duoc.probadorapp.engine.MotorReglas
import cl.duoc.probadorapp.observar
import cl.duoc.probadorapp.ui.viewmodel.FeriadosViewModel
import cl.duoc.probadorapp.ui.viewmodel.SincronizacionViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ServiciosViewModelsTest {

    @get:Rule
    val regla = ReglaDespachadorPrincipal()

    private val reloj = RelojFalso()
    private val repo = RepositorioTiendaLocal(DatosIniciales.estado(reloj.ahora()))
    private val motor = MotorReglas(repo, reloj, sinSenalMs = 24 * 3_600_000L)
    private val srv = ServidorFalso()
    private val sync = SincronizacionRemota(repo, RepositorioRemotoIncidencias(srv), RepositorioRemotoPersonal(srv), reloj)

    @Test
    fun laPantallaServidorMuestraElEstadoDeCadaMicroservicio() = runTest {
        val vm = SincronizacionViewModel(sync, "http://10.0.2.2:8081/", "http://10.0.2.2:8082/")
        observar(vm.estado)
        assertEquals(listOf("ms-incidencias", "ms-personal"), vm.estado.value.servicios.map { it.nombre })
        assertTrue(vm.estado.value.servicios.all { it.estado == EstadoServicio.SIN_PROBAR })
        assertEquals("Todavía no", vm.estado.value.ultima)

        motor.reportarIncidencia("mujer-1", TipoIncidencia.OTRO, "Incidencia para el servidor", null, "camila")
        vm.sincronizarAhora()
        val ui = vm.estado.value
        assertTrue(ui.servicios.all { it.estado == EstadoServicio.EN_LINEA })
        assertTrue(ui.ultima.startsWith("Hoy a las"))
        assertEquals(1, ui.enviados)
        assertEquals(0, ui.pendientes)
        assertNull(ui.error)
        assertEquals("1", ui.registros.toMap()["Incidencias"])
        assertTrue(ui.servicios.first().endpoints.isNotEmpty())
    }

    @Test
    fun sinConexionMuestraElError() = runTest {
        srv.apagado = true
        val vm = SincronizacionViewModel(sync, "a", "b")
        observar(vm.estado)
        vm.sincronizarAhora()
        assertEquals("No se pudo conectar con el servidor", vm.estado.value.error)
        assertTrue(vm.estado.value.servicios.all { it.estado == EstadoServicio.SIN_CONEXION })
        assertEquals("-", vm.estado.value.registros.toMap()["Solicitudes"])
        // Sin servicios caídos, el error no se muestra
        assertNull(vm.construir(EstadoSincronizacion(error = "viejo")).error)
    }

    @Test
    fun calculoDeLaPantallaDeFeriados() {
        val hoy = "2026-12-20"
        val ui = FeriadosViewModel.construir(Result.success(listOf(Feriado("2026-12-25", "Navidad", "Christmas Day", true))), hoy)
        assertEquals("Viernes 25 de diciembre", ui.proximo?.fechaTexto)
        assertEquals("En 5 días", ui.proximo?.cuando)
        assertNotNull(ui.recomendacion)

        val vacio = FeriadosViewModel.construir(Result.success(emptyList()), hoy)
        assertNull(vacio.proximo)
        assertNull(vacio.recomendacion)
        assertFalse(vacio.cargando)

        val manana = FeriadosViewModel.aUi(Feriado("2026-12-08", "Inmaculada Concepción", "x", true), "2026-12-07")
        assertEquals("Mañana", manana.cuando)
        assertEquals("Mañana es Inmaculada Concepción. Revise el mínimo de personal y las solicitudes de refuerzo.",
            FeriadosViewModel.recomendacion(manana))
    }
}
