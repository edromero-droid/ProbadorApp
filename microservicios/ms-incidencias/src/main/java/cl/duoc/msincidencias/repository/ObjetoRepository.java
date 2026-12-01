package cl.duoc.msincidencias.repository;

import cl.duoc.msincidencias.model.ObjetoEncontrado;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObjetoRepository extends JpaRepository<ObjetoEncontrado, String> {

    List<ObjetoEncontrado> findByEstadoOrderByFechaDesc(String estado);

    List<ObjetoEncontrado> findAllByOrderByFechaDesc();
}
