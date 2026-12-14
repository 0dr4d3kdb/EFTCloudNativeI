package cl.puntoya.bff.controller;

import cl.puntoya.bff.service.ProxyService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProxyController {

    private final ProxyService proxyService;

    public ProxyController(ProxyService proxyService) {
        this.proxyService = proxyService;
    }

    @RequestMapping(value = {"/usuarios", "/usuarios/**"})
    public ResponseEntity<String> usuarios(HttpServletRequest request, @RequestBody(required = false) String body) {
        String target = request.getRequestURI().substring("/api".length()); // /usuarios...
        return proxyService.forward(proxyService.usuariosBase(), target, HttpMethod.valueOf(request.getMethod()), request, body);
    }

    @RequestMapping(value = {"/tiendas", "/tiendas/**", "/productos", "/productos/**"})
    public ResponseEntity<String> catalogo(HttpServletRequest request, @RequestBody(required = false) String body) {
        String target = request.getRequestURI().substring("/api".length()); // /tiendas or /productos
        return proxyService.forward(proxyService.catalogoBase(), target, HttpMethod.valueOf(request.getMethod()), request, body);
    }

    @RequestMapping(value = {"/ventas", "/ventas/**"})
    public ResponseEntity<String> ventas(HttpServletRequest request, @RequestBody(required = false) String body) {
        String target = request.getRequestURI().substring("/api".length());
        return proxyService.forward(proxyService.ventasBase(), target, HttpMethod.valueOf(request.getMethod()), request, body);
    }

    @RequestMapping(value = {"/estado", "/estado/**"})
    public ResponseEntity<String> estado(HttpServletRequest request, @RequestBody(required = false) String body) {
        String target = request.getRequestURI().substring("/api".length());
        return proxyService.forward(proxyService.estadoBase(), target, HttpMethod.valueOf(request.getMethod()), request, body);
    }
}
