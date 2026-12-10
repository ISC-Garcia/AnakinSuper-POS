package com.minisuper.Super.repository;

import com.minisuper.Super.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, String> {
    Optional<Cliente> findByUidTarjeta(String uidTarjeta);

    Optional<Cliente> findByCorreo(String correo);

    // Evita listar los eliminados
    List<Cliente> findByEliminadoFalse();

    boolean existsByCorreo(String correo);

    boolean existsByNumeroTelefono(String numeroTelefono);

    boolean existsByUidTarjeta(String uidTarjeta);
}