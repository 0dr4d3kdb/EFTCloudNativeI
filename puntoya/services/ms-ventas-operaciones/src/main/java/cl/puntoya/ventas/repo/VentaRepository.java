package cl.puntoya.ventas.repo;

import cl.puntoya.ventas.model.OutboxEvent;
import cl.puntoya.ventas.model.Venta;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class VentaRepository {
    private final JdbcTemplate jdbc;

    public VentaRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Long insertVenta(Venta v) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO ventas(producto_id, tienda_id, cantidad, monto, estado, cancelada, created_at) VALUES (?,?,?,?,?,?,?)",
                    new String[]{"id"});
            ps.setLong(1, v.getProductoId());
            ps.setLong(2, v.getTiendaId());
            ps.setInt(3, v.getCantidad());
            ps.setBigDecimal(4, v.getMonto());
            ps.setString(5, v.getEstado());
            ps.setBoolean(6, Boolean.TRUE.equals(v.getCancelada()));
            ps.setTimestamp(7, Timestamp.valueOf(v.getCreatedAt() != null ? v.getCreatedAt() : LocalDateTime.now()));
            return ps;
        }, kh);
        java.util.Map<String, Object> keys = kh.getKeys();
        if (keys != null && keys.get("id") instanceof Number) {
            return ((Number) keys.get("id")).longValue();
        }
        try {
            Number key = kh.getKey();
            if (key != null) return key.longValue();
        } catch (Exception ignored) {
            // Postgres may return multiple generated columns; fall back below
        }
        return jdbc.queryForObject("SELECT MAX(id) FROM ventas", Long.class);
    }

    public void insertOutbox(OutboxEvent e) {
        jdbc.update("INSERT INTO outbox(event_id, aggregate_type, aggregate_id, event_type, topic, payload, status, created_at) VALUES (?,?,?,?,?,?,?,?)",
                e.getEventId(), e.getAggregateType(), e.getAggregateId(), e.getEventType(), e.getTopic(), e.getPayload(), e.getStatus(),
                Timestamp.valueOf(LocalDateTime.now()));
    }

    public List<OutboxEvent> findPendingOutbox(int limit) {
        return jdbc.query("SELECT id,event_id,aggregate_type,aggregate_id,event_type,topic,payload,status FROM outbox WHERE status='PENDIENTE' ORDER BY id ASC LIMIT ?",
                (rs, rn) -> {
                    OutboxEvent e = new OutboxEvent();
                    e.setId(rs.getLong("id"));
                    e.setEventId(rs.getString("event_id"));
                    e.setAggregateType(rs.getString("aggregate_type"));
                    e.setAggregateId(rs.getString("aggregate_id"));
                    e.setEventType(rs.getString("event_type"));
                    e.setTopic(rs.getString("topic"));
                    e.setPayload(rs.getString("payload"));
                    e.setStatus(rs.getString("status"));
                    return e;
                }, limit);
    }

    public void markOutboxPublished(Long id) {
        jdbc.update("UPDATE outbox SET status='PUBLICADO', published_at=? WHERE id=?", Timestamp.valueOf(LocalDateTime.now()), id);
    }

    public List<Venta> findAllVentas() {
        return jdbc.query("SELECT id,producto_id,tienda_id,cantidad,monto,estado,cancelada,created_at FROM ventas ORDER BY id DESC",
                (rs, rn) -> {
                    Venta v = new Venta();
                    v.setId(rs.getLong("id"));
                    v.setProductoId(rs.getLong("producto_id"));
                    v.setTiendaId(rs.getLong("tienda_id"));
                    v.setCantidad(rs.getInt("cantidad"));
                    v.setMonto(rs.getBigDecimal("monto"));
                    v.setEstado(rs.getString("estado"));
                    v.setCancelada(rs.getBoolean("cancelada"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    v.setCreatedAt(ts != null ? ts.toLocalDateTime() : null);
                    return v;
                });
    }
}
