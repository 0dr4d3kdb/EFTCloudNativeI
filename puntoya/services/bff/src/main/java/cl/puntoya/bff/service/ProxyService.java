package cl.puntoya.bff.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.Enumeration;

@Service
public class ProxyService {

    private final RestTemplate restTemplate;
    private final String usuariosUrl;
    private final String catalogoUrl;
    private final String ventasUrl;
    private final String estadoUrl;

    public ProxyService(RestTemplate restTemplate,
                        @Value("${services.usuarios-url:${USUARIOS_URL:http://localhost:8081}}") String usuariosUrl,
                        @Value("${services.catalogo-url:${CATALOGO_URL:http://localhost:8082}}") String catalogoUrl,
                        @Value("${services.ventas-url:${VENTAS_URL:http://localhost:8083}}") String ventasUrl,
                        @Value("${services.estado-url:${ESTADO_URL:http://localhost:8086}}") String estadoUrl) {
        this.restTemplate = restTemplate;
        this.usuariosUrl = trimTrailingSlash(usuariosUrl);
        this.catalogoUrl = trimTrailingSlash(catalogoUrl);
        this.ventasUrl = trimTrailingSlash(ventasUrl);
        this.estadoUrl = trimTrailingSlash(estadoUrl);
    }

    public ResponseEntity<String> forward(String baseUrl, String targetPath, HttpMethod method, HttpServletRequest request, String body) {
        String query = request.getQueryString();
        String url = baseUrl + targetPath + (query != null && !query.isEmpty() ? "?" + query : "");

        HttpHeaders headers = new HttpHeaders();
        copyHeader(request, headers, "Authorization");
        copyHeader(request, headers, "Accept");
        String contentType = request.getContentType();
        if (contentType != null) {
            headers.set("Content-Type", contentType);
        } else if (body != null) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }

        HttpEntity<String> entity = new HttpEntity<String>(body, headers);
        try {
            ResponseEntity<String> resp = restTemplate.exchange(url, method, entity, String.class);
            HttpHeaders out = new HttpHeaders();
            MediaType respContentType = resp.getHeaders().getContentType();
            if (respContentType != null) {
                out.setContentType(respContentType);
            } else {
                out.setContentType(MediaType.APPLICATION_JSON);
            }
            return new ResponseEntity<String>(resp.getBody(), out, resp.getStatusCode());
        } catch (HttpStatusCodeException e) {
            HttpHeaders out = new HttpHeaders();
            String ct = e.getResponseHeaders() != null ? e.getResponseHeaders().getFirst("Content-Type") : null;
            if (ct != null) {
                out.set("Content-Type", ct);
            } else {
                out.setContentType(MediaType.APPLICATION_JSON);
            }
            String respBody = e.getResponseBodyAsString();
            return new ResponseEntity<String>(respBody, out, e.getStatusCode());
        } catch (ResourceAccessException e) {
            HttpHeaders out = new HttpHeaders();
            out.setContentType(MediaType.APPLICATION_JSON);
            return ResponseEntity.status(502).headers(out).body("{\"error\":\"bad_gateway\",\"message\":\"No se pudo contactar el servicio downstream\"}");
        }
    }

    public String usuariosBase() { return usuariosUrl; }
    public String catalogoBase() { return catalogoUrl; }
    public String ventasBase() { return ventasUrl; }
    public String estadoBase() { return estadoUrl; }

    private void copyHeader(HttpServletRequest request, HttpHeaders headers, String name) {
        Enumeration<String> values = request.getHeaders(name);
        if (values == null) return;
        headers.put(name, Collections.list(values));
    }

    private String trimTrailingSlash(String url) {
        if (url == null) return "";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
