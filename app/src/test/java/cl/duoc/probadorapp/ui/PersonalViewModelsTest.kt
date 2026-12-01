package cl.duoc.probadorapp.ui

import cl.duoc.probadorapp.Escenario
import cl.duoc.probadorapp.ReglaDespachadorPrincipal
import cl.duoc.probadorapp.domain.model.EstadoSolicitud
import cl.duoc.probadorapp.domain.model.TipoMovimiento
import cl.duoc.probadorapp.observar
import cl.duoc.probadorapp.ui.viewmodel.JefaturaViewModel
import cl.duoc.probadorapp.ui.viewmodel.MoverPersonaViewModel
import cl.duoc.probadorapp.ui.viewmodel.PersonalViewModel
import cl.duoc.probadorapp.ui.viewmodel.ResponderSolicitudViewModel
import cl.duoc.probadorapp.ui.viewmodel.SolicitudesViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PersonalViewModelsTest {

    @get:Rule
    val regla = ReglaDespachadorPrincipal()

    private val esc = Escenario()

    @Test
    fun personalMuestraCoberturaYQuienPuedeMover() = runTest {
        esc.entrar("valentina")
        val vm = PersonalViewModel(esc.repo, esc.sesion)
        observar(vm.estado)
        val ui = vm.estado.value
        assertEquals("mujer", ui.departamentoId)
        assertEquals(3, ui.cobertura)
        assertEquals(2, ui.minimo)
        assertEquals("Valentina Rojas", ui.jefe)
        assertFalse(ui.esJefeDeTienda)
        assertTrue(ui.personas.filter { it.rol == "Vendedor" }.all { it.puedeMover })
        assertTrue(ui.personas.any { it.detalle.startsWith("En turno") })
    }

    @Test
    fun elJefeDeTiendaVeOtroDepartamento() = runTest {
        esc.entrar("ana")
        val vm = PersonalViewModel(esc.repo, esc.sesion)
        observar(vm.estado)
        vm.elegirDepartamento("hombre")
        val ui = vm.estado.value
        assertEquals("hombre", ui.departamentoId)
        assertTrue(ui.esJefeDeTienda)
        assertTrue(ui.puedeElegirDepartamento)
        assertTrue(ui.personas.any { it.detalle == "Fuera de turno" })
    }

    @Test
    fun elJefeDeTiendaMueveAUnVendedor() = runTest {
        esc.entrar("ana")
        val vm = MoverPersonaViewModel("diego", esc.repo, esc.sesion, esc.personal)
        observar(vm.estado)
        assertEquals("Diego Torres", vm.estado.value.nombre)
        assertEquals("Hombre", vm.estado.value.actual)
        assertFalse(vm.estado.value.puedeEnviar)
        vm.elegirDestino("hombre")
        assertNotNull(vm.estado.value.error)
        vm.elegirDestino("mujer")
        assertNull(vm.estado.value.error)
        assertNotNull(vm.estado.value.advertencia)
        assertTrue(vm.estado.value.puedeEnviar)
        vm.mover()
        assertTrue(vm.estado.value.terminado)
        assertEquals("mujer", esc.repo.estado.value.usuarios.getValue("diego").departamentoId)
        assertEquals(TipoMovimiento.DIRECTO, esc.repo.estado.value.movimientos.values.single().tipo)
    }

    @Test
    fun unaJefaNoPuedeDejarSuDepartamentoBajoElMinimo() = runTest {
        esc.entrar("valentina")
        esc.personal.moverPersona(esc.sesion.usuario.value!!, "camila", "hombre")
        val vm = MoverPersonaViewModel("javiera", esc.repo, esc.sesion, esc.personal)
        observar(vm.estado)
        vm.elegirDestino("nino")
        assertNotNull(vm.estado.value.error)
        assertFalse(vm.estado.value.puedeEnviar)
        vm.mover()
        assertNotNull(vm.mensaje.value)
        assertFalse(vm.estado.value.terminado)

        val inexistente = MoverPersonaViewModel("nadie", esc.repo, esc.sesion, esc.personal)
        observar(inexistente.estado)
        assertEquals("", inexistente.estado.value.nombre)
    }

    @Test
    fun solicitudDeRefuerzoAceptadaMueveAlVendedor() = runTest {
        // Matías (Hombre) pide un vendedor a Mujer
        esc.entrar("matias")
        val vmMatias = SolicitudesViewModel(esc.repo, esc.sesion, esc.personal)
        observar(vmMatias.estado)
        assertTrue(vmMatias.estado.value.puedeSolicitar)
        vmMatias.elegir("hombre")
        assertNotNull(vmMatias.estado.value.errorPedido)
        vmMatias.elegir("mujer")
        assertTrue(vmMatias.estado.value.puedeEnviar)
        vmMatias.enviar()
        assertEquals("Solicitud enviada", vmMatias.mensaje.value)
        val solicitud = esc.repo.estado.value.solicitudes.values.single()
        assertEquals(1, vmMatias.estado.value.enviadas.size)
        assertTrue(vmMatias.estado.value.enviadas.single().puedeCancelar)

        // Valentina la acepta eligiendo a Camila
        esc.entrar("valentina")
        val vm = ResponderSolicitudViewModel(solicitud.id, esc.repo, esc.sesion, esc.personal)
        observar(vm.estado)
        assertTrue(vm.estado.value.existe)
        assertFalse(vm.estado.value.puedeEnviar)
        vm.elegirRespuesta(true)
        vm.elegirVendedor("sebastian")
        assertNotNull(vm.estado.value.errorVendedor)
        vm.elegirVendedor("camila")
        assertTrue(vm.estado.value.puedeEnviar)
        vm.enviar()
        assertTrue(vm.estado.value.terminado)
        assertEquals(EstadoSolicitud.ACEPTADA, esc.repo.estado.value.solicitudes.getValue(solicitud.id).estado)
        assertEquals("hombre", esc.repo.estado.value.usuarios.getValue("camila").departamentoId)

        val vmValentina = SolicitudesViewModel(esc.repo, esc.sesion, esc.personal)
        observar(vmValentina.estado)
        assertEquals(1, vmValentina.estado.value.recibidas.size)
        assertTrue(vmValentina.estado.value.recibidas.single().detalle.contains("Camila"))
    }

    @Test
    fun solicitudRechazadaConMotivoYCancelada() = runTest {
        esc.entrar("matias")
        esc.personal.solicitarRefuerzo(esc.sesion.usuario.value!!, "mujer")
        val primera = esc.repo.estado.value.solicitudes.values.single()

        esc.entrar("valentina")
        val vm = ResponderSolicitudViewModel(primera.id, esc.repo, esc.sesion, esc.personal)
        observar(vm.estado)
        vm.elegirRespuesta(false)
        vm.alCambiarMotivo("no")
        assertNotNull(vm.estado.value.errorMotivo)
        vm.alCambiarMotivo("Estamos con mucho público")
        assertTrue(vm.estado.value.puedeEnviar)
        vm.enviar()
        assertEquals(EstadoSolicitud.RECHAZADA, esc.repo.estado.value.solicitudes.getValue(primera.id).estado)
        vm.enviar()
        assertEquals("Esta solicitud ya fue respondida", vm.mensaje.value)

        esc.entrar("matias")
        val vmMatias = SolicitudesViewModel(esc.repo, esc.sesion, esc.personal)
        observar(vmMatias.estado)
        vmMatias.elegir("nino")
        vmMatias.enviar()
        val segunda = esc.repo.estado.value.solicitudes.values.first { it.departamentoPedido == "nino" }
        vmMatias.cancelar(segunda.id)
        assertEquals("Solicitud cancelada", vmMatias.mensaje.value)
        assertEquals(EstadoSolicitud.CANCELADA, esc.repo.estado.value.solicitudes.getValue(segunda.id).estado)
        vmMatias.mensajeMostrado()
        assertNull(vmMatias.mensaje.value)

        val inexistente = ResponderSolicitudViewModel("no-existe", esc.repo, esc.sesion, esc.personal)
        observar(inexistente.estado)
        assertFalse(inexistente.estado.value.existe)
    }

    @Test
    fun unaVendedoraNoEnviaSolicitudes() = runTest {
        esc.entrar("camila")
        val vm = SolicitudesViewModel(esc.repo, esc.sesion, esc.personal)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeSolicitar)
        assertTrue(vm.estado.value.recibidas.isEmpty())
    }

    @Test
    fun cambioDeJefaturaPideQuienQuedaACargo() = runTest {
        esc.entrar("ana")
        val vm = JefaturaViewModel(esc.repo, esc.sesion, esc.personal)
        observar(vm.estado)
        assertEquals(3, vm.estado.value.departamentos.size)
        assertFalse(vm.estado.value.puedeConfirmar)

        vm.elegirDepartamento("mujer")
        vm.elegirNuevo("matias")
        assertNotNull(vm.estado.value.aviso)
        // Hombre queda sin jefe: hay que elegir quién queda a cargo
        assertEquals(listOf("hombre"), vm.estado.value.vacantes.map { it.departamentoId })
        assertNotNull(vm.estado.value.vacantes.single().error)
        assertFalse(vm.estado.value.puedeConfirmar)
        vm.confirmar()
        assertEquals("valentina", esc.repo.estado.value.departamentos.getValue("mujer").jefeUid)

        vm.elegirVacante("hombre", "valentina")
        assertTrue(vm.estado.value.vacantes.all { it.error == null })
        assertTrue(vm.estado.value.resumen.isNotEmpty())
        assertTrue(vm.estado.value.puedeConfirmar)
        vm.confirmar()
        assertTrue(vm.estado.value.terminado)
        assertEquals("matias", esc.repo.estado.value.departamentos.getValue("mujer").jefeUid)
        assertEquals("valentina", esc.repo.estado.value.departamentos.getValue("hombre").jefeUid)
    }
}
