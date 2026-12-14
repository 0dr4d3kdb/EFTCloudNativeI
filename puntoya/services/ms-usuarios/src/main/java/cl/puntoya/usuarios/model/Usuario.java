package cl.puntoya.usuarios.model;

public class Usuario {
    private Long id;
    private String username;
    private String nombre;
    private String rol;

    public Usuario() {}
    public Usuario(Long id, String username, String nombre, String rol) {
        this.id = id; this.username = username; this.nombre = nombre; this.rol = rol;
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
}
