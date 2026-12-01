package cl.duoc.msincidencias.controller;

import cl.duoc.msincidencias.model.ObjetoEncontrado;
import cl.duoc.msincidencias.service.ObjetoService;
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
@RequestMapping("/api/objetos")
public class ObjetoController {

    private final ObjetoService servicio;

    public ObjetoController(ObjetoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<ObjetoEncontrado> listar(@RequestParam(required = false) String estado) {
        return servicio.listar(estado);
    }

    @GetMapping("/{id}")
    public ObjetoEncontrado buscar(@PathVariable String id) {
        return servicio.buscar(id);
    }

    @PostMapping
    public ResponseEntity<ObjetoEncontrado> crear(@Valid @RequestBody ObjetoEncontrado objeto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(objeto));
    }

    @PutMapping("/{id}")
    public ObjetoEncontrado guardar(@PathVariable String id, @Valid @RequestBody ObjetoEncontrado objeto) {
        return servicio.guardar(id, objeto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
