package cl.duoc.msincidencias.service;

import cl.duoc.msincidencias.exception.RecursoNoEncontradoException;
import cl.duoc.msincidencias.model.ObjetoEncontrado;
import cl.duoc.msincidencias.repository.ObjetoRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ObjetoService {

    private final ObjetoRepository repositorio;

    public ObjetoService(ObjetoRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<ObjetoEncontrado> listar(String estado) {
        if (estado != null && !estado.isBlank()) return repositorio.findByEstadoOrderByFechaDesc(estado);
        return repositorio.findAllByOrderByFechaDesc();
    }

    public ObjetoEncontrado buscar(String id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el objeto " + id));
    }

    public ObjetoEncontrado crear(ObjetoEncontrado objeto) {
        if (objeto.getId() == null || objeto.getId().isBlank()) objeto.setId(UUID.randomUUID().toString());
        if (objeto.getEstado() == null) objeto.setEstado("GUARDADO");
        return repositorio.save(objeto);
    }

    /** Reemplaza el objeto; si no existía, lo crea con ese id. */
    public ObjetoEncontrado guardar(String id, ObjetoEncontrado datos) {
        datos.setId(id);
        if (datos.getEstado() == null) datos.setEstado("GUARDADO");
        return repositorio.save(datos);
    }

    public void eliminar(String id) {
        if (!repositorio.existsById(id)) throw new RecursoNoEncontradoException("No existe el objeto " + id);
        repositorio.deleteById(id);
    }
}
