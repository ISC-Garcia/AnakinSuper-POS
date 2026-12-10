package com.minisuper.Super.repository;

import com.minisuper.Super.model.Lote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoteRepository extends JpaRepository<Lote, Integer> {
    @Query("SELECT l FROM Lote l WHERE l.producto.idProducto = :idProducto AND l.cantidadActual > 0 ORDER BY l.fechaCaducidad ASC")
    List<Lote> findLotesDisponiblesByProducto(@Param("idProducto") Integer idProducto);
}