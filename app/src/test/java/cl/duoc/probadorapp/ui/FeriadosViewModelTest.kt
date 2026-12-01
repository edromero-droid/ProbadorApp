package cl.duoc.probadorapp.ui

import cl.duoc.probadorapp.ReglaDespachadorPrincipal
import cl.duoc.probadorapp.RelojFalso
import cl.duoc.probadorapp.data.remote.ApiFeriados
import cl.duoc.probadorapp.data.remote.FeriadoDto
import cl.duoc.probadorapp.data.remote.RepositorioFeriados
import cl.duoc.probadorapp.ui.viewmodel.FeriadosViewModel
import io.mockk.coEvery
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
import java.io.IOException

/** La API externa (Retrofit) se simula con MockK. Hoy es 2026-10-21 (RelojFalso). */
class FeriadosViewModelTest {

    @get:Rule
    val regla = ReglaDespachadorPrincipal()

    private val reloj = RelojFalso()
    private val api = mockk<ApiFeriados>()
    private val repositorio = RepositorioFeriados(api)

    private fun dto(fecha: String, nombre: String) = FeriadoDto(fecha, nombre, nombre, "CL", true)

    @Test
    fun muestraElProximoFeriadoYLaRecomendacion() = runTest {
        coEvery { api.feriados(2026, "CL") } returns listOf(
            dto("2026-09-18", "Independencia Nacional"),
            dto("2026-10-26", "Día de las Iglesias Evangélicas"),
            dto("2026-12-25", "Navidad"),
        )
        coEvery { api.feriados(2027, "CL") } returns emptyList()
        val vm = FeriadosViewModel(repositorio, reloj)
        val ui = vm.estado.value
        assertFalse(ui.cargando)
        assertNull(ui.error)
        assertEquals(2, ui.lista.size)
        assertEquals("Día de las Iglesias Evangélicas", ui.proximo?.nombre)
        assertEquals("En 5 días", ui.proximo?.cuando)
        assertTrue(ui.proximo!!.finDeSemanaLargo) // lunes
        assertNotNull(ui.recomendacion)
        assertTrue(ui.recomendacion!!.contains("fin de semana largo"))
    }

    @Test
    fun siLaApiFallaMuestraElErrorYPermiteReintentar() = runTest {
        coEvery { api.feriados(any(), any()) } throws IOException("sin red")
        val vm = FeriadosViewModel(repositorio, reloj)
        assertTrue(vm.estado.value.error!!.contains("No se pudo conectar"))

        coEvery { api.feriados(2026, "CL") } returns listOf(dto("2026-12-25", "Navidad"))
        coEvery { api.feriados(2027, "CL") } returns emptyList()
        vm.reintentar()
        coVerify(exactly = 2) { api.feriados(2026, "CL") }
        assertEquals("Navidad", vm.estado.value.proximo?.nombre)
        assertNull(vm.estado.value.error)
        assertNull(vm.estado.value.recomendacion) // faltan más de 7 días
    }
}
