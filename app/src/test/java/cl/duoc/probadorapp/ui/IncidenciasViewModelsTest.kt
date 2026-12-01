package cl.duoc.probadorapp.ui

import cl.duoc.probadorapp.Escenario
import cl.duoc.probadorapp.ReglaDespachadorPrincipal
import cl.duoc.probadorapp.domain.model.EstadoGuardado
import cl.duoc.probadorapp.domain.model.TipoIncidencia
import cl.duoc.probadorapp.observar
import cl.duoc.probadorapp.ui.viewmodel.IncidenciasViewModel
import cl.duoc.probadorapp.ui.viewmodel.ReportarIncidenciaViewModel
import cl.duoc.probadorapp.ui.viewmodel.ResumenIncidenciaViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class IncidenciasViewModelsTest {

    @get:Rule
    val regla = ReglaDespachadorPrincipal()

    private val esc = Escenario()

    @Test
    fun elFormularioSeHabilitaSoloConDatosValidos() = runTest {
        esc.entrar("camila")
        val vm = ReportarIncidenciaViewModel(null, esc.repo, esc.motor, esc.sesion)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeEnviar)
        // La vendedora de Mujer solo ve los probadores de su departamento
        assertTrue(vm.estado.value.probadores.all { it.first.startsWith("mujer") })

        vm.elegirProbador("mujer-1")
        vm.elegirTipo(TipoIncidencia.PROBADOR_SUCIO)
        vm.alCambiarDescripcion("corta")
        assertNotNull(vm.estado.value.errorDescripcion)
        assertFalse(vm.estado.value.puedeEnviar)

        vm.alCambiarDescripcion("Hay restos de papel en el piso")
        vm.alCambiarFoto("content://foto/1")
        assertNull(vm.estado.value.errorDescripcion)
        assertTrue(vm.estado.value.puedeEnviar)
        assertEquals("30/200", vm.estado.value.contador)
    }

    @Test
    fun enviarRegistraLaIncidenciaYEntregaSuId() = runTest {
        esc.entrar("camila")
        val vm = ReportarIncidenciaViewModel("mujer-2", esc.repo, esc.motor, esc.sesion)
        observar(vm.estado)
        assertTrue(vm.estado.value.probadorFijo)
        assertTrue(vm.estado.value.probadorTexto.contains("P-02"))
        vm.elegirTipo(TipoIncidencia.PROBADOR_DANADO)
        vm.alCambiarDescripcion("La cortina está rota en la parte baja")
        vm.enviar()

        val id = vm.estado.value.form.creadaId
        assertNotNull(id)
        assertEquals(EstadoGuardado.EN_REVISION, esc.repo.estado.value.probadores.getValue("mujer-2").estado)
        vm.navegado()
        assertNull(vm.estado.value.form.creadaId)
    }

    @Test
    fun elJefeDeTiendaVeTodosLosProbadores() = runTest {
        esc.entrar("ana")
        val vm = ReportarIncidenciaViewModel(null, esc.repo, esc.motor, esc.sesion)
        observar(vm.estado)
        val deps = vm.estado.value.probadores.map { it.first.substringBefore("-") }.toSet()
        assertEquals(setOf("mujer", "hombre", "nino"), deps)
    }

    @Test
    fun elResumenMuestraLaIncidenciaYSuEfecto() = runTest {
        val inc = esc.motor.reportarIncidencia("mujer-1", TipoIncidencia.PROBADOR_SUCIO, "Hay restos de papel en el piso", null, "camila")
        val vm = ResumenIncidenciaViewModel(inc.id, esc.repo)
        observar(vm.estado)
        assertTrue(vm.estado.value.existe)
        assertTrue(vm.estado.value.abierta)
        assertTrue(vm.estado.value.efecto.contains("En revisión"))
        assertEquals("Camila Muñoz", vm.estado.value.datos.toMap()["Reportada por"])

        esc.motor.cerrarIncidencia(inc.id)
        assertFalse(vm.estado.value.abierta)
        assertTrue(vm.estado.value.efecto.startsWith("La incidencia se cerró"))

        val inexistente = ResumenIncidenciaViewModel("no-existe", esc.repo)
        observar(inexistente.estado)
        assertFalse(inexistente.estado.value.existe)
    }

    @Test
    fun laListaSeparaAbiertasYCerradasYPermiteCerrar() = runTest {
        esc.entrar("valentina")
        val a = esc.motor.reportarIncidencia("mujer-1", TipoIncidencia.PROBADOR_SUCIO, "Hay restos de papel en el piso", null, "camila")
        esc.motor.reportarIncidencia("mujer-2", TipoIncidencia.OTRO, "Falta el gancho para colgar ropa", "content://f", "camila")
        val vm = IncidenciasViewModel(esc.repo, esc.motor, esc.sesion)
        observar(vm.estado)
        assertEquals("mujer", vm.estado.value.departamentoId)
        assertEquals(2, vm.estado.value.abiertas.size)
        assertTrue(vm.estado.value.puedeEliminar)
        assertFalse(vm.estado.value.puedeElegirDepartamento)

        vm.cerrar(a.id)
        assertEquals(1, vm.estado.value.abiertas.size)
        assertEquals(1, vm.estado.value.cerradas.size)
        assertTrue(vm.estado.value.cerradas.single().detalle.contains("Cerrada"))
    }

    @Test
    fun laJefaturaEliminaUnaIncidenciaYElProbadorVuelveALibre() = runTest {
        esc.entrar("ana")
        val inc = esc.motor.reportarIncidencia("hombre-1", TipoIncidencia.OTRO, "Registrada en el probador equivocado", null, "ana")
        val vm = IncidenciasViewModel(esc.repo, esc.motor, esc.sesion)
        observar(vm.estado)
        vm.elegirDepartamento("hombre")
        assertEquals(1, vm.estado.value.abiertas.size)

        vm.eliminar(inc.id)
        assertTrue(vm.estado.value.abiertas.isEmpty())
        assertNull(esc.repo.estado.value.incidencias[inc.id])
        assertEquals(EstadoGuardado.LIBRE, esc.repo.estado.value.probadores.getValue("hombre-1").estado)
    }

    @Test
    fun unaVendedoraNoPuedeEliminar() = runTest {
        esc.entrar("camila")
        val inc = esc.motor.reportarIncidencia("mujer-1", TipoIncidencia.OTRO, "No se debe poder eliminar", null, "camila")
        val vm = IncidenciasViewModel(esc.repo, esc.motor, esc.sesion)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeEliminar)
        vm.eliminar(inc.id)
        assertNotNull(esc.repo.estado.value.incidencias[inc.id])
    }
}
