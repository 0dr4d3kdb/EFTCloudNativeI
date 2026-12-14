package cl.puntoya.bff.service;

import cl.puntoya.common.dto.AuthDtos;
import cl.puntoya.common.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuthService {

    private final JwtService jwtService;
    private final Map<String, UserRecord> users = new HashMap<String, UserRecord>();

    public AuthService(JwtService jwtService) {
        this.jwtService = jwtService;
        // Seed demo users
        users.put("admin", new UserRecord("admin", "admin123", "ADMIN"));
        users.put("tienda", new UserRecord("tienda", "tienda123", "TIENDA"));
        users.put("bodega", new UserRecord("bodega", "bodega123", "BODEGA"));
        users.put("ventas", new UserRecord("ventas", "ventas123", "VENTAS"));
    }

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        if (request == null || isBlank(request.getUsername()) || isBlank(request.getPassword()) || isBlank(request.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "username, password y role son obligatorios");
        }
        String username = request.getUsername().trim();
        String role = request.getRole().trim().toUpperCase();
        UserRecord rec = users.get(username);
        if (rec == null || !rec.password.equals(request.getPassword()) || !rec.role.equals(role)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }
        String token = jwtService.generateToken(rec.username, rec.role);
        return new AuthDtos.LoginResponse(token, rec.role, rec.username);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static class UserRecord {
        final String username;
        final String password;
        final String role;
        UserRecord(String username, String password, String role) {
            this.username = username;
            this.password = password;
            this.role = role;
        }
    }
}
