package com.minisuper.Super.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "RedesPermitidas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RedesPermitidas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdRed")
    private Integer idRed;

    @Column(name = "NombreIdentificador", nullable = false, length = 120)
    private String nombreIdentificador;

    @Column(name = "DireccionIp", nullable = false, length = 60)
    private String direccionIp;

    @Column(name = "Activo", nullable = false)
    private Boolean activo = true;
}