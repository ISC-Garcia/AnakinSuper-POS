package com.minisuper.Super.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.minisuper.Super.model.ConfiguracionSucursal;

@Repository
public interface ConfiguracionSucursalRepository extends JpaRepository<ConfiguracionSucursal, Integer> {
}