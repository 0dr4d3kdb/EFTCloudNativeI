package cl.puntoya.usuarios.repo;

import cl.puntoya.usuarios.model.Usuario;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class UsuarioRepository {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<Usuario> mapper = (rs, rn) -> new Usuario(
            rs.getLong("id"),
            rs.getString("username"),
            rs.getString("nombre"),
            rs.getString("rol")
    );

    public UsuarioRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Usuario> findAll() {
        return jdbcTemplate.query("SELECT id, username, nombre, rol FROM usuarios ORDER BY id", mapper);
    }

    public int count() {
        Integer c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class);
        return c == null ? 0 : c.intValue();
    }

    public Usuario save(Usuario u) {
        jdbcTemplate.update("INSERT INTO usuarios(username, nombre, rol) VALUES (?,?,?)",
                u.getUsername(), u.getNombre(), u.getRol());
        Long id = jdbcTemplate.queryForObject("SELECT MAX(id) FROM usuarios WHERE username = ?", Long.class, u.getUsername());
        u.setId(id);
        return u;
    }
}
