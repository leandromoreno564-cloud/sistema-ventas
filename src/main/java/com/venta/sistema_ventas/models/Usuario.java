package com.venta.sistema_ventas.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String dni;
    private String nombreApellido;
    private String email;
    private String password;

    @Enumerated(EnumType.STRING)
    private Rol rol;

    @JsonIgnore
    @OneToMany(mappedBy = "vendedor", cascade = CascadeType.ALL)
    private List<Producto> misProductos;

    @JsonIgnore
    @OneToMany(mappedBy = "comprador", cascade = CascadeType.ALL)
    private List<venta> misCompras;

    public Usuario() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getNombreApellido() { return nombreApellido; }
    public void setNombreApellido(String nombreApellido) { this.nombreApellido = nombreApellido; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

    public List<Producto> getMisProductos() { return misProductos; }
    public void setMisProductos(List<Producto> misProductos) { this.misProductos = misProductos; }

    public List<venta> getMisCompras() { return misCompras; }
    public void setMisCompras(List<venta> misCompras) { this.misCompras = misCompras; }
}