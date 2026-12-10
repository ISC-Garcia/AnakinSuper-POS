package com.minisuper.Super.repository;

import com.minisuper.Super.model.BitacoraAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BitacoraAuditoriaRepository extends JpaRepository<BitacoraAuditoria, Long> {

        @Query("SELECT b FROM BitacoraAuditoria b WHERE b.fechaHora BETWEEN :inicio AND :fin " +
                        "AND (:modulo IS NULL OR :modulo = '' OR b.modulo = :modulo) " +
                        "AND (:accion IS NULL OR :accion = '' OR b.accion = :accion) " +
                        "AND (:idEmpleado IS NULL OR b.idEmpleado = :idEmpleado) " +
                        "ORDER BY b.idAuditoria DESC")
        List<BitacoraAuditoria> filtrarAuditoria(
                        @Param("inicio") LocalDateTime inicio,
                        @Param("fin") LocalDateTime fin,
                        @Param("modulo") String modulo,
                        @Param("accion") String accion,
                        @Param("idEmpleado") Integer idEmpleado);

        List<BitacoraAuditoria> findAllByOrderByIdAuditoriaDesc();
}