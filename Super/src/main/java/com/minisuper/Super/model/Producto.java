package com.minisuper.Super.model;

import java.math.BigDecimal;

import org.hibernate.annotations.Formula;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "Producto")
@Data
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdProducto")
    private Integer idProducto;

    @Column(name = "Nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "ConcentracionProducto")
    private String concentracionProducto;

    @Column(name = "TipoPresentacion")
    private String tipoPresentacion;

    @Column(name = "TipoEnvase")
    private String tipoEnvase;

    @Column(name = "UnidadesPorEnvase")
    private Double unidadesPorEnvase;

    @Column(name = "Categoria")
    private String categoria;

    @Column(name = "Descripcion")
    private String descripcion;

    @Column(name = "CodigoBarras", unique = true, length = 50)
    private String codigoBarras;

    @Column(name = "Receta")
    private Character receta = 'N';

    @Column(name = "SubcategoriaMedica", length = 255)
    private String subcategoriaMedica;

    @Column(name = "PrecioEmpleado")
    private BigDecimal precioEmpleado;

    @Column(name = "PrecioInvitado")
    private BigDecimal precioInvitado;

    @Column(name = "TasaIva")
    private BigDecimal tasaIva = new BigDecimal("0.16");

    @Column(name = "CostoUltimaCompra")
    private BigDecimal costoUltimaCompra;

    @Column(name = "MargenGanancia")
    private BigDecimal margenGanancia;

    @Formula("(SELECT COALESCE(SUM(l.CantidadActual), 0) FROM Lote l WHERE l.IdProducto = IdProducto)")
    private Integer stock;

    @Column(name = "Eliminado", columnDefinition = "boolean default false")
    private Boolean eliminado = false;
}