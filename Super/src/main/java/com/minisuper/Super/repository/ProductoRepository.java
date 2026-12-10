package com.minisuper.Super.repository;

import com.minisuper.Super.dto.LoteDTO;
import com.minisuper.Super.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    Optional<Producto> findByCodigoBarras(String codigoBarras);

    List<Producto> findByEliminadoFalse();

    @Query("SELECT p FROM Producto p WHERE p.eliminado = false AND (SELECT COALESCE(SUM(l.cantidadActual), 0) FROM Lote l WHERE l.producto.idProducto = p.idProducto) <= :umbralStock")
    List<Producto> findByStockLessThanEqual(@Param("umbralStock") Integer umbralStock);

    @Query("SELECT DISTINCT p FROM Producto p JOIN Lote l ON l.producto.idProducto = p.idProducto WHERE p.eliminado = false AND l.fechaCaducidad IS NOT NULL AND l.fechaCaducidad <= :fechaLimite AND l.cantidadActual > 0")
    List<Producto> findProductosProximosACaducar(@Param("fechaLimite") LocalDate fechaLimite);

    @Query("SELECT new com.minisuper.Super.dto.LoteDTO(" +
            "p.codigoBarras, p.nombre, p.categoria, l.idLote, l.fechaCaducidad, l.cantidadActual) " +
            "FROM Lote l JOIN l.producto p " +
            "WHERE p.eliminado = false " +
            "AND (:categoria IS NULL OR :categoria = '' OR p.categoria = :categoria) " +
            "AND (:fechaInicio IS NULL OR l.fechaCaducidad >= :fechaInicio) " +
            "AND (:fechaFin IS NULL OR l.fechaCaducidad <= :fechaFin) " +
            "ORDER BY p.categoria ASC, p.nombre ASC, l.fechaCaducidad ASC")
    List<LoteDTO> findLotesParaReporteInventario(@Param("categoria") String categoria,
            @Param("fechaInicio") LocalDate fechaInicio,
            @Param("fechaFin") LocalDate fechaFin);
}