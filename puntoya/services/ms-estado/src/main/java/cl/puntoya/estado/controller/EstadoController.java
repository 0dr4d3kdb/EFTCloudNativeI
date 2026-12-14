package cl.puntoya.estado.controller;

import cl.puntoya.estado.model.VentaEstado;
import cl.puntoya.estado.repo.EstadoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class EstadoController {
    private final EstadoRepository repo;
    public EstadoController(EstadoRepository repo) { this.repo = repo; }

    @GetMapping("/estado")
    public List<VentaEstado> all() {
        return repo.findAll();
    }

    @GetMapping("/estado/{ventaId}")
    public ResponseEntity<?> byId(@PathVariable("ventaId") Long ventaId) {
        VentaEstado v = repo.findByVentaId(ventaId);
        if (v == null) {
            return ResponseEntity.status(404).body(Map.of("error", "not_found", "message", "Venta no encontrada"));
        }
        return ResponseEntity.ok(v);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "service", "ms-estado");
    }
}
