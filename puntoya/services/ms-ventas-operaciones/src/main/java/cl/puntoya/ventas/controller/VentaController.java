package cl.puntoya.ventas.controller;

import cl.puntoya.ventas.model.Venta;
import cl.puntoya.ventas.repo.VentaRepository;
import cl.puntoya.ventas.service.VentaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class VentaController {
    private final VentaService ventaService;
    private final VentaRepository ventaRepository;

    public VentaController(VentaService ventaService, VentaRepository ventaRepository) {
        this.ventaService = ventaService;
        this.ventaRepository = ventaRepository;
    }

    @PostMapping("/ventas")
    public ResponseEntity<?> crear(@RequestBody Venta request) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(ventaService.crearVenta(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "bad_request", "message", e.getMessage()));
        }
    }

    @GetMapping("/ventas")
    public Object listar() {
        return ventaRepository.findAllVentas();
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "service", "ms-ventas-operaciones");
    }
}
