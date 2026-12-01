package cl.duoc.probadorapp.data.remote

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** La API externa se simula con MockK para probar la caché y el filtro de próximos feriados. */
class RepositorioFeriadosTest {

    // ------------------------------------------------------------------ Repositorio de feriados

    private val api = mockk<ApiFeriados>()
    private val repo = RepositorioFeriados(api)

    private fun dto(fecha: String, nombre: String) = FeriadoDto(fecha, nombre, nombre, "CL", true)

    @Test
    fun guardaEnMemoriaElAnioConsultado() = runTest {
        coEvery { api.feriados(2026, "CL") } returns listOf(dto("2026-12-25", "Navidad"), dto("2026-01-01", "Año Nuevo"))
        val primera = repo.delAnio(2026).getOrThrow()
        repo.delAnio(2026)
        assertEquals("Año Nuevo", primera.first().nombre) // ordenados por fecha
        coVerify(exactly = 1) { api.feriados(2026, "CL") }
        repo.limpiar()
        repo.delAnio(2026)
        coVerify(exactly = 2) { api.feriados(2026, "CL") }
    }

    @Test
    fun proximosIncluyeElAnioSiguiente() = runTest {
        coEvery { api.feriados(2026, "CL") } returns listOf(dto("2026-09-18", "Independencia"), dto("2026-12-25", "Navidad"))
        coEvery { api.feriados(2027, "CL") } returns listOf(dto("2027-01-01", "Año Nuevo"))
        val lista = repo.proximos("2026-11-29").getOrThrow()
        assertEquals(listOf("Navidad", "Año Nuevo"), lista.map { it.nombre })
    }

    @Test
    fun siFallaElAnioSiguienteIgualMuestraEsteAnio() = runTest {
        coEvery { api.feriados(2026, "CL") } returns listOf(dto("2026-12-25", "Navidad"))
        coEvery { api.feriados(2027, "CL") } throws IOException("sin red")
        assertEquals(1, repo.proximos("2026-12-01").getOrThrow().size)
    }

    @Test
    fun errorDeRedOFechaNoValida() = runTest {
        coEvery { api.feriados(any(), any()) } throws IOException("sin red")
        assertTrue(repo.proximos("2026-11-29").isFailure)
        assertTrue(repo.proximos("fecha").exceptionOrNull() is IllegalArgumentException)
    }
}
