package cl.duoc.mspersonal.repository;

import cl.duoc.mspersonal.model.SolicitudRefuerzo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudRepository extends JpaRepository<SolicitudRefuerzo, String> {

    List<SolicitudRefuerzo> findByEstadoOrderByCreadaDesc(String estado);

    List<SolicitudRefuerzo> findAllByOrderByCreadaDesc();
}
