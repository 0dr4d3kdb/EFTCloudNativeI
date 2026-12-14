package cl.puntoya.finalizacion.service;

import cl.puntoya.finalizacion.repo.FinalizacionRepository;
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
public class FinalizacionService {
    private static final Logger log = LoggerFactory.getLogger(FinalizacionService.class);

    private final FinalizacionRepository repo;
    private final ObjectMapper mapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String finalizadasTopic;
    private final String canceladasTopic;

    public FinalizacionService(FinalizacionRepository repo,
                               ObjectMapper mapper,
                               KafkaTemplate<String, String> kafkaTemplate,
                               @Value("${app.kafka.topics.ventas-finalizadas:ventas.finalizadas}") String finalizadasTopic,
                               @Value("${app.kafka.topics.ventas-canceladas:ventas.canceladas}") String canceladasTopic) {
        this.repo = repo;
        this.mapper = mapper;
        this.kafkaTemplate = kafkaTemplate;
        this.finalizadasTopic = finalizadasTopic;
        this.canceladasTopic = canceladasTopic;
    }

    @KafkaListener(topics = "${app.kafka.topics.ventas-asignadas:ventas.asignadas}", groupId = "ms-finalizacion")
    public void onVentaAsignada(String message) throws Exception {
        JsonNode root = mapper.readTree(message);
        String eventId = root.hasNonNull("eventId") ? root.get("eventId").asText() : null;
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Mensaje sin eventId");
        }
        if (!repo.tryMarkProcessed(eventId)) {
            log.info("Evento duplicado ignorado en finalizacion eventId={}", eventId);
            return;
        }

        long ventaId = root.path("ventaId").asLong();
        boolean cancelada = root.path("cancelada").asBoolean(false);
        String resultado = cancelada ? "CANCELADA" : "FINALIZADA";
        String topic = cancelada ? canceladasTopic : finalizadasTopic;
        String eventType = cancelada ? "VENTA_CANCELADA" : "VENTA_FINALIZADA";

        repo.save(Long.valueOf(ventaId), resultado, eventId);

        ObjectNode out = mapper.createObjectNode();
        out.put("eventId", java.util.UUID.randomUUID().toString());
        out.put("eventType", eventType);
        out.put("sourceEventId", eventId);
        out.put("ventaId", ventaId);
        out.put("estado", resultado);
        out.put("cancelada", cancelada);
        if (root.has("areaAsignada")) out.put("areaAsignada", root.get("areaAsignada").asText());
        if (root.has("productoId")) out.put("productoId", root.path("productoId").asLong());
        if (root.has("tiendaId")) out.put("tiendaId", root.path("tiendaId").asLong());
        if (root.has("cantidad")) out.put("cantidad", root.path("cantidad").asInt());
        if (root.has("monto")) out.put("monto", root.path("monto").asDouble());

        String payload = mapper.writeValueAsString(out);
        kafkaTemplate.send(topic, String.valueOf(ventaId), payload).get();
        log.info("Venta {} ventaId={} eventId={}", resultado.toLowerCase(), ventaId, eventId);
    }
}
