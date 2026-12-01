package cl.duoc.mspersonal.controller;

import cl.duoc.mspersonal.model.Movimiento;
import cl.duoc.mspersonal.service.MovimientoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movimientos")
public class MovimientoController {

    private final MovimientoService servicio;

    public MovimientoController(MovimientoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<Movimiento> listar(@RequestParam(required = false) String usuarioUid) {
        return servicio.listar(usuarioUid);
    }

    @GetMapping("/{id}")
    public Movimiento buscar(@PathVariable String id) {
        return servicio.buscar(id);
    }

    @PostMapping
    public ResponseEntity<Movimiento> crear(@Valid @RequestBody Movimiento movimiento) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(movimiento));
    }

    @PutMapping("/{id}")
    public Movimiento guardar(@PathVariable String id, @Valid @RequestBody Movimiento movimiento) {
        return servicio.guardar(id, movimiento);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
