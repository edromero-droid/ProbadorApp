package cl.duoc.probadorapp.data.remote

import cl.duoc.probadorapp.domain.model.CalendarioFeriados
import cl.duoc.probadorapp.domain.model.EstadoObjeto
import cl.duoc.probadorapp.domain.model.EstadoSolicitud
import cl.duoc.probadorapp.domain.model.Incidencia
import cl.duoc.probadorapp.domain.model.Movimiento
import cl.duoc.probadorapp.domain.model.ObjetoEncontrado
import cl.duoc.probadorapp.domain.model.SolicitudRefuerzo
import cl.duoc.probadorapp.domain.model.TipoIncidencia
import cl.duoc.probadorapp.domain.model.TipoMovimiento
import cl.duoc.probadorapp.domain.model.TipoObjeto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DtosYCalendarioTest {

    // ------------------------------------------------------------------ Conversión de DTO

    @Test
    fun losModelosVanYVuelvenSinPerderDatos() {
        val i = Incidencia("i1", "mujer-1", TipoIncidencia.OTRO, "Descripción de prueba", "content://f", "camila", 1L, false, 2L)
        assertEquals(i, i.aDto().aModelo())
        val o = ObjetoEncontrado("o1", "mujer-1", TipoObjeto.BOLSO, "Bolso", null, "oc1", 4, "camila", 1L, EstadoObjeto.DERIVADO, 3L, "ana")
        assertEquals(o, o.aDto().aModelo())
        val m = Movimiento("m1", "diego", null, "mujer", TipoMovimiento.SOLICITUD, 1L, "valentina")
        assertEquals(m, m.aDto().aModelo())
        val s = SolicitudRefuerzo("s1", "matias", "hombre", "mujer", EstadoSolicitud.ACEPTADA, 1L, 2L, "valentina", "camila", null)
        assertEquals(s, s.aDto().aModelo())
    }

    @Test
    fun unRegistroIncompletoODesconocidoSeDescarta() {
        assertNull(IncidenciaDto(id = "x").aModelo())
        assertNull(IncidenciaDto("x", "p", "INVENTADO", "d", null, "u", 1L).aModelo())
        assertNull(ObjetoDto(id = "x", probadorId = "p", tipo = "CELULAR").aModelo())
        assertNull(MovimientoDto(id = "x", usuarioUid = "u", tipo = "DIRECTO").aModelo())
        assertNull(SolicitudDto(id = "x", estado = "PENDIENTE").aModelo())
        // Valores por omisión cuando faltan campos opcionales
        val inc = IncidenciaDto("x", "p", "OTRO", null, null, "u", 1L).aModelo()!!
        assertTrue(inc.abierta)
        assertEquals("", inc.descripcion)
        val obj = ObjetoDto("x", "p", "OTRO", "d", registradoPor = "u", fecha = 1L, estado = null).aModelo()!!
        assertEquals(EstadoObjeto.GUARDADO, obj.estado)
    }

    @Test
    fun elFeriadoUsaElNombreLocal() {
        val f = FeriadoDto("2026-09-18", "Independencia Nacional", "Independence Day", "CL", true).aModelo()!!
        assertEquals("Independencia Nacional", f.nombre)
        assertEquals("Independence Day", f.nombreIngles)
        assertTrue(f.nacional)
        assertEquals("Christmas", FeriadoDto("2026-12-25", null, "Christmas").aModelo()!!.nombre)
        assertNull(FeriadoDto(date = null, localName = "x").aModelo())
        assertNull(FeriadoDto(date = "2026-01-01").aModelo())
    }

    // ------------------------------------------------------------------ Calendario

    @Test
    fun calculosDeFechas() {
        assertEquals(26, CalendarioFeriados.diasEntre("2026-11-29", "2026-12-25"))
        assertEquals(0, CalendarioFeriados.diasEntre("2026-12-25", "2026-12-25"))
        assertEquals(3, CalendarioFeriados.diasEntre("2026-12-30", "2027-01-02"))
        assertNull(CalendarioFeriados.diasEntre("no-es-fecha", "2026-12-25"))
        assertEquals("viernes 25 de diciembre", CalendarioFeriados.fechaLarga("2026-12-25"))
        assertEquals("mal", CalendarioFeriados.fechaLarga("mal"))
        assertEquals("Hoy", CalendarioFeriados.textoDias(0))
        assertEquals("Mañana", CalendarioFeriados.textoDias(1))
        assertEquals("En 5 días", CalendarioFeriados.textoDias(5))
        assertTrue(CalendarioFeriados.esFinDeSemanaLargo("2026-12-25")) // viernes
        assertFalse(CalendarioFeriados.esFinDeSemanaLargo("2026-12-08")) // martes
        assertFalse(CalendarioFeriados.esFinDeSemanaLargo("mal"))
    }
}
