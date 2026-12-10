package com.minisuper.Super.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProveedorSugerenciasDTO {
    private String idProveedor;
    private String nombreProveedor;
    private String telefono;
    private String correo;
    private Integer totalArticulosSugeridos;
    private Integer totalPiezasSugeridas;
    private BigDecimal inversionTotalEstimada;
    private List<SugerenciaItemDTO> productos;
}