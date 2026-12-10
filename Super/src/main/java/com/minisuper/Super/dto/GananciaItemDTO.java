package com.minisuper.Super.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GananciaItemDTO {
    private LocalDate fecha;
    private Integer idTicket;
    private String codigoBarras;
    private String producto;
    private String categoria;
    private Integer cantidad;
    private BigDecimal costoCompra;
    private BigDecimal precioVenta;
    private BigDecimal totalVentaLinea;
    private BigDecimal costoTotalLinea;
    private BigDecimal utilidadBruta;
    private BigDecimal margenBrutoPorcentaje;
}