package cl.puntoya.asignacion.service;

import cl.puntoya.asignacion.repo.AsignacionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class AsignacionService {
    private static final Logger log = LoggerFactory.getLogger(AsignacionService.class);

    private final AsignacionRepository repo;
    private final ObjectMapper mapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String ventasAsignadasTopic;

    public AsignacionService(AsignacionRepository repo, ObjectMapper mapper, KafkaTemplate<String, String> kafkaTemplate,
                             @Value("${app.kafka.topics.ventas-asignadas:ventas.asignadas}") String ventasAsignadasTopic) {
        this.repo = repo;
        this.mapper = mapper;
        this.kafkaTemplate = kafkaTemplate;
        this.ventasAsignadasTopic = ventasAsignadasTopic;
    }

    @KafkaListener(topics = "${app.kafka.topics.ventas-creadas:ventas.creadas}", groupId = "ms-asignacion")
    public void onVentaCreada(String message) throws Exception {
        JsonNode root = mapper.readTree(message);
        String eventId = text(root, "eventId");
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Mensaje sin eventId");
        }
        if (!repo.tryMarkProcessed(eventId)) {
            log.info("Evento duplicado ignorado en asignacion eventId={}", eventId);
            return;
        }

        long ventaId = root.path("ventaId").asLong();
        String area = (Math.abs(Long.valueOf(ventaId).hashCode()) % 2 == 0) ? "BODEGA" : "TIENDA";
        repo.saveAsignacion(Long.valueOf(ventaId), area, eventId);

        ObjectNode out = mapper.createObjectNode();
        out.put("eventId", java.util.UUID.randomUUID().toString());
        out.put("eventType", "VENTA_ASIGNADA");
        out.put("sourceEventId", eventId);
        out.put("ventaId", ventaId);
        out.put("areaAsignada", area);
        out.put("estado", "ASIGNADA");
        out.put("cancelada", root.path("cancelada").asBoolean(false));
        // carry-through useful data
        if (root.has("productoId")) out.put("productoId", root.path("productoId").asLong());
        if (root.has("tiendaId")) out.put("tiendaId", root.path("tiendaId").asLong());
        if (root.has("cantidad")) out.put("cantidad", root.path("cantidad").asInt());
        if (root.has("monto")) out.put("monto", root.path("monto").asDouble());

        String payload = mapper.writeValueAsString(out);
        kafkaTemplate.send(ventasAsignadasTopic, String.valueOf(ventaId), payload).get();
        log.info("Venta asignada ventaId={} area={} eventId={}", ventaId, area, eventId);
    }

    private String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }
}
