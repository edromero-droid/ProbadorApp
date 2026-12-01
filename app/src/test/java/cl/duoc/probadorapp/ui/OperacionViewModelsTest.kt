package cl.duoc.probadorapp.ui

import androidx.lifecycle.viewModelScope
import cl.duoc.probadorapp.Escenario
import cl.duoc.probadorapp.ReglaDespachadorPrincipal
import cl.duoc.probadorapp.data.repository.DatosIniciales
import cl.duoc.probadorapp.domain.model.Canal
import cl.duoc.probadorapp.domain.model.EstadoCliente
import cl.duoc.probadorapp.domain.model.EstadoNumero
import cl.duoc.probadorapp.domain.model.EstadoVisible
import cl.duoc.probadorapp.domain.model.TipoIncidencia
import cl.duoc.probadorapp.observar
import cl.duoc.probadorapp.signals.Senal
import cl.duoc.probadorapp.signals.TipoSenal
import cl.duoc.probadorapp.ui.viewmodel.ColaViewModel
import cl.duoc.probadorapp.ui.viewmodel.DetalleViewModel
import cl.duoc.probadorapp.ui.viewmodel.NumeroSinCelularViewModel
import cl.duoc.probadorapp.ui.viewmodel.PanelViewModel
import cl.duoc.probadorapp.ui.viewmodel.TurnosViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OperacionViewModelsTest {

    @get:Rule
    val regla = ReglaDespachadorPrincipal()

    private val esc = Escenario()

    private suspend fun senal(dispositivo: String, tipo: TipoSenal, prendas: Int = 0) =
        esc.motor.procesar(Senal(dispositivo, tipo, esc.reloj.ahora(), DatosIniciales.catalogo.take(prendas)))

    @Test
    fun elPanelMuestraCadaEstadoDeLosProbadores() = runTest {
        esc.entrar("valentina")
        val vm = PanelViewModel(esc.repo, esc.motor, esc.sesion, esc.reloj)
        observar(vm.estado)
        assertEquals("mujer", vm.estado.value.departamentoId)
        assertTrue(vm.estado.value.tarjetas.all { it.estado == EstadoVisible.LIBRE })

        // P-01 reservado, P-02 ocupado, P-03 en revisión por incidencia
        esc.motor.entregarNumero("mujer", Canal.QR)
        esc.motor.entregarNumero("mujer", Canal.QR)
        senal("PS-02", TipoSenal.ENTRADA)
        senal("LR-02", TipoSenal.PRENDAS_DETECTADAS, prendas = 1)
        esc.motor.reportarIncidencia("mujer-3", TipoIncidencia.PROBADOR_SUCIO, "Hay restos de papel en el piso", null, "camila")
        repeat(8) { esc.motor.entregarNumero("mujer", Canal.SIN_CELULAR) }
        vm.elegirDepartamento("hombre") // una jefa de departamento no cambia de departamento
        val ui = vm.estado.value
        val estados = ui.tarjetas.associate { it.id to it.estado }
        assertEquals(EstadoVisible.RESERVADO, estados["mujer-1"])
        assertEquals(EstadoVisible.OCUPADO, estados["mujer-2"])
        assertEquals(EstadoVisible.EN_REVISION, estados["mujer-3"])
        assertTrue(ui.enEspera.isNotEmpty())
        assertNotNull(ui.llamando)
        assertTrue(ui.resumen.isNotEmpty())
        vm.viewModelScope.cancel()
    }

    @Test
    fun elPanelMuestraAlertasYPermiteMarcarlasVistas() = runTest {
        esc.entrar("valentina")
        val vm = PanelViewModel(esc.repo, esc.motor, esc.sesion, esc.reloj)
        observar(vm.estado)
        senal("PS-01", TipoSenal.ENTRADA)
        senal("LR-01", TipoSenal.PRENDAS_DETECTADAS, prendas = 2)
        senal("PS-01", TipoSenal.SALIDA)
        val alerta = vm.estado.value.alertas.single()
        assertTrue(alerta.titulo.contains("P-01"))
        assertEquals(EstadoVisible.EN_REVISION, vm.estado.value.tarjetas.first { it.id == "mujer-1" }.estado)
        vm.marcarVista(alerta.id)
        assertTrue("valentina" in esc.repo.estado.value.alertas.getValue(alerta.id).vistaPor)
        vm.viewModelScope.cancel()
    }

    @Test
    fun elJefeDeTiendaEligeElDepartamentoDelPanel() = runTest {
        esc.entrar("ana")
        val vm = PanelViewModel(esc.repo, esc.motor, esc.sesion, esc.reloj)
        observar(vm.estado)
        assertTrue(vm.estado.value.puedeElegirDepartamento)
        vm.elegirDepartamento("nino")
        assertEquals("nino", vm.estado.value.departamentoId)
        assertTrue(vm.estado.value.tarjetas.all { it.id.startsWith("nino") })
        vm.viewModelScope.cancel()
    }

    @Test
    fun elDetalleExplicaElEstadoYConfirmaLaRevision() = runTest {
        val vm = DetalleViewModel("mujer-1", esc.repo, esc.motor, esc.reloj)
        observar(vm.estado)
        assertTrue(vm.estado.value.existe)
        assertEquals(EstadoVisible.LIBRE, vm.estado.value.estado)
        assertEquals("Sin ocupaciones hoy", vm.estado.value.datos.toMap()["Última ocupación"])

        senal("PS-01", TipoSenal.ENTRADA)
        assertEquals(EstadoVisible.OCUPADO, vm.estado.value.estado)
        assertTrue(vm.estado.value.datos.toMap().containsKey("Ocupación actual"))
        senal("LR-01", TipoSenal.PRENDAS_DETECTADAS, prendas = 1)
        senal("PS-01", TipoSenal.SALIDA)
        assertEquals(EstadoVisible.EN_REVISION, vm.estado.value.estado)
        assertEquals(1, vm.estado.value.prendas.size)
        assertTrue(vm.estado.value.puedeConfirmar)
        assertTrue(vm.estado.value.alertas.isNotEmpty())

        vm.confirmarRevision()
        assertEquals(EstadoVisible.LIBRE, vm.estado.value.estado)
        assertTrue(vm.estado.value.datos.toMap().containsKey("Última ocupación"))

        val inexistente = DetalleViewModel("no-existe", esc.repo, esc.motor, esc.reloj)
        observar(inexistente.estado)
        assertFalse(inexistente.estado.value.existe)
        vm.viewModelScope.cancel()
        inexistente.viewModelScope.cancel()
    }

    @Test
    fun numeroSinCelularEntregaElSiguienteNumero() = runTest {
        esc.entrar("camila")
        val primero = NumeroSinCelularViewModel("mujer", esc.repo, esc.motor, esc.sesion)
        assertFalse(primero.estado.value.cargando)
        assertEquals(1, primero.estado.value.numero)
        assertEquals("P-01", primero.estado.value.probador)
        assertEquals("Mujer", primero.estado.value.departamento)

        repeat(8) { esc.motor.entregarNumero("mujer", Canal.QR) }
        val enEspera = NumeroSinCelularViewModel("mujer", esc.repo, esc.motor, esc.sesion)
        assertEquals(10, enEspera.estado.value.numero)
        assertEquals(null, enEspera.estado.value.probador)
        assertTrue(enEspera.estado.value.antes >= 1)
    }

    @Test
    fun laColaMuestraElDetalleDeCadaNumero() = runTest {
        esc.entrar("valentina")
        val vm = ColaViewModel(esc.repo, esc.sesion, esc.reloj)
        observar(vm.estado)
        repeat(7) { esc.motor.entregarNumero("mujer", Canal.QR) }
        senal("PS-01", TipoSenal.ENTRADA)
        senal("PS-01", TipoSenal.SALIDA)
        esc.reloj.avanzar(5 * 60)
        esc.motor.revisarTiempos()
        val ui = vm.estado.value
        assertEquals(7, ui.numeros.size)
        val estados = ui.resumen.toMap()
        assertTrue((estados[EstadoNumero.ATENDIDO] ?: 0) >= 1)
        assertTrue(ui.numeros.any { it.detalle.startsWith("Atendido") })
        assertTrue(ui.numeros.any { it.detalle.startsWith("Perdido") || it.detalle.startsWith("Llamado") || it.detalle.startsWith("Posición") })
        vm.elegirDepartamento("hombre")
        assertEquals("mujer", vm.estado.value.departamentoId)
    }

    @Test
    fun laPantallaDeTurnosMuestraLosLlamados() = runTest {
        val vm = TurnosViewModel("mujer", esc.repo, esc.reloj)
        observar(vm.estado)
        assertEquals("Mujer", vm.estado.value.departamento)
        repeat(10) { esc.motor.entregarNumero("mujer", Canal.QR) }
        val ui = vm.estado.value
        assertNotNull(ui.llamado)
        assertTrue(ui.ultimos.isNotEmpty())
        assertTrue(ui.enEspera.isNotEmpty())
        assertTrue(ui.probadores.any { it.estado == EstadoCliente.LLAMANDO })

        val sinDepartamento = TurnosViewModel("no-existe", esc.repo, esc.reloj)
        observar(sinDepartamento.estado)
        assertEquals("", sinDepartamento.estado.value.departamento)
        vm.viewModelScope.cancel()
        sinDepartamento.viewModelScope.cancel()
    }
}
