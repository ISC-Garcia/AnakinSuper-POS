package com.minisuper.Super.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.minisuper.Super.model.Ticket;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Integer> {

    @Query("SELECT COALESCE(SUM(t.pagoEfectivo), 0) FROM Ticket t WHERE t.idEmpleado = :idEmpleado AND t.fechaImpresion = CURRENT_DATE")
    BigDecimal sumVentasEfectivoPorEmpleadoYDia(@Param("idEmpleado") Integer idEmpleado);

    @Query("SELECT COALESCE(SUM(t.pagoEfectivo), 0) FROM Ticket t WHERE t.idEmpleado = :idEmpleado AND t.fechaImpresion = :fecha")
    BigDecimal sumVentasEfectivoPorEmpleadoYFecha(@Param("idEmpleado") Integer idEmpleado,
            @Param("fecha") LocalDate fecha);

    @Query("SELECT COALESCE(SUM(t.totalVenta), 0) FROM Ticket t WHERE t.fechaImpresion = CURRENT_DATE")
    BigDecimal sumTotalVentasHoy();

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.fechaImpresion = CURRENT_DATE")
    Long countTicketsHoy();

    @Query("SELECT t.tipoPago, SUM(t.totalVenta) FROM Ticket t GROUP BY t.tipoPago")
    List<Object[]> sumVentasPorMetodoPago();

    List<Ticket> findByFechaImpresionBetween(LocalDate inicio, LocalDate fin);

    @Query("SELECT COALESCE(SUM(t.totalVenta), 0) FROM Ticket t WHERE t.fechaImpresion BETWEEN :inicio AND :fin")
    BigDecimal sumTotalVentasBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.fechaImpresion BETWEEN :inicio AND :fin")
    Long countTicketsBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @Query("SELECT COALESCE(AVG(t.totalVenta), 0) FROM Ticket t WHERE t.fechaImpresion BETWEEN :inicio AND :fin")
    BigDecimal avgTicketPromedioBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @Query("SELECT HOUR(t.horaImpresion) as hora, COALESCE(SUM(t.totalVenta), 0) as total " +
            "FROM Ticket t WHERE t.fechaImpresion BETWEEN :inicio AND :fin " +
            "GROUP BY HOUR(t.horaImpresion) ORDER BY hora ASC")
    List<Object[]> sumVentasPorHoraBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @Query("SELECT t.tipoPago, SUM(t.totalVenta) FROM Ticket t WHERE t.fechaImpresion BETWEEN :inicio AND :fin GROUP BY t.tipoPago")
    List<Object[]> sumVentasPorMetodoPagoBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @Query("SELECT COALESCE(SUM(t.pagoPuntos), 0) FROM Ticket t WHERE t.fechaImpresion BETWEEN :inicio AND :fin")
    BigDecimal sumPuntosCanjeadosBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    @Query("SELECT t.fechaImpresion, COALESCE(SUM(t.totalVenta), 0) FROM Ticket t GROUP BY t.fechaImpresion ORDER BY t.fechaImpresion ASC")
    List<Object[]> findVentasDiariasHistoricas();

    @Query("SELECT DISTINCT t.fechaImpresion FROM Ticket t " +
            "WHERE t.idEmpleado = :idEmpleado AND t.fechaImpresion < CURRENT_DATE AND t.pagoEfectivo > 0 " +
            "ORDER BY t.fechaImpresion ASC")
    List<LocalDate> findFechasAnterioresConVentasEfectivo(@Param("idEmpleado") Integer idEmpleado);
}