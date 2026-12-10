package com.minisuper.Super.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.minisuper.Super.model.DetalleCompra;

@Repository
public interface DetalleCompraRepository extends JpaRepository<DetalleCompra, Integer> {

    @Query("SELECT dc FROM DetalleCompra dc WHERE dc.idDetalleCompra IN " +
            "(SELECT MAX(d.idDetalleCompra) FROM DetalleCompra d GROUP BY d.producto.idProducto)")
    List<DetalleCompra> findUltimasComprasPorProducto();
}