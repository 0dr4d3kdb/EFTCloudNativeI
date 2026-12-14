package cl.puntoya.bff.config;

import cl.puntoya.common.security.JwtAuthFilter;
import cl.puntoya.common.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class SecurityConfig {

    @Bean
    public JwtService jwtService(ObjectMapper objectMapper,
                                 @Value("${security.jwt.secret:${JWT_SECRET:puntoya-dev-secret-change-me-32bytes-minimo-123456}}") String secret,
                                 @Value("${security.jwt.expiration-seconds:${JWT_EXPIRATION_SECONDS:28800}}") long expirationSeconds) {
        return new JwtService(objectMapper, secret, expirationSeconds);
    }

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Bean
    public OncePerRequestFilter bffJwtFilter(JwtService jwtService, ObjectMapper objectMapper) {
        final JwtAuthFilter delegate = new JwtAuthFilter(jwtService, objectMapper, true);
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                    throws ServletException, IOException {
                String path = request.getRequestURI();
                if (isPublic(path)) {
                    filterChain.doFilter(request, response);
                    return;
                }
                // Delegate will enforce token presence/validity
                delegate.doFilter(request, response, filterChain);
            }

            private boolean isPublic(String path) {
                return "/api/auth/login".equals(path)
                        || "/api/health".equals(path)
                        || "/actuator/health".equals(path)
                        || "/actuator/health/".equals(path);
            }
        };
    }
}
