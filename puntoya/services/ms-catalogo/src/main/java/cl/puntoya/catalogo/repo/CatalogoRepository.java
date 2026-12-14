package cl.puntoya.catalogo.repo;

import cl.puntoya.catalogo.model.Producto;
import cl.puntoya.catalogo.model.Tienda;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CatalogoRepository {
    private final JdbcTemplate jdbc;

    public CatalogoRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Tienda> findTiendas() {
        return jdbc.query("SELECT id,nombre,direccion FROM tiendas ORDER BY id",
                (rs, rn) -> new Tienda(rs.getLong("id"), rs.getString("nombre"), rs.getString("direccion")));
    }
    public List<Producto> findProductos() {
        return jdbc.query("SELECT id,nombre,precio,stock FROM productos ORDER BY id",
                (rs, rn) -> new Producto(rs.getLong("id"), rs.getString("nombre"), rs.getBigDecimal("precio"), rs.getInt("stock")));
    }
    public int countTiendas() { Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM tiendas", Integer.class); return c==null?0:c; }
    public int countProductos() { Integer c = jdbc.queryForObject("SELECT COUNT(*) FROM productos", Integer.class); return c==null?0:c; }

    public Tienda saveTienda(Tienda t) {
        jdbc.update("INSERT INTO tiendas(nombre,direccion) VALUES (?,?)", t.getNombre(), t.getDireccion());
        Long id = jdbc.queryForObject("SELECT MAX(id) FROM tiendas WHERE nombre = ?", Long.class, t.getNombre());
        t.setId(id); return t;
    }
    public Producto saveProducto(Producto p) {
        jdbc.update("INSERT INTO productos(nombre,precio,stock) VALUES (?,?,?)", p.getNombre(), p.getPrecio(), p.getStock());
        Long id = jdbc.queryForObject("SELECT MAX(id) FROM productos WHERE nombre = ?", Long.class, p.getNombre());
        p.setId(id); return p;
    }
}
