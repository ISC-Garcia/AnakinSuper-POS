package com.minisuper.Super.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.minisuper.Super.model.DetalleTicket;

@Repository
public interface DetalleTicketRepository extends JpaRepository<DetalleTicket, Integer> {

        @Query("SELECT d.producto.nombre, SUM(d.cantidad) as totalCantidad FROM DetalleTicket d GROUP BY d.producto.nombre ORDER BY totalCantidad DESC")
        List<Object[]> findTopProductosVendidos(Pageable pageable);

        @Query("SELECT d.producto.nombre, SUM(d.cantidad) as totalCantidad " +
                        "FROM DetalleTicket d WHERE d.ticket.fechaImpresion BETWEEN :inicio AND :fin " +
                        "GROUP BY d.producto.nombre ORDER BY totalCantidad DESC")
        List<Object[]> findTopProductosVendidosBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin,
                        Pageable pageable);

        @Query("SELECT d.producto.nombre, SUM(d.cantidad) as totalCantidad " +
                        "FROM DetalleTicket d WHERE d.ticket.fechaImpresion BETWEEN :inicio AND :fin " +
                        "GROUP BY d.producto.nombre ORDER BY totalCantidad ASC")
        List<Object[]> findProductosMenorRotacionBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin,
                        Pageable pageable);

        @Query("SELECT COALESCE(SUM(d.cantidad), 0) FROM DetalleTicket d WHERE d.ticket.fechaImpresion BETWEEN :inicio AND :fin")
        Integer countTotalProductosVendidosBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

        @Query("SELECT d.producto.categoria, COALESCE(SUM(d.precio * d.cantidad - COALESCE(d.descuentoAplicado, 0)), 0) as total "
                        +
                        "FROM DetalleTicket d WHERE d.ticket.fechaImpresion BETWEEN :inicio AND :fin " +
                        "GROUP BY d.producto.categoria ORDER BY total DESC")
        List<Object[]> sumVentasPorCategoriaBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

        @Query("SELECT d.ticket.idEmpleado, COALESCE(SUM(d.precio * d.cantidad - COALESCE(d.descuentoAplicado, 0)), 0) as total "
                        +
                        "FROM DetalleTicket d WHERE d.ticket.fechaImpresion BETWEEN :inicio AND :fin " +
                        "GROUP BY d.ticket.idEmpleado ORDER BY total DESC")
        List<Object[]> findRankingEmpleadosVentasBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin,
                        Pageable pageable);

        @Query("SELECT d FROM DetalleTicket d WHERE d.ticket.fechaImpresion BETWEEN :inicio AND :fin ORDER BY d.ticket.fechaImpresion DESC, d.ticket.idTicket DESC")
        List<DetalleTicket> findDetallesConTicketBetween(@Param("inicio") LocalDate inicio,
                        @Param("fin") LocalDate fin);

        @Query("SELECT d.producto.nombre, COALESCE(SUM(d.precio * d.cantidad - COALESCE(d.descuentoAplicado, 0)), 0) as ingresos "
                        +
                        "FROM DetalleTicket d GROUP BY d.producto.nombre ORDER BY ingresos DESC")
        List<Object[]> findIngresosPorProducto();

        @Query("SELECT d.producto.nombre, d.producto.categoria, COALESCE(SUM(d.precio * d.cantidad - COALESCE(d.descuentoAplicado, 0)), 0) as ingresos "
                        +
                        "FROM DetalleTicket d WHERE d.producto.eliminado = false "
                        +
                        "GROUP BY d.producto.nombre, d.producto.categoria ORDER BY ingresos DESC")
        List<Object[]> findIngresosDetalladosPorProducto();

        @Query("SELECT d.producto.idProducto, COALESCE(SUM(d.cantidad), 0) " +
                        "FROM DetalleTicket d WHERE d.ticket.fechaImpresion >= :fechaInicio " +
                        "GROUP BY d.producto.idProducto")
        List<Object[]> sumUnidadesVendidasPorProductoDesde(@Param("fechaInicio") LocalDate fechaInicio);
}