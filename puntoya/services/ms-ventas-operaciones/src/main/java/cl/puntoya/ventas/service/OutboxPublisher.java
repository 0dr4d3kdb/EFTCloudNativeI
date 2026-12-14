package cl.puntoya.ventas.service;

import cl.puntoya.ventas.model.OutboxEvent;
import cl.puntoya.ventas.repo.VentaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final VentaRepository repo;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisher(VentaRepository repo, KafkaTemplate<String, String> kafkaTemplate) {
        this.repo = repo;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${app.outbox.publish-interval-ms:2000}")
    public void publishPending() {
        List<OutboxEvent> pending;
        try {
            pending = repo.findPendingOutbox(20);
        } catch (Exception e) {
            log.warn("No se pudo leer outbox (¿DB no lista?): {}", e.getMessage());
            return;
        }
        for (OutboxEvent event : pending) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getAggregateId(), event.getPayload()).get();
                repo.markOutboxPublished(event.getId());
                log.info("Outbox publicado eventId={} topic={} ventaId={}", event.getEventId(), event.getTopic(), event.getAggregateId());
            } catch (Exception e) {
                log.error("Error publicando outbox id={} eventId={}: {}", event.getId(), event.getEventId(), e.getMessage());
                // se reintentará en el próximo ciclo
            }
        }
    }
}
