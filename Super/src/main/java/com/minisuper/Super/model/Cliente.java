package com.minisuper.Super.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "Cliente")
@Data
public class Cliente {

    @Id
    @Column(name = "IdCliente", length = 36, updatable = false, nullable = false)
    private String idCliente;

    @Column(name = "Nombre")
    private String nombre;

    @Column(name = "ApellidoPaterno")
    private String apellidoPaterno;

    @Column(name = "ApellidoMaterno")
    private String apellidoMaterno;

    @Column(name = "NumeroTelefono")
    private String numeroTelefono;

    @Column(name = "Correo")
    private String correo;

    @Column(name = "UIDTarjeta")
    private String uidTarjeta;

    @Column(name = "Puntos")
    private BigDecimal puntos = BigDecimal.ZERO;

    @Column(name = "Eliminado", columnDefinition = "boolean default false")
    private Boolean eliminado = false;
}