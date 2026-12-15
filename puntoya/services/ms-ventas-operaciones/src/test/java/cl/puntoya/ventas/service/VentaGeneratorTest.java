package cl.puntoya.ventas.service;

import cl.puntoya.ventas.model.Venta;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VentaGeneratorTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);

    @Test
    void generaVentaValidaPorElServicio() {
        VentaService service = mock(VentaService.class);
        when(service.crearVenta(any(Venta.class))).thenReturn(Map.of("ventaId", 1L, "eventId", "e1"));
        VentaGenerator gen = new VentaGenerator(service, kafka, "ventas.creadas", 0.0, 5, 3, 0.2);

        gen.generar();

        verify(service).crearVenta(argThat(v ->
                v.getProductoId() >= 1 && v.getProductoId() <= 5
                        && v.getTiendaId() >= 1 && v.getTiendaId() <= 3
                        && v.getCantidad() >= 1
                        && v.getMonto().compareTo(BigDecimal.ZERO) > 0
                        && v.getCancelada() != null));
        verifyNoInteractions(kafka);
    }

    @Test
    void conPoisonRatioUnoPublicaMensajeDefectuoso() {
        VentaService service = mock(VentaService.class);
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        VentaGenerator gen = new VentaGenerator(service, kafka, "ventas.creadas", 1.0, 5, 3, 0.2);

        gen.generar();

        verify(kafka).send(eq("ventas.creadas"), eq("poison"), anyString());
        verifyNoInteractions(service);
    }

    @Test
    void mensajeDefectuosoNoTieneEventIdValido() {
        VentaGenerator gen = new VentaGenerator(mock(VentaService.class), kafka, "ventas.creadas", 1.0, 5, 3, 0.2);
        ObjectMapper mapper = new ObjectMapper();
        for (int i = 0; i < 50; i++) {
            String msg = gen.mensajeDefectuoso();
            try {
                JsonNode root = mapper.readTree(msg);
                assertFalse(root.hasNonNull("eventId"), "no debe traer eventId: " + msg);
            } catch (Exception jsonInvalido) {
                // JSON malformado: tambien es un mensaje no procesable -> DLQ
            }
        }
    }
}
