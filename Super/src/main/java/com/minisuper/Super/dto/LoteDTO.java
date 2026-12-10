package com.minisuper.Super.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoteDTO {
    private String codigoBarras;
    private String nombreProducto;
    private String categoria;
    private Integer idLote;
    private LocalDate fechaCaducidad;
    private Integer stock;
}