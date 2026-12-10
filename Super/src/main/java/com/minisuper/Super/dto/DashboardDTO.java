package com.minisuper.Super.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class DashboardDTO {
    private BigDecimal ingresosTotalesHoy;
    private Long ticketsHoy;
    private Integer totalProductosCatalogados;
    private Integer productosStockCritico;
    // Top 5 e Ingresos por método ya procesados
    private List<Map<String, Object>> topProductos;
    private List<Map<String, Object>> ingresosPorPago;
}