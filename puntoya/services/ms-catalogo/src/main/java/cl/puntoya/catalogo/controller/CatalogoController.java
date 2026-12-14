package cl.puntoya.catalogo.controller;

import cl.puntoya.catalogo.model.Producto;
import cl.puntoya.catalogo.model.Tienda;
import cl.puntoya.catalogo.repo.CatalogoRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
public class CatalogoController {
    private final CatalogoRepository repo;
    public CatalogoController(CatalogoRepository repo) { this.repo = repo; }

    @PostConstruct
    public void seed() {
        if (repo.countTiendas() == 0) {
            repo.saveTienda(new Tienda(null, "Tienda Centro", "Av. Principal 123"));
            repo.saveTienda(new Tienda(null, "Tienda Norte", "Calle Norte 456"));
        }
        if (repo.countProductos() == 0) {
            repo.saveProducto(new Producto(null, "Taladro", new BigDecimal("49990"), 20));
            repo.saveProducto(new Producto(null, "Pintura Blanca 1GL", new BigDecimal("12990"), 50));
        }
    }

    @GetMapping("/tiendas")
    public List<Tienda> tiendas() { return repo.findTiendas(); }

    @PostMapping("/tiendas")
    @ResponseStatus(HttpStatus.CREATED)
    public Tienda crearTienda(@RequestBody Tienda t) { return repo.saveTienda(t); }

    @GetMapping("/productos")
    public List<Producto> productos() { return repo.findProductos(); }

    @PostMapping("/productos")
    @ResponseStatus(HttpStatus.CREATED)
    public Producto crearProducto(@RequestBody Producto p) { return repo.saveProducto(p); }

    @GetMapping("/health")
    public Map<String, Object> health() { return Map.of("status","ok","service","ms-catalogo"); }
}
