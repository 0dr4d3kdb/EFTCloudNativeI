package cl.puntoya.estado.service;

import cl.puntoya.estado.repo.EstadoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class EstadoService {
    private static final Logger log = LoggerFactory.getLogger(EstadoService.class);

    private final EstadoRepository repo;
    private final ObjectMapper mapper;

    public EstadoService(EstadoRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "${app.kafka.topics.ventas-creadas:ventas.creadas}", groupId = "ms-estado")
    public void onCreada(String message) throws Exception { process(message, "CREADA"); }

    @KafkaListener(topics = "${app.kafka.topics.ventas-asignadas:ventas.asignadas}", groupId = "ms-estado")
    public void onAsignada(String message) throws Exception { process(message, "ASIGNADA"); }

    @KafkaListener(topics = "${app.kafka.topics.ventas-finalizadas:ventas.finalizadas}", groupId = "ms-estado")
    public void onFinalizada(String message) throws Exception { process(message, "FINALIZADA"); }

    @KafkaListener(topics = "${app.kafka.topics.ventas-canceladas:ventas.canceladas}", groupId = "ms-estado")
    public void onCancelada(String message) throws Exception { process(message, "CANCELADA"); }

    private void process(String message, String fallbackEstado) throws Exception {
        JsonNode root = mapper.readTree(message);
        String eventId = root.hasNonNull("eventId") ? root.get("eventId").asText() : null;
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Mensaje sin eventId");
        }
        if (!repo.tryMarkProcessed(eventId)) {
            log.info("Evento duplicado ignorado en estado eventId={}", eventId);
            return;
        }

        long ventaId = root.path("ventaId").asLong();
        String estado = root.hasNonNull("estado") ? root.get("estado").asText() : fallbackEstado;
        String area = root.hasNonNull("areaAsignada") ? root.get("areaAsignada").asText() : null;
        Boolean cancelada = root.has("cancelada") ? Boolean.valueOf(root.path("cancelada").asBoolean(false)) : Boolean.FALSE;
        repo.upsertEstado(Long.valueOf(ventaId), estado, area, cancelada, eventId, message);
        log.info("Estado actualizado ventaId={} estado={} eventId={}", ventaId, estado, eventId);
    }
}
