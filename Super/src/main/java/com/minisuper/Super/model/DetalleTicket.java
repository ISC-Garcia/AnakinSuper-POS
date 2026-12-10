package com.minisuper.Super.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonBackReference;

@Entity
@Table(name = "DetalleVenta")
@Data
public class DetalleTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdDetalleVenta")
    private Integer idDetalle;

    @ManyToOne
    @JoinColumn(name = "IdTicket", nullable = false)
    @JsonBackReference
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "IdProducto", nullable = false)
    private Producto producto;

    @Column(name = "Cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "Precio", nullable = false)
    private BigDecimal precio;

    @Column(name = "DescuentoAplicado")
    private BigDecimal descuentoAplicado;

    @Column(name = "TasaIva")
    private BigDecimal tasaIva = new BigDecimal("0.16");

    @Column(name = "CostoCompra")
    private BigDecimal costoCompra;

    @Transient
    private BigDecimal subtotal;

    public BigDecimal getSubtotal() {
        if (precio != null && cantidad != null) {
            BigDecimal base = precio.multiply(new BigDecimal(cantidad));
            return descuentoAplicado != null ? base.subtract(descuentoAplicado) : base;
        }
        return BigDecimal.ZERO;
    }
}