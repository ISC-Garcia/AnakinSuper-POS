package com.minisuper.Super.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Data;

@Entity
@Table(name = "Lote")
@Data
public class Lote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdLote")
    private Integer idLote;

    @ManyToOne
    @JoinColumn(name = "IdProducto", nullable = false)
    @JsonIgnoreProperties("lotes")
    private Producto producto;

    @Column(name = "CantidadActual")
    private Integer cantidadActual;

    @Column(name = "FechaCaducidad")
    private LocalDate fechaCaducidad;
}