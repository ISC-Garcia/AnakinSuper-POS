package com.minisuper.Super.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "Proveedor")
@Data
public class Proveedor {

    @Id
    @Column(name = "IdProveedor", length = 36, updatable = false, nullable = false)
    private String idProveedor;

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

    @Column(name = "Eliminado", columnDefinition = "boolean default false")
    private Boolean eliminado = false;
}