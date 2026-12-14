package cl.puntoya.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String ATTR_USER = "puntoya.auth.user";

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final boolean requireAuth;

    public JwtAuthFilter(JwtService jwtService, ObjectMapper objectMapper, boolean requireAuth) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.requireAuth = requireAuth;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7).trim();
            try {
                Map<String, Object> claims = jwtService.validateAndGetClaims(token);
                String username = jwtService.extractUsername(claims);
                String role = jwtService.extractRole(claims);
                request.setAttribute(ATTR_USER, new AuthenticatedUser(username, role));
            } catch (Exception e) {
                unauthorized(response, "Token inválido o expirado");
                return;
            }
        } else if (requireAuth) {
            unauthorized(response, "Falta Authorization Bearer token");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("error", "unauthorized");
        body.put("message", message);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
