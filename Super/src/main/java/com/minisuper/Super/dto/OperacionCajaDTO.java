package com.minisuper.Super.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Data;

@Data
public class OperacionCajaDTO {
    private Integer idEmpleado;
    private BigDecimal cantidad;
    private String nombreOperacion;
    private LocalDate fecha;
}