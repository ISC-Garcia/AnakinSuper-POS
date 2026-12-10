package com.minisuper.Super.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class VentaRequestDTO {
    private Integer idEmpleado;
    private String idCliente;
    private String tipoPago;
    private BigDecimal montoEntregado;
    private BigDecimal pagoEfectivo;
    private BigDecimal pagoDebito;
    private BigDecimal pagoPuntos;
    private List<ItemCarritoDTO> items;

    @Data
    public static class ItemCarritoDTO {
        private String codigoBarras;
        private Integer cantidad;
        private BigDecimal precio;
    }
}