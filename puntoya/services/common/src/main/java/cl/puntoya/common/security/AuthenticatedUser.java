package cl.puntoya.common.security;

public class AuthenticatedUser {
    private final String username;
    private final String role;

    public AuthenticatedUser(String username, String role) {
        this.username = username;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }
}
