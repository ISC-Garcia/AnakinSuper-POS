package com.minisuper.Super.repository;

import com.minisuper.Super.model.Proveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, String> {
    Optional<Proveedor> findByCorreo(String correo);

    // Evita listar los eliminados
    List<Proveedor> findByEliminadoFalse();

    boolean existsByCorreo(String correo);
}