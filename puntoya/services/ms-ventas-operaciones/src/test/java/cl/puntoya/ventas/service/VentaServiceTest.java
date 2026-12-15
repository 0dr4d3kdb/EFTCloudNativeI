package cl.puntoya.ventas.service;

import cl.puntoya.ventas.model.OutboxEvent;
import cl.puntoya.ventas.model.Venta;
import cl.puntoya.ventas.repo.VentaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VentaServiceTest {

    @Test
    void crearVentaPersisteVentaYOutboxPendiente() {
        VentaRepository repo = mock(VentaRepository.class);
        when(repo.insertVenta(any(Venta.class))).thenReturn(10L);
        VentaService service = new VentaService(repo, new ObjectMapper(), "ventas.creadas");

        Venta req = new Venta();
        req.setProductoId(1L);
        req.setTiendaId(2L);
        req.setCantidad(3);
        req.setMonto(new BigDecimal("1500.50"));
        req.setCancelada(false);

        Map<String, Object> resp = service.crearVenta(req);

        // persistencia venta
        ArgumentCaptor<Venta> ventaCap = ArgumentCaptor.forClass(Venta.class);
        verify(repo).insertVenta(ventaCap.capture());
        assertEquals("CREADA", ventaCap.getValue().getEstado());
        assertNotNull(ventaCap.getValue().getCreatedAt(), "createdAt debe setearse (marca temporal)");

        // outbox
        ArgumentCaptor<OutboxEvent> outCap = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repo).insertOutbox(outCap.capture());
        OutboxEvent out = outCap.getValue();
        assertEquals("VENTA_CREADA", out.getEventType());
        assertEquals("ventas.creadas", out.getTopic());
        assertEquals("PENDIENTE", out.getStatus());
        assertEquals("VENTA", out.getAggregateType());
        assertEquals("10", out.getAggregateId());
        assertNotNull(out.getEventId());
        assertTrue(out.getPayload().contains("\"ventaId\":10"));
        assertTrue(out.getPayload().contains("\"estado\":\"CREADA\""));

        // respuesta
        assertEquals(10L, resp.get("ventaId"));
        assertEquals("CREADA", resp.get("estado"));
    }

    @Test
    void crearVentaRechazaPayloadIncompleto() {
        VentaRepository repo = mock(VentaRepository.class);
        VentaService service = new VentaService(repo, new ObjectMapper(), "ventas.creadas");

        Venta req = new Venta(); // faltan campos
        assertThrows(IllegalArgumentException.class, () -> service.crearVenta(req));
        verify(repo, never()).insertVenta(any());
        verify(repo, never()).insertOutbox(any());
    }
}
