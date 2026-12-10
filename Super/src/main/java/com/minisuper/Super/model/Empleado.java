package com.minisuper.Super.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "Empleado")
@Data
public class Empleado {

    @Id
    // ELIMINADO: @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEmpleado")
    private Integer idEmpleado;

    @Column(name = "Nombre")
    private String nombre;

    @Column(name = "ApellidoPaterno")
    private String apellidoPaterno;

    @Column(name = "ApellidoMaterno")
    private String apellidoMaterno;

    @Column(name = "Permisos")
    private Character permisos;

    @Column(name = "Tipo")
    private String tipo;

    @Column(name = "Correo")
    private String correo;

    @Column(name = "Contrasena")
    private String contrasena;

    @Column(name = "UIDTarjeta")
    private String uidTarjeta;

    @Column(name = "Activo")
    private String activo;

    @Column(name = "SessionToken")
    private String sessionToken;

    @Column(name = "UltimaConexion")
    private LocalDateTime ultimaConexion;

    @Column(name = "Eliminado", columnDefinition = "boolean default false")
    private Boolean eliminado = false;
}