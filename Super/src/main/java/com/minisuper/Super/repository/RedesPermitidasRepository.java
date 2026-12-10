package com.minisuper.Super.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.minisuper.Super.model.RedesPermitidas;

@Repository
public interface RedesPermitidasRepository extends JpaRepository<RedesPermitidas, Integer> {
    List<RedesPermitidas> findByActivoTrue();
}