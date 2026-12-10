package com.minisuper.Super.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "configuracionsucursal")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionSucursal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdSucursal")
    private Integer idSucursal;

    @Column(name = "NombreComercial", nullable = false, length = 150)
    private String nombreComercial;

    @Column(name = "RazonSocial", nullable = false, length = 150)
    private String razonSocial;

    @Column(name = "Rfc", nullable = false, length = 20)
    private String rfc;

    @Column(name = "Direccion", nullable = false, length = 255)
    private String direccion;

    @Column(name = "Telefono", nullable = false, length = 20)
    private String telefono;

    @Column(name = "CorreoContacto", nullable = false, length = 120)
    private String correoContacto;

    @Column(name = "LemaTicket", length = 255)
    private String lemaTicket;

    @Column(name = "PieTicket", length = 255)
    private String pieTicket;

    @Column(name = "LogotipoUrl", length = 255)
    private String logotipoUrl;

    @Column(name = "ImpresoraPredeterminada", length = 100)
    private String impresoraPredeterminada = "POS-58";
}