package com.minisuper.Super.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "OperacionCaja")
@Data
public class OperacionCaja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdOperacionCaja")
    private Integer idOperacionCaja;

    @Column(name = "NombreOperacion", nullable = false)
    private String nombreOperacion;

    @Column(name = "Fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "Hora", nullable = false)
    private LocalTime hora;

    @Column(name = "Cantidad", nullable = false)
    private BigDecimal cantidad;

    // Magia de JPA: Mapeamos la tabla pivote "Realiza" directamente aquí
    @ManyToOne
    @JoinTable(
        name = "Realiza",
        joinColumns = @JoinColumn(name = "IdOperacionCaja"),
        inverseJoinColumns = @JoinColumn(name = "IdEmpleado")
    )
    private Empleado empleado;
}