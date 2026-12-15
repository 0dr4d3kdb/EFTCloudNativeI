package cl.puntoya.ventas.service;

import cl.puntoya.ventas.model.Venta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Productor automatico de ventas (demo/carga).
 * Crea ventas por el mismo camino que POST /ventas (venta + outbox en una transaccion),
 * de modo que cada venta generada recorre el flujo completo:
 * ventas.creadas -> ms-asignacion -> ventas.asignadas -> ms-finalizacion -> ventas.finalizadas|canceladas -> ms-estado.
 *
 * Ademas, con probabilidad app.generator.poison-ratio publica directamente en ventas.creadas un
 * mensaje defectuoso (sin eventId o JSON invalido). Los consumidores (ms-asignacion, ms-estado)
 * lo reintentan 2 veces y lo envian a ventas.dlq (una entrada por grupo consumidor).
 *
 * Se activa con app.generator.enabled=true (env VENTAS_GENERATOR_ENABLED).
 */
@Component
@ConditionalOnProperty(prefix = "app.generator", name = "enabled", havingValue = "true")
public class VentaGenerator {
    private static final Logger log = LoggerFactory.getLogger(VentaGenerator.class);

    private final VentaService ventaService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String ventasCreadasTopic;
    private final double poisonRatio;
    private final int maxProductoId;
    private final int maxTiendaId;
    private final double cancelRatio;

    public VentaGenerator(VentaService ventaService,
                          KafkaTemplate<String, String> kafkaTemplate,
                          @Value("${app.kafka.topics.ventas-creadas:ventas.creadas}") String ventasCreadasTopic,
                          @Value("${app.generator.poison-ratio:0.1}") double poisonRatio,
                          @Value("${app.generator.max-producto-id:5}") int maxProductoId,
                          @Value("${app.generator.max-tienda-id:3}") int maxTiendaId,
                          @Value("${app.generator.cancel-ratio:0.2}") double cancelRatio) {
        this.ventaService = ventaService;
        this.kafkaTemplate = kafkaTemplate;
        this.ventasCreadasTopic = ventasCreadasTopic;
        this.poisonRatio = poisonRatio;
        this.maxProductoId = Math.max(1, maxProductoId);
        this.maxTiendaId = Math.max(1, maxTiendaId);
        this.cancelRatio = cancelRatio;
        log.info("Generador automatico de ventas ACTIVO (productos 1..{}, tiendas 1..{}, cancelacion {}%, DLQ {}%)",
                this.maxProductoId, this.maxTiendaId, Math.round(cancelRatio * 100), Math.round(poisonRatio * 100));
    }

    @Scheduled(initialDelayString = "${app.generator.initial-delay-ms:30000}",
               fixedDelayString = "${app.generator.interval-ms:10000}")
    public void generar() {
        try {
            if (ThreadLocalRandom.current().nextDouble() < poisonRatio) {
                String poison = mensajeDefectuoso();
                kafkaTemplate.send(ventasCreadasTopic, "poison", poison).get();
                log.info("Mensaje defectuoso publicado en {} (destino esperado: ventas.dlq): {}", ventasCreadasTopic, poison);
                return;
            }
            Map<String, Object> res = ventaService.crearVenta(nuevaVentaAleatoria());
            log.info("Venta automatica creada ventaId={} eventId={}", res.get("ventaId"), res.get("eventId"));
        } catch (Exception e) {
            // No se propaga: el siguiente ciclo vuelve a intentar.
            log.warn("No se pudo generar venta automatica: {}", e.getMessage());
        }
    }

    /** Mensajes que los consumidores no pueden procesar: sin eventId o JSON malformado. */
    String mensajeDefectuoso() {
        long ts = System.currentTimeMillis();
        if (ThreadLocalRandom.current().nextBoolean()) {
            return "{\"eventType\":\"VENTA_CREADA\",\"ventaId\":-1,\"motivo\":\"sin_eventId\",\"generadoEn\":" + ts + "}";
        }
        return "{\"eventType\":\"VENTA_CREADA\",\"motivo\":\"json_invalido\",\"generadoEn\":" + ts + ",";
    }

    Venta nuevaVentaAleatoria() {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        int cantidad = rnd.nextInt(1, 6);
        long precioUnitario = rnd.nextLong(1_000, 100_000);
        Venta v = new Venta();
        v.setProductoId((long) rnd.nextInt(1, maxProductoId + 1));
        v.setTiendaId((long) rnd.nextInt(1, maxTiendaId + 1));
        v.setCantidad(cantidad);
        v.setMonto(BigDecimal.valueOf(precioUnitario * cantidad));
        v.setCancelada(rnd.nextDouble() < cancelRatio);
        return v;
    }
}
