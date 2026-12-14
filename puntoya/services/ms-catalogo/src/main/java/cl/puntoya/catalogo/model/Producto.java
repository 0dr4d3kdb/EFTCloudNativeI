package cl.puntoya.catalogo.model;

import java.math.BigDecimal;

public class Producto {
    private Long id;
    private String nombre;
    private BigDecimal precio;
    private Integer stock;
    public Producto() {}
    public Producto(Long id, String nombre, BigDecimal precio, Integer stock) { this.id=id; this.nombre=nombre; this.precio=precio; this.stock=stock; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
}
