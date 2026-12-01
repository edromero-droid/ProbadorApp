package cl.duoc.mspersonal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mspersonal.exception.RecursoNoEncontradoException;
import cl.duoc.mspersonal.model.SolicitudRefuerzo;
import cl.duoc.mspersonal.repository.SolicitudRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SolicitudServiceTest {

    @Mock
    private SolicitudRepository repositorio;

    @InjectMocks
    private SolicitudService servicio;

    private SolicitudRefuerzo solicitud(String id, String estado) {
        SolicitudRefuerzo s = new SolicitudRefuerzo();
        s.setId(id);
        s.setSolicitanteUid("matias");
        s.setDepartamentoOrigen("hombre");
        s.setDepartamentoPedido("mujer");
        s.setEstado(estado);
        s.setCreada(1_000L);
        return s;
    }

    @Test
    void crearAsignaIdSiNoViene() {
        when(repositorio.save(any(SolicitudRefuerzo.class))).thenAnswer(inv -> inv.getArgument(0));
        assertNotNull(servicio.crear(solicitud(null, "PENDIENTE")).getId());
    }

    @Test
    void listarFiltraPorEstado() {
        when(repositorio.findByEstadoOrderByCreadaDesc("PENDIENTE")).thenReturn(List.of(solicitud("a", "PENDIENTE")));
        assertEquals(1, servicio.listar("PENDIENTE").size());
    }

    @Test
    void guardarUsaElIdDeLaRuta() {
        when(repositorio.save(any(SolicitudRefuerzo.class))).thenAnswer(inv -> inv.getArgument(0));
        SolicitudRefuerzo aceptada = servicio.guardar("ruta", solicitud("otro", "ACEPTADA"));
        assertEquals("ruta", aceptada.getId());
        assertEquals("ACEPTADA", aceptada.getEstado());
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
