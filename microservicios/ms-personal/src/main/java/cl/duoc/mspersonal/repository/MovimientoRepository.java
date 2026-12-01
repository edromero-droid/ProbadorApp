package cl.duoc.mspersonal.repository;

import cl.duoc.mspersonal.model.Movimiento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoRepository extends JpaRepository<Movimiento, String> {

    List<Movimiento> findByUsuarioUidOrderByHoraDesc(String usuarioUid);

    List<Movimiento> findAllByOrderByHoraDesc();
}
