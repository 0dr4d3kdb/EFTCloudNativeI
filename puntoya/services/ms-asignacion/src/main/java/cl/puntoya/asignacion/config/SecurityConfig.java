package cl.puntoya.asignacion.config;

import cl.puntoya.common.security.JwtAuthFilter;
import cl.puntoya.common.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean
    public JwtService jwtService(ObjectMapper objectMapper,
                                 @Value("${security.jwt.secret:${JWT_SECRET:puntoya-dev-secret-change-me-32bytes-minimo-123456}}") String secret,
                                 @Value("${security.jwt.expiration-seconds:${JWT_EXPIRATION_SECONDS:28800}}") long expirationSeconds) {
        return new JwtService(objectMapper, secret, expirationSeconds);
    }

    @Bean
    public OncePerRequestFilter jwtAuthFilter(JwtService jwtService, ObjectMapper objectMapper) {
        return new JwtAuthFilter(jwtService, objectMapper, false);
    }

    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition("ventas.dlq", record.partition()));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
    }
}
