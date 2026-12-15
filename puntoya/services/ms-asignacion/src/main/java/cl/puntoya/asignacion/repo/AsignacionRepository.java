package cl.puntoya.asignacion.repo;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AsignacionRepository {
    private final JdbcTemplate jdbc;
    public AsignacionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean tryMarkProcessed(String eventId) {
        try {
            jdbc.update("INSERT INTO processed_events_asignacion(event_id) VALUES (?)", eventId);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public void saveAsignacion(Long ventaId, String area, String eventId) {
        jdbc.update("INSERT INTO asignaciones(venta_id, area, event_id) VALUES (?,?,?)", ventaId, area, eventId);
    }
}
