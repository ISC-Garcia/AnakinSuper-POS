package com.minisuper.Super.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.minisuper.Super.model.OperacionCaja;

@Repository
public interface OperacionCajaRepository extends JpaRepository<OperacionCaja, Integer> {

        @Query("SELECT COALESCE(SUM(o.cantidad), 0) FROM OperacionCaja o " +
                        "WHERE o.empleado.idEmpleado = :idEmpleado AND o.fecha = CURRENT_DATE " +
                        "AND o.nombreOperacion IN ('Retiro', 'Cierre Caja')")
        BigDecimal sumRetirosPorEmpleadoYDia(@Param("idEmpleado") Integer idEmpleado);

        @Query("SELECT COALESCE(SUM(o.cantidad), 0) FROM OperacionCaja o " +
                        "WHERE o.empleado.idEmpleado = :idEmpleado AND o.fecha = :fecha " +
                        "AND o.nombreOperacion IN ('Retiro', 'Cierre Caja')")
        BigDecimal sumRetirosPorEmpleadoYFecha(@Param("idEmpleado") Integer idEmpleado,
                        @Param("fecha") LocalDate fecha);

        @Query("SELECT o FROM OperacionCaja o WHERE o.fecha BETWEEN :inicio AND :fin ORDER BY o.idOperacionCaja DESC")
        List<OperacionCaja> findByFechaBetween(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

        List<OperacionCaja> findAllByOrderByIdOperacionCajaDesc();

        @Query("SELECT COUNT(o) FROM OperacionCaja o " +
                        "WHERE o.empleado.idEmpleado = :idEmpleado AND o.fecha = :fecha " +
                        "AND (o.nombreOperacion LIKE '%Cierre%' OR o.nombreOperacion LIKE '%Corte%')")
        Long countCierresPorEmpleadoYFecha(@Param("idEmpleado") Integer idEmpleado, @Param("fecha") LocalDate fecha);
}