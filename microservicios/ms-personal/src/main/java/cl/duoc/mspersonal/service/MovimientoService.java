package cl.duoc.mspersonal.service;

import cl.duoc.mspersonal.exception.RecursoNoEncontradoException;
import cl.duoc.mspersonal.model.Movimiento;
import cl.duoc.mspersonal.repository.MovimientoRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class MovimientoService {

    private final MovimientoRepository repositorio;

    public MovimientoService(MovimientoRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<Movimiento> listar(String usuarioUid) {
        if (usuarioUid != null && !usuarioUid.isBlank()) return repositorio.findByUsuarioUidOrderByHoraDesc(usuarioUid);
        return repositorio.findAllByOrderByHoraDesc();
    }

    public Movimiento buscar(String id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el movimiento " + id));
    }

    public Movimiento crear(Movimiento movimiento) {
        if (movimiento.getId() == null || movimiento.getId().isBlank()) movimiento.setId(UUID.randomUUID().toString());
        return repositorio.save(movimiento);
    }

    /** Reemplaza el movimiento; si no existía, lo crea con ese id. */
    public Movimiento guardar(String id, Movimiento datos) {
        datos.setId(id);
        return repositorio.save(datos);
    }

    public void eliminar(String id) {
        if (!repositorio.existsById(id)) throw new RecursoNoEncontradoException("No existe el movimiento " + id);
        repositorio.deleteById(id);
    }
}
