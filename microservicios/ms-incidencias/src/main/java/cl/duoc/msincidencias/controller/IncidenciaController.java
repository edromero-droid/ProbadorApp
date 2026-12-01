package cl.duoc.msincidencias.controller;

import cl.duoc.msincidencias.model.Incidencia;
import cl.duoc.msincidencias.service.IncidenciaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/incidencias")
public class IncidenciaController {

    private final IncidenciaService servicio;

    public IncidenciaController(IncidenciaService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<Incidencia> listar(@RequestParam(required = false) String probadorId,
                                   @RequestParam(required = false) Boolean abierta) {
        return servicio.listar(probadorId, abierta);
    }

    @GetMapping("/{id}")
    public Incidencia buscar(@PathVariable String id) {
        return servicio.buscar(id);
    }

    @PostMapping
    public ResponseEntity<Incidencia> crear(@Valid @RequestBody Incidencia incidencia) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(incidencia));
    }

    @PutMapping("/{id}")
    public Incidencia guardar(@PathVariable String id, @Valid @RequestBody Incidencia incidencia) {
        return servicio.guardar(id, incidencia);
    }

    @PatchMapping("/{id}/cerrar")
    public Incidencia cerrar(@PathVariable String id) {
        return servicio.cerrar(id, System.currentTimeMillis());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
