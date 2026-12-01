package cl.duoc.probadorapp

import cl.duoc.probadorapp.data.repository.DatosIniciales
import cl.duoc.probadorapp.data.repository.RepositorioTiendaLocal
import cl.duoc.probadorapp.data.session.AlmacenCuentasMemoria
import cl.duoc.probadorapp.data.session.RepositorioSesion
import cl.duoc.probadorapp.engine.GestionObjetos
import cl.duoc.probadorapp.engine.GestionPersonal
import cl.duoc.probadorapp.engine.MotorReglas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Regla de JUnit que reemplaza Dispatchers.Main (el de viewModelScope) por un
 * despachador de pruebas, para probar los ViewModel sin Android.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReglaDespachadorPrincipal(val despachador: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(despachador)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** Datos de prueba de la tienda con el motor, la sesión y la gestión de personal y objetos. */
class Escenario {
    val reloj = RelojFalso()
    val repo = RepositorioTiendaLocal(DatosIniciales.estado(reloj.ahora()))
    val sesion = RepositorioSesion(repo, reloj, AlmacenCuentasMemoria(DatosIniciales.usuarios, DatosIniciales.CONTRASENA_DEMO))
    val motor = MotorReglas(repo, reloj, sinSenalMs = 24 * 3_600_000L)
    val personal = GestionPersonal(repo, reloj)
    val objetos = GestionObjetos(repo, reloj)

    suspend fun entrar(uid: String) {
        val correo = DatosIniciales.usuarios.first { it.uid == uid }.correo
        sesion.iniciarSesion(correo, DatosIniciales.CONTRASENA_DEMO)
    }
}

/** Mantiene suscrito el flujo (como lo hace la pantalla) para que stateIn calcule el estado. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.observar(flujo: Flow<*>) {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flujo.collect {} }
}
