package cl.puntoya.asignacion.service;

import cl.puntoya.asignacion.repo.AsignacionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AsignacionServiceTest {

    @Test
    void asignaAreaBodegaCuandoVentaIdEsPar() throws Exception {
        AsignacionRepository repo = mock(AsignacionRepository.class);
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        when(repo.tryMarkProcessed("evt-1")).thenReturn(true);
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));

        AsignacionService service = new AsignacionService(repo, new ObjectMapper(), kafka, "ventas.asignadas");
        service.onVentaCreada("{\"eventId\":\"evt-1\",\"ventaId\":2,\"cancelada\":false,\"productoId\":1,\"tiendaId\":1,\"cantidad\":1,\"monto\":1000}");

        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(repo).saveAsignacion(2L, "BODEGA", "evt-1");
        verify(kafka).send(eq("ventas.asignadas"), eq("2"), payload.capture());
        assertTrue(payload.getValue().contains("\"areaAsignada\":\"BODEGA\""));
        assertTrue(payload.getValue().contains("\"sourceEventId\":\"evt-1\""));
    }

    @Test
    void ignoraEventoDuplicadoPorEventId() throws Exception {
        AsignacionRepository repo = mock(AsignacionRepository.class);
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        when(repo.tryMarkProcessed("evt-dup")).thenReturn(false);

        AsignacionService service = new AsignacionService(repo, new ObjectMapper(), kafka, "ventas.asignadas");
        service.onVentaCreada("{\"eventId\":\"evt-dup\",\"ventaId\":2}");

        verify(repo, never()).saveAsignacion(anyLong(), anyString(), anyString());
        verify(kafka, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void mensajeSinEventIdLanzaErrorParaDLQ() {
        AsignacionRepository repo = mock(AsignacionRepository.class);
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        AsignacionService service = new AsignacionService(repo, new ObjectMapper(), kafka, "ventas.asignadas");

        assertThrows(IllegalArgumentException.class, () -> service.onVentaCreada("{\"ventaId\":2}"));
        verify(repo, never()).tryMarkProcessed(anyString());
        verify(kafka, never()).send(anyString(), anyString(), anyString());
    }
}
