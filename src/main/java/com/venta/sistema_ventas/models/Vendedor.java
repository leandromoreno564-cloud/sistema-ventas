package com.venta.sistema_ventas.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vendedores")
public class Vendedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "usuario_id", unique = true)
    private Usuario usuario;

    @Column(name = "cbu_cvu", length = 50)
    private String cbuCvu;

    @Column(name = "fecha_solicitud")
    private LocalDateTime fechaSolicitud;

    @Column(name = "aprobado")
    private Boolean aprobado = true;

    @Column(name = "comision_porcentaje")
    private Double comisionPorcentaje = 10.0;

    public Vendedor() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getCbuCvu() { return cbuCvu; }
    public void setCbuCvu(String cbuCvu) { this.cbuCvu = cbuCvu; }

    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }

    public Boolean getAprobado() { return aprobado; }
    public void setAprobado(Boolean aprobado) { this.aprobado = aprobado; }

    public Double getComisionPorcentaje() { return comisionPorcentaje; }
    public void setComisionPorcentaje(Double comisionPorcentaje) { this.comisionPorcentaje = comisionPorcentaje; }
}