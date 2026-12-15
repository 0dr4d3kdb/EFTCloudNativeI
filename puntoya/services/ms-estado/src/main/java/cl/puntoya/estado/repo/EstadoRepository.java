package cl.puntoya.estado.repo;

import cl.puntoya.estado.model.VentaEstado;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class EstadoRepository {
    private final JdbcTemplate jdbc;
    public EstadoRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean tryMarkProcessed(String eventId) {
        try {
            jdbc.update("INSERT INTO processed_events_estado(event_id) VALUES (?)", eventId);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public void upsertEstado(Long ventaId, String estado, String areaAsignada, Boolean cancelada, String eventId, String payload) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM venta_estado WHERE venta_id = ?", Integer.class, ventaId);
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        if (count != null && count.intValue() > 0) {
            jdbc.update("UPDATE venta_estado SET estado=?, area_asignada=COALESCE(?, area_asignada), cancelada=?, last_event_id=?, updated_at=?, payload=? WHERE venta_id=?",
                    estado, areaAsignada, Boolean.TRUE.equals(cancelada), eventId, now, payload, ventaId);
        } else {
            jdbc.update("INSERT INTO venta_estado(venta_id, estado, area_asignada, cancelada, last_event_id, updated_at, payload) VALUES (?,?,?,?,?,?,?)",
                    ventaId, estado, areaAsignada, Boolean.TRUE.equals(cancelada), eventId, now, payload);
        }
    }

    public List<VentaEstado> findAll() {
        return jdbc.query("SELECT venta_id,estado,area_asignada,cancelada,last_event_id,updated_at,payload FROM venta_estado ORDER BY venta_id DESC",
                (rs, rn) -> map(rs));
    }

    public VentaEstado findByVentaId(Long ventaId) {
        List<VentaEstado> list = jdbc.query("SELECT venta_id,estado,area_asignada,cancelada,last_event_id,updated_at,payload FROM venta_estado WHERE venta_id=?",
                (rs, rn) -> map(rs), ventaId);
        return list.isEmpty() ? null : list.get(0);
    }

    private VentaEstado map(java.sql.ResultSet rs) throws java.sql.SQLException {
        VentaEstado v = new VentaEstado();
        v.setVentaId(rs.getLong("venta_id"));
        v.setEstado(rs.getString("estado"));
        v.setAreaAsignada(rs.getString("area_asignada"));
        v.setCancelada(rs.getBoolean("cancelada"));
        v.setLastEventId(rs.getString("last_event_id"));
        Timestamp ts = rs.getTimestamp("updated_at");
        v.setUpdatedAt(ts != null ? ts.toLocalDateTime() : null);
        v.setPayload(rs.getString("payload"));
        return v;
    }
}
