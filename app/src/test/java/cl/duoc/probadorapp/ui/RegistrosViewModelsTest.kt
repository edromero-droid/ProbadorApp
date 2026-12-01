package cl.duoc.probadorapp.ui

import cl.duoc.probadorapp.Escenario
import cl.duoc.probadorapp.ReglaDespachadorPrincipal
import cl.duoc.probadorapp.data.repository.DatosIniciales
import cl.duoc.probadorapp.domain.model.Canal
import cl.duoc.probadorapp.domain.model.EstadoObjeto
import cl.duoc.probadorapp.domain.model.TipoObjeto
import cl.duoc.probadorapp.observar
import cl.duoc.probadorapp.signals.Senal
import cl.duoc.probadorapp.signals.TipoSenal
import cl.duoc.probadorapp.ui.viewmodel.AlertasViewModel
import cl.duoc.probadorapp.ui.viewmodel.DestinoAlerta
import cl.duoc.probadorapp.ui.viewmodel.ObjetosViewModel
import cl.duoc.probadorapp.ui.viewmodel.RegistrarObjetoViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegistrosViewModelsTest {

    @get:Rule
    val regla = ReglaDespachadorPrincipal()

    private val esc = Escenario()

    private suspend fun senal(dispositivo: String, tipo: TipoSenal, prendas: Int = 0) =
        esc.motor.procesar(Senal(dispositivo, tipo, esc.reloj.ahora(), DatosIniciales.catalogo.take(prendas)))

    private suspend fun ocupacionTerminadaConNumero() {
        esc.motor.entregarNumero("mujer", Canal.QR)
        senal("PS-01", TipoSenal.ENTRADA)
        senal("PS-01", TipoSenal.SALIDA)
    }

    @Test
    fun lasAlertasLleganALaPersonaYSeMarcanVistas() = runTest {
        esc.entrar("camila")
        val vm = AlertasViewModel(esc.repo, esc.sesion, esc.motor)
        observar(vm.estado)
        assertTrue(vm.estado.value.isEmpty())
        senal("PS-01", TipoSenal.ENTRADA)
        senal("LR-01", TipoSenal.PRENDAS_DETECTADAS, prendas = 1)
        senal("PS-01", TipoSenal.SALIDA)
        val alerta = vm.estado.value.single()
        assertEquals(DestinoAlerta.PROBADOR, alerta.destino)
        assertFalse(alerta.vista)
        assertTrue(alerta.detalle.contains("Avisada a"))
        vm.marcarVista(alerta.id)
        assertTrue(vm.estado.value.single().vista)
        vm.mensajeMostrado()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun sinSesionNoHayAlertas() = runTest {
        val vm = AlertasViewModel(esc.repo, esc.sesion, esc.motor)
        observar(vm.estado)
        assertTrue(vm.estado.value.isEmpty())
        vm.marcarVista("x")
    }

    @Test
    fun registrarObjetoLoAsociaALaUltimaOcupacion() = runTest {
        esc.entrar("camila")
        ocupacionTerminadaConNumero()
        val vm = RegistrarObjetoViewModel(null, esc.repo, esc.sesion, esc.objetos)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeEnviar)
        vm.elegirProbador("mujer-1")
        assertTrue(vm.estado.value.asociacion.contains("número 1"))
        vm.elegirTipo(TipoObjeto.BILLETERA)
        vm.alCambiarDescripcion("abc")
        assertNotNull(vm.estado.value.errorDescripcion)
        vm.alCambiarDescripcion("Billetera café de cuero")
        vm.alCambiarFoto("content://foto")
        assertTrue(vm.estado.value.puedeEnviar)
        vm.enviar()
        assertTrue(vm.estado.value.form.registrado)
        val o = esc.repo.estado.value.objetos.values.single()
        assertEquals(1, o.numero)
        assertEquals("camila", o.registradoPor)
    }

    @Test
    fun registrarDesdeElDetalleFijaElProbador() = runTest {
        esc.entrar("ana")
        val vm = RegistrarObjetoViewModel("hombre-2", esc.repo, esc.sesion, esc.objetos)
        observar(vm.estado)
        assertTrue(vm.estado.value.probadorFijo)
        assertEquals("El probador no tiene ocupaciones terminadas hoy.", vm.estado.value.asociacion)
        assertEquals(18, vm.estado.value.probadores.size)
    }

    @Test
    fun losObjetosSeBuscanEntreganYDerivan() = runTest {
        esc.entrar("valentina")
        val actor = esc.repo.estado.value.usuarios.getValue("valentina")
        val llaves = esc.objetos.registrar(actor, "mujer-1", TipoObjeto.LLAVES, "Llavero con tres llaves", null)!!
        val celular = esc.objetos.registrar(actor, "mujer-2", TipoObjeto.CELULAR, "Celular negro con funda", null)!!
        esc.objetos.registrar(actor, "hombre-1", TipoObjeto.OTRO, "Paraguas de otro departamento", null)
        val vm = ObjetosViewModel(esc.repo, esc.sesion, esc.objetos)
        observar(vm.estado)
        assertEquals(2, vm.estado.value.guardados.size)
        assertTrue(vm.estado.value.puedeDerivar)

        vm.buscar("funda")
        assertEquals(listOf(celular.id), vm.estado.value.guardados.map { it.id })
        vm.buscar("")

        vm.entregar(llaves.id)
        assertEquals("Objeto entregado", vm.mensaje.value)
        vm.derivar(celular.id)
        assertEquals("Objeto derivado a objetos perdidos", vm.mensaje.value)
        assertTrue(vm.estado.value.guardados.isEmpty())
        assertEquals(2, vm.estado.value.cerrados.size)
        assertTrue(vm.estado.value.cerrados.any { it.estado == EstadoObjeto.DERIVADO && it.detalle.contains("Valentina") })

        vm.entregar(llaves.id)
        assertTrue(vm.mensaje.value!!.startsWith("Este objeto ya fue"))
        vm.mensajeMostrado()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun unaVendedoraNoDerivaYElJefeDeTiendaEligeDepartamento() = runTest {
        esc.entrar("camila")
        val vm = ObjetosViewModel(esc.repo, esc.sesion, esc.objetos)
        observar(vm.estado)
        assertFalse(vm.estado.value.puedeDerivar)
        val o = esc.objetos.registrar(esc.sesion.usuario.value!!, "mujer-1", TipoObjeto.BOLSO, "Bolso rojo pequeño", null)!!
        vm.derivar(o.id)
        assertTrue(vm.mensaje.value!!.startsWith("Solo el jefe"))

        esc.entrar("ana")
        vm.elegirDepartamento("hombre")
        assertEquals("hombre", vm.estado.value.departamentoId)
        assertTrue(vm.estado.value.puedeElegirDepartamento)
    }
}
