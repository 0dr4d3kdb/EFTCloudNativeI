package cl.puntoya.common.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class JwtService {

    public static final String DEFAULT_SECRET = "puntoya-dev-secret-change-me-32bytes-minimo-123456";
    public static final long DEFAULT_EXPIRATION_SECONDS = 28800L;

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long expirationSeconds;

    public JwtService(ObjectMapper objectMapper, String secret, long expirationSeconds) {
        this.objectMapper = objectMapper;
        String effective = (secret == null || secret.isBlank()) ? DEFAULT_SECRET : secret;
        this.secret = effective.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationSeconds > 0 ? expirationSeconds : DEFAULT_EXPIRATION_SECONDS;
    }

    public String generateToken(String username, String role) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> header = new HashMap<String, Object>();
            header.put("alg", "HS256");
            header.put("typ", "JWT");

            Map<String, Object> payload = new HashMap<String, Object>();
            payload.put("sub", username);
            payload.put("role", role);
            payload.put("iat", Long.valueOf(now));
            payload.put("exp", Long.valueOf(now + expirationSeconds));

            String headerPart = base64Url(objectMapper.writeValueAsBytes(header));
            String payloadPart = base64Url(objectMapper.writeValueAsBytes(payload));
            String signingInput = headerPart + "." + payloadPart;
            String signature = sign(signingInput);
            return signingInput + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo generar JWT", e);
        }
    }

    public Map<String, Object> validateAndGetClaims(String token) {
        try {
            if (token == null || token.isBlank()) {
                throw new IllegalArgumentException("Token vacío");
            }
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Formato JWT inválido");
            }
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!constantTimeEquals(expectedSig, parts[2])) {
                throw new IllegalArgumentException("Firma JWT inválida");
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, new TypeReference<Map<String, Object>>() {});

            Object expObj = claims.get("exp");
            if (expObj == null) {
                throw new IllegalArgumentException("JWT sin exp");
            }
            long exp = (expObj instanceof Number) ? ((Number) expObj).longValue() : Long.parseLong(expObj.toString());
            long now = Instant.now().getEpochSecond();
            if (now > exp) {
                throw new IllegalArgumentException("JWT expirado");
            }
            return claims;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("JWT inválido", e);
        }
    }

    public String extractRole(Map<String, Object> claims) {
        Object role = claims.get("role");
        return role == null ? null : role.toString();
    }

    public String extractUsername(Map<String, Object> claims) {
        Object sub = claims.get("sub");
        return sub == null ? null : sub.toString();
    }

    private String sign(String signingInput) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        byte[] sig = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        return base64Url(sig);
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
