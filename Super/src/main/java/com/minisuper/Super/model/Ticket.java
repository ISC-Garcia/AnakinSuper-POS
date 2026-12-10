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
@Table(name = "ticket")
@Data
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdTicket")
    private Integer idTicket;

    @Column(name = "IdCliente", length = 36, nullable = false)
    private String idCliente;

    @Column(name = "idEmpleado")
    private Integer idEmpleado;

    @Column(name = "FechaImpresion", nullable = false)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate fechaImpresion;

    @Column(name = "HoraImpresion", nullable = false)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm:ss")
    private LocalTime horaImpresion;

    @Column(name = "tipoPago", nullable = false)
    private String tipoPago;

    @Column(name = "montoEntregado")
    private BigDecimal montoEntregado;

    @Column(name = "pagoEfectivo")
    private BigDecimal pagoEfectivo;

    @Column(name = "pagoDebito")
    private BigDecimal pagoDebito;

    @Column(name = "pagoPuntos")
    private BigDecimal pagoPuntos;

    @Column(name = "totalVenta")
    private BigDecimal totalVenta;

    @Column(name = "descuentoTotal")
    private BigDecimal descuentoTotal;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<DetalleTicket> detalles;
}