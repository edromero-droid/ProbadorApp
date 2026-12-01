package cl.duoc.msincidencias.service;

import cl.duoc.msincidencias.exception.RecursoNoEncontradoException;
import cl.duoc.msincidencias.model.Incidencia;
import cl.duoc.msincidencias.repository.IncidenciaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class IncidenciaService {

    private final IncidenciaRepository repositorio;

    public IncidenciaService(IncidenciaRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Lista todas o filtra por probador o por estado (abierta/cerrada). */
    public List<Incidencia> listar(String probadorId, Boolean abierta) {
        if (probadorId != null && !probadorId.isBlank()) return repositorio.findByProbadorIdOrderByFechaDesc(probadorId);
        if (abierta != null) return repositorio.findByAbiertaOrderByFechaDesc(abierta);
        return repositorio.findAllByOrderByFechaDesc();
    }

    public Incidencia buscar(String id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la incidencia " + id));
    }

    public Incidencia crear(Incidencia incidencia) {
        if (incidencia.getId() == null || incidencia.getId().isBlank()) incidencia.setId(UUID.randomUUID().toString());
        if (incidencia.getAbierta() == null) incidencia.setAbierta(true);
        return repositorio.save(incidencia);
    }

    /** Reemplaza la incidencia; si no existía, la crea con ese id (la app sincroniza con PUT). */
    public Incidencia guardar(String id, Incidencia datos) {
        datos.setId(id);
        if (datos.getAbierta() == null) datos.setAbierta(true);
        return repositorio.save(datos);
    }

    public Incidencia cerrar(String id, long hora) {
        Incidencia incidencia = buscar(id);
        if (Boolean.TRUE.equals(incidencia.getAbierta())) {
            incidencia.setAbierta(false);
            incidencia.setCierre(hora);
            incidencia = repositorio.save(incidencia);
        }
        return incidencia;
    }

    public void eliminar(String id) {
        if (!repositorio.existsById(id)) throw new RecursoNoEncontradoException("No existe la incidencia " + id);
        repositorio.deleteById(id);
    }
}
