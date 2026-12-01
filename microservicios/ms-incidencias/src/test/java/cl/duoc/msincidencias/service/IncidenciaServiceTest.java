package cl.duoc.msincidencias.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.msincidencias.exception.RecursoNoEncontradoException;
import cl.duoc.msincidencias.model.Incidencia;
import cl.duoc.msincidencias.repository.IncidenciaRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IncidenciaServiceTest {

    @Mock
    private IncidenciaRepository repositorio;

    @InjectMocks
    private IncidenciaService servicio;

    private Incidencia incidencia(String id, boolean abierta) {
        Incidencia i = new Incidencia();
        i.setId(id);
        i.setProbadorId("mujer-1");
        i.setTipo("PROBADOR_SUCIO");
        i.setDescripcion("Hay restos de papel en el piso");
        i.setUsuarioUid("camila");
        i.setFecha(1_000L);
        i.setAbierta(abierta);
        return i;
    }

    @Test
    void crearAsignaIdSiNoViene() {
        when(repositorio.save(any(Incidencia.class))).thenAnswer(inv -> inv.getArgument(0));
        Incidencia creada = servicio.crear(incidencia(null, true));
        assertNotNull(creada.getId());
        assertEquals(36, creada.getId().length());
    }

    @Test
    void listarFiltraPorProbador() {
        when(repositorio.findByProbadorIdOrderByFechaDesc("mujer-1")).thenReturn(List.of(incidencia("a", true)));
        assertEquals(1, servicio.listar("mujer-1", null).size());
    }

    @Test
    void listarFiltraPorEstado() {
        when(repositorio.findByAbiertaOrderByFechaDesc(false)).thenReturn(List.of());
        assertEquals(0, servicio.listar(null, false).size());
    }

    @Test
    void cerrarMarcaLaHoraDeCierre() {
        when(repositorio.findById("a")).thenReturn(Optional.of(incidencia("a", true)));
        when(repositorio.save(any(Incidencia.class))).thenAnswer(inv -> inv.getArgument(0));
        Incidencia cerrada = servicio.cerrar("a", 5_000L);
        assertFalse(cerrada.getAbierta());
        assertEquals(5_000L, cerrada.getCierre());
    }

    @Test
    void buscarInexistenteLanzaError() {
        when(repositorio.findById("x")).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.buscar("x"));
    }

    @Test
    void eliminarInexistenteNoBorra() {
        when(repositorio.existsById("x")).thenReturn(false);
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.eliminar("x"));
        verify(repositorio, never()).deleteById("x");
    }
}
