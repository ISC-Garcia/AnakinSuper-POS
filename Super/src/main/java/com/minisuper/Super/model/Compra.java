package com.minisuper.Super.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonManagedReference;

@Entity
@Table(name = "Compra")
@Data
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdCompra")
    private Integer idCompra;

    @Column(name = "FechaImpresion")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate fechaImpresion;

    @Column(name = "HoraImpresion")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime horaImpresion;

    @Column(name = "TotalCompra")
    private BigDecimal totalCompra;

    @Column(name = "Notas", length = 500)
    private String notas;

    @ManyToOne
    @JoinColumn(name = "IdProveedor", nullable = false)
    private Proveedor proveedor;

    // Mapeo de la tabla pivote "Obtiene"
    @ManyToOne
    @JoinTable(name = "Obtiene", joinColumns = @JoinColumn(name = "IdCompra"), inverseJoinColumns = @JoinColumn(name = "IdEmpleado"))
    private Empleado empleado;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<DetalleCompra> detalles;
}