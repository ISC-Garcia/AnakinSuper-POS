package com.minisuper.Super.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class CompraRequestDTO {
    private Integer idEmpleado;
    private String idProveedor;
    private String notas;
    private List<ItemCompraDTO> items;

    @Data
    public static class ItemCompraDTO {
        private String codigoBarras;
        private Integer cantidad;
        private BigDecimal precioCompra;
        private LocalDate fechaCaducidad;
    }
}