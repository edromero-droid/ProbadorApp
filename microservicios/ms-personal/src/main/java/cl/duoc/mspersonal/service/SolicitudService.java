package cl.duoc.mspersonal.service;

import cl.duoc.mspersonal.exception.RecursoNoEncontradoException;
import cl.duoc.mspersonal.model.SolicitudRefuerzo;
import cl.duoc.mspersonal.repository.SolicitudRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class SolicitudService {

    private final SolicitudRepository repositorio;

    public SolicitudService(SolicitudRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<SolicitudRefuerzo> listar(String estado) {
        if (estado != null && !estado.isBlank()) return repositorio.findByEstadoOrderByCreadaDesc(estado);
        return repositorio.findAllByOrderByCreadaDesc();
    }

    public SolicitudRefuerzo buscar(String id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud " + id));
    }

    public SolicitudRefuerzo crear(SolicitudRefuerzo solicitud) {
        if (solicitud.getId() == null || solicitud.getId().isBlank()) solicitud.setId(UUID.randomUUID().toString());
        return repositorio.save(solicitud);
    }

    /** Reemplaza la solicitud (por ejemplo, al aceptarla o rechazarla); si no existía, la crea. */
    public SolicitudRefuerzo guardar(String id, SolicitudRefuerzo datos) {
        datos.setId(id);
        return repositorio.save(datos);
    }

    public void eliminar(String id) {
        if (!repositorio.existsById(id)) throw new RecursoNoEncontradoException("No existe la solicitud " + id);
        repositorio.deleteById(id);
    }
}
