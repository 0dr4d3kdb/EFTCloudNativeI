package cl.puntoya.usuarios.controller;

import cl.puntoya.usuarios.model.Usuario;
import cl.puntoya.usuarios.repo.UsuarioRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class UsuarioController {
    private final UsuarioRepository repo;

    public UsuarioController(UsuarioRepository repo) {
        this.repo = repo;
    }

    @PostConstruct
    public void seed() {
        if (repo.count() == 0) {
            repo.save(new Usuario(null, "admin", "Administrador", "ADMIN"));
            repo.save(new Usuario(null, "tienda", "Usuario Tienda", "TIENDA"));
            repo.save(new Usuario(null, "bodega", "Usuario Bodega", "BODEGA"));
            repo.save(new Usuario(null, "ventas", "Usuario Ventas", "VENTAS"));
        }
    }

    @GetMapping("/usuarios")
    public List<Usuario> list() {
        return repo.findAll();
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public Usuario create(@RequestBody Usuario usuario) {
        return repo.save(usuario);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "service", "ms-usuarios");
    }
}
