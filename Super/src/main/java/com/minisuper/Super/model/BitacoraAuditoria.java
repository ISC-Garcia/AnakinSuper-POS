package com.minisuper.Super.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "BitacoraAuditoria")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BitacoraAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdAuditoria")
    private Long idAuditoria;

    @Column(name = "IdEmpleado", nullable = false)
    private Integer idEmpleado;

    @Column(name = "NombreEmpleado", length = 150)
    private String nombreEmpleado;

    @Column(name = "Rol", length = 50)
    private String rol;

    @Column(name = "Modulo", length = 50, nullable = false)
    private String modulo;

    @Column(name = "Accion", length = 80, nullable = false)
    private String accion;

    @Column(name = "Detalles", length = 2000)
    private String detalles;

    @Column(name = "FechaHora", nullable = false)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime fechaHora;

    @Column(name = "DireccionIp", length = 60)
    private String direccionIp;
}