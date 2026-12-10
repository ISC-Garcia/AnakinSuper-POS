package com.minisuper.Super.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.minisuper.Super.dto.ProveedorSugerenciasDTO;
import com.minisuper.Super.service.ReabastecimientoService;

@RestController
@RequestMapping("/api/reabastecimiento")
@PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
public class ReabastecimientoController {

    @Autowired
    private ReabastecimientoService reabastecimientoService;

    @GetMapping("/sugerencias")
    public ResponseEntity<List<ProveedorSugerenciasDTO>> obtenerSugerencias(
            @RequestParam(defaultValue = "7") int diasCobertura,
            @RequestParam(defaultValue = "30") int diasAnalisis) {
        return ResponseEntity
                .ok(reabastecimientoService.generarSugerenciasReabastecimiento(diasCobertura, diasAnalisis));
    }
}