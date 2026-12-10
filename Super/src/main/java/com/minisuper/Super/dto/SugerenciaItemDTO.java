package com.minisuper.Super.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SugerenciaItemDTO {
    private Integer idProducto;
    private String nombreProducto;
    private String codigoBarras;
    private String categoria;
    private Integer stockActual;
    private Double ventaPromedioDiaria;
    private Integer diasCobertura;
    private Integer cantidadSugerida;
    private BigDecimal costoCompra;
    private BigDecimal subtotalEstimado;
    private String explicacion;
}