package cl.puntoya.usuarios.config;

import cl.puntoya.common.security.JwtAuthFilter;
import cl.puntoya.common.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean
    public JwtService jwtService(ObjectMapper objectMapper,
                                 @Value("${security.jwt.secret:${JWT_SECRET:puntoya-dev-secret-change-me-32bytes-minimo-123456}}") String secret,
                                 @Value("${security.jwt.expiration-seconds:${JWT_EXPIRATION_SECONDS:28800}}") long expirationSeconds) {
        return new JwtService(objectMapper, secret, expirationSeconds);
    }

    // Validate JWT when present; allow internal service-to-service calls without token.
    @Bean
    public OncePerRequestFilter jwtAuthFilter(JwtService jwtService, ObjectMapper objectMapper) {
        return new JwtAuthFilter(jwtService, objectMapper, false);
    }
}
