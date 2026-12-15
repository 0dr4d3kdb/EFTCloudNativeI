package cl.puntoya.finalizacion.repo;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FinalizacionRepository {
    private final JdbcTemplate jdbc;
    public FinalizacionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean tryMarkProcessed(String eventId) {
        try {
            jdbc.update("INSERT INTO processed_events_finalizacion(event_id) VALUES (?)", eventId);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public void save(Long ventaId, String resultado, String eventId) {
        jdbc.update("INSERT INTO finalizaciones(venta_id, resultado, event_id) VALUES (?,?,?)", ventaId, resultado, eventId);
    }
}
