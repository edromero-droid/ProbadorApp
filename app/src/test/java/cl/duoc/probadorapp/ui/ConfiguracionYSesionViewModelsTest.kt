package cl.duoc.probadorapp.ui

import cl.duoc.probadorapp.Escenario
import cl.duoc.probadorapp.ReglaDespachadorPrincipal
import cl.duoc.probadorapp.data.local.AjustesGuardados
import cl.duoc.probadorapp.data.local.EquipoDao
import cl.duoc.probadorapp.data.local.RepositorioEquipo
import cl.duoc.probadorapp.data.repository.DatosIniciales
import cl.duoc.probadorapp.domain.model.UsoEquipo
import cl.duoc.probadorapp.domain.rules.Marca
import cl.duoc.probadorapp.observar
import cl.duoc.probadorapp.ui.viewmodel.AjustesViewModel
import cl.duoc.probadorapp.ui.viewmodel.ConfigurarProbadorViewModel
import cl.duoc.probadorapp.ui.viewmodel.DesbloqueoViewModel
import cl.duoc.probadorapp.ui.viewmodel.EquipoViewModel
import cl.duoc.probadorapp.ui.viewmodel.MarcaTurnoViewModel
import cl.duoc.probadorapp.ui.viewmodel.ProbadoresViewModel
import cl.duoc.probadorapp.ui.viewmodel.SesionViewModel
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ConfiguracionYSesionViewModelsTest {

    @get:Rule
    val regla = ReglaDespachadorPrincipal()

    private val esc = Escenario()
    private val clave = DatosIniciales.CONTRASENA_DEMO

    // ------------------------------------------------------------------ Sesión

    @Test
    fun iniciarSesionValidaLosCamposYLaCuenta() = runTest {
        val vm = SesionViewModel(esc.sesion)
        vm.alCambiarCorreo("correo-malo")
        assertNotNull(vm.estado.value.errorCorreo)
        assertFalse(vm.estado.value.puedeEnviar)
        vm.ingresar()
        assertFalse(vm.estado.value.cargando)

        vm.alCambiarCorreo("camila.munoz@rinconsur.test")
        vm.alCambiarClave("ClaveIncorrecta1")
        vm.ingresar()
        assertEquals("Correo o contraseña incorrectos", vm.estado.value.mensaje)

        vm.alCambiarClave(clave)
        vm.ingresar()
        assertTrue(vm.estado.value.ingreso)
        assertEquals("camila", esc.sesion.usuario.value?.uid)
        vm.navegado()
        assertFalse(vm.estado.value.ingreso)
    }

    @Test
    fun marcarTurnoRegistraEntradaYSalida() = runTest {
        val vm = MarcaTurnoViewModel(esc.sesion)
        vm.alCambiarCorreo("diego.torres@rinconsur.test")
        vm.alCambiarClave(clave)
        vm.marcar(Marca.ENTRADA)
        assertFalse(vm.estado.value.mensajeEsError)
        assertTrue(vm.estado.value.mensaje!!.startsWith("Entrada registrada"))

        vm.alCambiarCorreo("diego.torres@rinconsur.test")
        vm.alCambiarClave(clave)
        vm.marcar(Marca.ENTRADA)
        assertTrue(vm.estado.value.mensajeEsError)
        assertTrue(vm.estado.value.mensaje!!.startsWith("Ya tiene un turno abierto"))
    }

    @Test
    fun desbloquearPideLaContrasenaCorrecta() = runTest {
        esc.entrar("camila")
        val vm = DesbloqueoViewModel(esc.sesion)
        vm.alCambiarClave("Otra2026")
        vm.desbloquear()
        assertEquals("Contraseña incorrecta", vm.estado.value.error)
        vm.alCambiarClave(clave)
        vm.desbloquear()
        assertNull(vm.estado.value.error)
        vm.cerrarSesion()
        assertNull(esc.sesion.usuario.value)
    }

    // ------------------------------------------------------------------ Probadores

    @Test
    fun laListaDeProbadoresAgrupaPorDepartamento() = runTest {
        val vm = ProbadoresViewModel(esc.repo)
        observar(vm.estado)
        assertEquals(3, vm.estado.value.size)
        assertEquals(18, vm.estado.value.sumOf { it.probadores.size })
    }

    @Test
    fun configurarProbadorValidaCodigosUnicos() = runTest {
        val vm = ConfigurarProbadorViewModel("mujer-1", esc.repo, esc.motor)
        assertTrue(vm.estado.value.titulo.contains("P-01"))
        assertTrue(vm.estado.value.puedeGuardar)
        vm.alCambiarSensor("ps-02")
        assertTrue(vm.estado.value.errorSensor!!.startsWith("El código ya está asignado"))
        vm.alCambiarSensor("sensor")
        assertTrue(vm.estado.value.errorSensor!!.startsWith("Formato"))
        vm.alCambiarSensor("ps-90")
        vm.alCambiarLector("LR-90")
        vm.alCambiarActivo(false)
        assertNull(vm.estado.value.errorSensor)
        assertTrue(vm.estado.value.puedeGuardar)
        vm.guardar()
        assertTrue(vm.estado.value.terminado)
        val p = esc.repo.estado.value.probadores.getValue("mujer-1")
        assertEquals("PS-90", p.sensorCodigo)
        assertFalse(p.activo)

        val inexistente = ConfigurarProbadorViewModel("no-existe", esc.repo, esc.motor)
        assertEquals("", inexistente.estado.value.titulo)
    }

    // ------------------------------------------------------------------ Equipo (F-03)

    @Test
    fun configurarElEquipoComoPantallaDeDepartamento() = runTest {
        val dao = mockk<EquipoDao>(relaxed = true)
        val equipo = RepositorioEquipo(dao)
        val vm = EquipoViewModel(esc.repo, equipo)
        assertFalse(vm.estado.value.puedeGuardar)

        vm.buscandoUbicacion()
        assertTrue(vm.estado.value.buscandoUbicacion)
        vm.ubicacionObtenida(null, null, sinPermiso = true)
        assertTrue(vm.estado.value.ubicacion!!.startsWith("Sin permiso"))
        vm.ubicacionObtenida(null, null, sinPermiso = false)
        assertTrue(vm.estado.value.ubicacion!!.startsWith("No hay una tienda"))
        vm.ubicacionObtenida(DatosIniciales.tiendas.first(), 350f, sinPermiso = false)
        assertEquals("norte", vm.estado.value.tiendaId)

        vm.elegirTienda("centro")
        vm.elegirUso(UsoEquipo.EQUIPO_DEPARTAMENTO)
        assertNotNull(vm.estado.value.errorDepartamento)
        assertFalse(vm.estado.value.puedeGuardar)
        vm.elegirDepartamento("hombre")
        assertTrue(vm.estado.value.puedeGuardar)
        vm.guardar()
        assertTrue(vm.estado.value.guardado)
        assertEquals("hombre", equipo.configuracion.value?.departamentoId)
        coVerify { dao.guardar(any()) }
    }

    // ------------------------------------------------------------------ Ajustes (F-12)

    @Test
    fun elJefeDeTiendaEditaParametrosYMinimos() = runTest {
        esc.entrar("ana")
        var guardados: AjustesGuardados? = null
        val vm = AjustesViewModel(esc.repo, esc.sesion) { guardados = it }
        assertTrue(vm.estado.value.editaParametros)
        assertEquals(3, vm.estado.value.departamentos.size)

        vm.alCambiarTiempo("99")
        assertNotNull(vm.estado.value.errorTiempo)
        assertFalse(vm.estado.value.puedeGuardar)
        vm.alCambiarTiempo("20")
        vm.alCambiarPlazo("3")
        vm.alCambiarBloqueo("1")
        vm.alCambiarVoz(false)
        vm.alCambiarMinimo("hombre", "1")
        assertTrue(vm.estado.value.puedeGuardar)
        vm.guardarAjustes()
        assertTrue(vm.estado.value.guardado)
        assertEquals(20, guardados?.parametros?.tiempoMaximoMin)
        assertEquals(false, guardados?.parametros?.anuncioVoz)
        assertEquals(1, guardados?.minimos?.get("hombre"))
    }

    @Test
    fun unaJefaDeDepartamentoSoloEditaSuMinimo() = runTest {
        esc.entrar("valentina")
        var guardados: AjustesGuardados? = null
        val vm = AjustesViewModel(esc.repo, esc.sesion) { guardados = it }
        assertFalse(vm.estado.value.editaParametros)
        assertEquals(listOf("mujer"), vm.estado.value.departamentos.map { it.id })
        vm.alCambiarMinimo("mujer", "x")
        assertNotNull(vm.estado.value.errorMinimos["mujer"])
        vm.alCambiarMinimo("mujer", "3")
        vm.guardarAjustes()
        assertEquals(3, guardados?.minimos?.get("mujer"))
        assertEquals(esc.repo.estado.value.parametros, guardados?.parametros)
    }
}
