package com.minisuper.Super.controller;

import com.minisuper.Super.dto.VentaRequestDTO;
import com.minisuper.Super.model.Ticket;
import com.minisuper.Super.service.VentaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    @PostMapping
    public ResponseEntity<?> registrarVenta(@RequestBody VentaRequestDTO request) {
        try {
            // Se procesa la venta, se descuenta stock y se guarda el ticket
            Ticket ticketGenerado = ventaService.procesarVenta(request);
            return ResponseEntity.ok(ticketGenerado);
        } catch (Exception e) {
            // Si hay error (ej. falta de stock), retornamos un error 400 con el mensaje
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}