package cl.puntoya.ventas.service;

import cl.puntoya.ventas.model.OutboxEvent;
import cl.puntoya.ventas.model.Venta;
import cl.puntoya.ventas.repo.VentaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class VentaService {
    private final VentaRepository repo;
    private final ObjectMapper objectMapper;
    private final String ventasCreadasTopic;

    public VentaService(VentaRepository repo, ObjectMapper objectMapper,
                        @Value("${app.kafka.topics.ventas-creadas:ventas.creadas}") String ventasCreadasTopic) {
        this.repo = repo;
        this.objectMapper = objectMapper;
        this.ventasCreadasTopic = ventasCreadasTopic;
    }

    @Transactional
    public Map<String, Object> crearVenta(Venta request) {
        if (request.getProductoId() == null || request.getTiendaId() == null || request.getCantidad() == null || request.getMonto() == null) {
            throw new IllegalArgumentException("productoId, tiendaId, cantidad y monto son obligatorios");
        }
        if (request.getCantidad().intValue() <= 0) {
            throw new IllegalArgumentException("cantidad debe ser > 0");
        }
        Venta v = new Venta();
        v.setProductoId(request.getProductoId());
        v.setTiendaId(request.getTiendaId());
        v.setCantidad(request.getCantidad());
        v.setMonto(request.getMonto());
        v.setCancelada(Boolean.TRUE.equals(request.getCancelada()));
        v.setEstado("CREADA");
        v.setCreatedAt(LocalDateTime.now());

        Long ventaId = repo.insertVenta(v);
        String eventId = UUID.randomUUID().toString();

        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("eventId", eventId);
        payload.put("eventType", "VENTA_CREADA");
        payload.put("ventaId", ventaId);
        payload.put("productoId", v.getProductoId());
        payload.put("tiendaId", v.getTiendaId());
        payload.put("cantidad", v.getCantidad());
        payload.put("monto", v.getMonto());
        payload.put("cancelada", Boolean.TRUE.equals(v.getCancelada()));
        payload.put("estado", "CREADA");
        payload.put("createdAt", v.getCreatedAt().toString());

        OutboxEvent out = new OutboxEvent();
        out.setEventId(eventId);
        out.setAggregateType("VENTA");
        out.setAggregateId(String.valueOf(ventaId));
        out.setEventType("VENTA_CREADA");
        out.setTopic(ventasCreadasTopic);
        out.setStatus("PENDIENTE");
        try {
            out.setPayload(objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            throw new RuntimeException("No se pudo serializar payload outbox", e);
        }
        repo.insertOutbox(out);

        Map<String, Object> response = new HashMap<String, Object>();
        response.put("ventaId", ventaId);
        response.put("eventId", eventId);
        response.put("estado", "CREADA");
        response.put("message", "Venta creada y evento en outbox");
        return response;
    }
}
