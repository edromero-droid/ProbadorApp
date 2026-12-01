package cl.duoc.msincidencias.repository;

import cl.duoc.msincidencias.model.Incidencia;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidenciaRepository extends JpaRepository<Incidencia, String> {

    List<Incidencia> findByProbadorIdOrderByFechaDesc(String probadorId);

    List<Incidencia> findByAbiertaOrderByFechaDesc(Boolean abierta);

    List<Incidencia> findAllByOrderByFechaDesc();
}
