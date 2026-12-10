package com.minisuper.Super.repository;

import com.minisuper.Super.model.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmpleadoRepository extends JpaRepository<Empleado, Integer> {
    Optional<Empleado> findByUidTarjeta(String uidTarjeta);

    Optional<Empleado> findByCorreo(String correo);

    // Solo trae a los empleados que NO están eliminados lógicamente
    List<Empleado> findByEliminadoFalse();

    boolean existsByCorreo(String correo);

    boolean existsByUidTarjeta(String uidTarjeta);
}